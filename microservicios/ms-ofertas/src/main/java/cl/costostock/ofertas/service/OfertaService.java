package cl.costostock.ofertas.service;

import cl.costostock.ofertas.dto.OfertaRequest;
import cl.costostock.ofertas.dto.ReponerStockRequest;
import cl.costostock.ofertas.exception.RecursoNoEncontradoException;
import cl.costostock.ofertas.exception.ReglaNegocioException;
import cl.costostock.ofertas.exception.SinPermisoException;
import cl.costostock.ofertas.model.EstadoOferta;
import cl.costostock.ofertas.model.Oferta;
import cl.costostock.ofertas.repository.OfertaRepository;
import cl.costostock.ofertas.seguridad.UsuarioActual;
import java.util.Comparator;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lógica de negocio de las ofertas. El controlador solo recibe y responde; las reglas viven aquí. */
@Service
public class OfertaService {

    private final OfertaRepository repository;

    public OfertaService(OfertaRepository repository) {
        this.repository = repository;
    }

    /** Lista todas, solo las de un estado o solo las de un proveedor. */
    public List<Oferta> listar(EstadoOferta estado, Long proveedorId) {
        if (proveedorId != null) return repository.findByProveedorIdOrderByCreadoEnDesc(proveedorId);
        if (estado != null) return repository.findByEstadoOrderByVigenciaHastaAsc(estado);
        return repository.findAll(Sort.by("id"));
    }

    /** Restringe ofertas no aprobadas al administrador y al proveedor dueño. */
    public List<Oferta> listar(EstadoOferta estado, Long proveedorId, UsuarioActual usuario) {
        if (usuario != null && usuario.esAdmin()) {
            return listar(estado, proveedorId);
        }
        if (usuario != null && "PROVEEDOR".equals(usuario.rol())) {
            if (proveedorId != null) {
                List<Oferta> deTienda = repository.findByProveedorIdOrderByCreadoEnDesc(proveedorId);
                return proveedorId.equals(usuario.id())
                        ? deTienda
                        : deTienda.stream().filter(o -> o.getEstado() == EstadoOferta.APROBADA).toList();
            }
            if (estado != null) {
                return estado == EstadoOferta.APROBADA
                        ? repository.findByEstadoOrderByVigenciaHastaAsc(EstadoOferta.APROBADA)
                        : repository.findByProveedorIdOrderByCreadoEnDesc(usuario.id()).stream()
                                .filter(o -> o.getEstado() == estado)
                                .toList();
            }
            return repository.findAll(Sort.by("id")).stream()
                    .filter(o -> o.getEstado() == EstadoOferta.APROBADA || o.getProveedorId().equals(usuario.id()))
                    .toList();
        }
        if (proveedorId != null) {
            return repository.findByProveedorIdOrderByCreadoEnDesc(proveedorId).stream()
                    .filter(o -> o.getEstado() == EstadoOferta.APROBADA)
                    .toList();
        }
        if (estado != null && estado != EstadoOferta.APROBADA) {
            return List.of();
        }
        return repository.findByEstadoOrderByVigenciaHastaAsc(EstadoOferta.APROBADA);
    }

    public Oferta obtener(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la oferta " + id));
    }

    /** La tienda sale del token. Las ofertas nuevas quedan aprobadas porque la tienda ya fue validada. */
    @Transactional
    public Oferta crear(OfertaRequest request, UsuarioActual tienda) {
        validarPrecios(request);
        validarUbicacion(request);
        validarVigencia(request.vigenciaHasta());
        Oferta oferta = new Oferta();
        copiarDatos(request, oferta);
        oferta.setProveedorId(tienda.id());
        oferta.setNombreProveedor(tienda.nombre());
        oferta.setEstado(EstadoOferta.APROBADA);
        oferta.setCreadoEn(System.currentTimeMillis());
        return repository.save(oferta);
    }

    /** Solo el dueño puede editar. El estado no cambia: una oferta rechazada sigue rechazada. */
    @Transactional
    public Oferta actualizar(Long id, OfertaRequest request, UsuarioActual tienda) {
        Oferta oferta = obtenerPropia(id, tienda);
        if (request.version() != null && oferta.getVersion() != null
                && !request.version().equals(oferta.getVersion())) {
            throw new ReglaNegocioException("La oferta cambió mientras la editabas. Recarga e intenta de nuevo.");
        }
        validarPrecios(request);
        validarUbicacion(request);
        // se puede editar una oferta que ya venció, pero no ponerle una nueva fecha pasada
        if (request.vigenciaHasta() != oferta.getVigenciaHasta()) {
            validarVigencia(request.vigenciaHasta());
        }
        copiarDatos(request, oferta);
        return repository.save(oferta);
    }

    @Transactional
    public Oferta cambiarEstado(Long id, EstadoOferta estado) {
        Oferta oferta = obtener(id);
        oferta.setEstado(estado);
        return repository.save(oferta);
    }

    /**
     * Lo llama ms-vouchers al emitir un voucher. El descuento se hace con una sola instrucción SQL
     * (ver OfertaRepository); si no se pudo, se revisa la oferta para explicar el motivo.
     */
    @Transactional
    public Oferta descontarStock(Long id, int cantidad) {
        long ahora = System.currentTimeMillis();
        if (repository.descontarStock(id, cantidad, ahora) == 1) {
            return obtener(id);
        }
        Oferta oferta = obtener(id);
        if (oferta.getEstado() != EstadoOferta.APROBADA) {
            throw new ReglaNegocioException("La oferta " + oferta.getNombre() + " no está disponible");
        }
        if (oferta.getVigenciaHasta() <= ahora) {
            throw new ReglaNegocioException("La oferta de " + oferta.getNombre() + " ya expiró");
        }
        throw new ReglaNegocioException("Solo quedan " + oferta.getStock() + " unidades de " + oferta.getNombre());
    }

    /**
     * Devuelve el stock de varias ofertas en una sola transacción: se reponen todas o ninguna.
     * Si una oferta ya fue eliminada se omite, porque no queda stock que devolver.
     * Se actualizan ordenadas por id para que dos anulaciones a la vez no se bloqueen entre sí.
     */
    @Transactional
    public void reponerStock(List<ReponerStockRequest.Item> items) {
        items.stream()
                .sorted(Comparator.comparing(ReponerStockRequest.Item::ofertaId))
                .forEach(i -> repository.reponerStock(i.ofertaId(), i.cantidad()));
    }

    @Transactional
    public void eliminar(Long id, UsuarioActual tienda) {
        repository.delete(obtenerPropia(id, tienda));
    }

    /** Busca la oferta y comprueba que sea de la tienda que hace la petición. */
    private Oferta obtenerPropia(Long id, UsuarioActual tienda) {
        Oferta oferta = obtener(id);
        if (!oferta.getProveedorId().equals(tienda.id())) {
            throw new SinPermisoException("Solo puedes modificar tus propias ofertas");
        }
        return oferta;
    }

    private void validarPrecios(OfertaRequest request) {
        if (request.precioOferta() >= request.precioOriginal()) {
            throw new ReglaNegocioException("El precio de oferta debe ser menor al precio original");
        }
    }

    private void validarUbicacion(OfertaRequest request) {
        if (!RegionValparaiso.esComuna(request.comuna())
                || !RegionValparaiso.contiene(request.latitud(), request.longitud())) {
            throw new ReglaNegocioException("El punto de retiro debe estar en la Región de Valparaíso");
        }
    }

    private void validarVigencia(long vigenciaHasta) {
        if (vigenciaHasta <= System.currentTimeMillis()) {
            throw new ReglaNegocioException("La oferta debe vencer en una fecha futura");
        }
    }

    private void copiarDatos(OfertaRequest r, Oferta o) {
        o.setNombre(r.nombre().trim());
        o.setDescripcion(r.descripcion().trim());
        o.setCategoria(r.categoria());
        o.setPrecioOriginal(r.precioOriginal());
        o.setPrecioOferta(r.precioOferta());
        o.setStock(r.stock());
        o.setVigenciaHasta(r.vigenciaHasta());
        o.setPuntoRetiro(r.puntoRetiro().trim());
        o.setComuna(r.comuna());
        o.setLatitud(r.latitud());
        o.setLongitud(r.longitud());
        o.setImagen(r.imagen());
        o.setCo2PorUnidadKg(r.co2PorUnidadKg());
    }
}
