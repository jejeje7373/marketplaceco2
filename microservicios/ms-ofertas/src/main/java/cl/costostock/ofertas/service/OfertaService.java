package cl.costostock.ofertas.service;

import cl.costostock.ofertas.dto.OfertaRequest;
import cl.costostock.ofertas.exception.RecursoNoEncontradoException;
import cl.costostock.ofertas.exception.ReglaNegocioException;
import cl.costostock.ofertas.model.EstadoOferta;
import cl.costostock.ofertas.model.Oferta;
import cl.costostock.ofertas.repository.OfertaRepository;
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

    public Oferta obtener(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la oferta " + id));
    }

    /** Las ofertas nuevas quedan aprobadas de inmediato, igual que en la app. */
    @Transactional
    public Oferta crear(OfertaRequest request) {
        validarPrecios(request);
        Oferta oferta = new Oferta();
        copiarDatos(request, oferta);
        oferta.setEstado(request.estado() != null ? request.estado() : EstadoOferta.APROBADA);
        oferta.setCreadoEn(System.currentTimeMillis());
        return repository.save(oferta);
    }

    @Transactional
    public Oferta actualizar(Long id, OfertaRequest request) {
        validarPrecios(request);
        Oferta oferta = obtener(id);
        copiarDatos(request, oferta);
        if (request.estado() != null) oferta.setEstado(request.estado());
        return repository.save(oferta);
    }

    @Transactional
    public Oferta cambiarEstado(Long id, EstadoOferta estado) {
        Oferta oferta = obtener(id);
        oferta.setEstado(estado);
        return repository.save(oferta);
    }

    /** Lo llama ms-vouchers al emitir un voucher: valida disponibilidad y descuenta unidades. */
    @Transactional
    public Oferta descontarStock(Long id, int cantidad) {
        Oferta oferta = obtener(id);
        if (oferta.getEstado() != EstadoOferta.APROBADA) {
            throw new ReglaNegocioException("La oferta " + oferta.getNombre() + " no está disponible");
        }
        if (oferta.getVigenciaHasta() <= System.currentTimeMillis()) {
            throw new ReglaNegocioException("La oferta de " + oferta.getNombre() + " ya expiró");
        }
        if (oferta.getStock() < cantidad) {
            throw new ReglaNegocioException("Solo quedan " + oferta.getStock() + " unidades de " + oferta.getNombre());
        }
        oferta.setStock(oferta.getStock() - cantidad);
        return repository.save(oferta);
    }

    /** Devuelve unidades al stock cuando se anula un voucher. */
    @Transactional
    public Oferta reponerStock(Long id, int cantidad) {
        Oferta oferta = obtener(id);
        oferta.setStock(oferta.getStock() + cantidad);
        return repository.save(oferta);
    }

    @Transactional
    public void eliminar(Long id) {
        if (!repository.existsById(id)) {
            throw new RecursoNoEncontradoException("No existe la oferta " + id);
        }
        repository.deleteById(id);
    }

    private void validarPrecios(OfertaRequest request) {
        if (request.precioOferta() >= request.precioOriginal()) {
            throw new ReglaNegocioException("El precio de oferta debe ser menor al precio original");
        }
    }

    private void copiarDatos(OfertaRequest r, Oferta o) {
        o.setProveedorId(r.proveedorId());
        o.setNombreProveedor(r.nombreProveedor().trim());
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
