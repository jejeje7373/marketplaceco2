package cl.costostock.vouchers.service;

import cl.costostock.vouchers.client.OfertaRemota;
import cl.costostock.vouchers.client.OfertasClient;
import cl.costostock.vouchers.dto.CrearVoucherRequest;
import cl.costostock.vouchers.dto.VoucherResponse;
import cl.costostock.vouchers.exception.RecursoNoEncontradoException;
import cl.costostock.vouchers.exception.ReglaNegocioException;
import cl.costostock.vouchers.exception.SinPermisoException;
import cl.costostock.vouchers.model.EstadoVoucher;
import cl.costostock.vouchers.model.Voucher;
import cl.costostock.vouchers.model.VoucherItem;
import cl.costostock.vouchers.repository.VoucherRepository;
import cl.costostock.vouchers.seguridad.UsuarioActual;
import java.security.SecureRandom;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lógica de negocio de los vouchers: emitir, consultar, marcar como retirado y anular. */
@Service
public class VoucherService {

    private static final String LETRAS = "ABCDEFGHJKLMNPQRSTUVWXYZ"; // sin I ni O para no confundirlas
    private static final Logger log = LoggerFactory.getLogger(VoucherService.class);
    private final SecureRandom random = new SecureRandom();

    private final VoucherRepository repository;
    private final OfertasClient ofertasClient;

    public VoucherService(VoucherRepository repository, OfertasClient ofertasClient) {
        this.repository = repository;
        this.ofertasClient = ofertasClient;
    }

    /**
     * Emite un voucher: consulta cada oferta en ms-ofertas, descuenta su stock y guarda la compra.
     * Si falla una oferta o el guardado del voucher, devuelve el stock ya descontado (compensación).
     */
    /**
     * Emite un voucher: consulta cada oferta en ms-ofertas, descuenta su stock y guarda la compra.
     * No abre transacción larga durante las llamadas HTTP; usa idempotencyKey para evitar duplicados
     * y devuelve el stock descontado (incluyendo timeouts inciertos) si ocurre un error.
     */
    public VoucherResponse crear(CrearVoucherRequest request, UsuarioActual comprador) {
        String clave = request.idempotencyKey() != null && !request.idempotencyKey().isBlank()
                ? request.idempotencyKey().trim()
                : null;
        if (clave != null) {
            Voucher existente = repository.findByIdempotencyKey(clave).orElse(null);
            if (existente != null) {
                exigirDueno(existente, comprador);
                return VoucherResponse.desde(existente);
            }
        }

        // si la misma oferta viene dos veces se suman sus cantidades
        Map<Long, Integer> cantidades = new LinkedHashMap<>();
        request.items().forEach(i -> cantidades.merge(i.ofertaId(), i.cantidad(), Integer::sum));

        Map<Long, OfertaRemota> ofertas = new LinkedHashMap<>();
        cantidades.keySet().forEach(id -> ofertas.put(id, ofertasClient.obtener(id)));

        Map<Long, Integer> descontadas = new LinkedHashMap<>();
        try {
            for (Map.Entry<Long, Integer> e : cantidades.entrySet()) {
                try {
                    OfertaRemota actualizada = ofertasClient.descontarStock(e.getKey(), e.getValue());
                    if (actualizada != null) ofertas.put(e.getKey(), actualizada);
                    descontadas.put(e.getKey(), e.getValue());
                } catch (cl.costostock.vouchers.exception.ServicioNoDisponibleException timeoutOError5xx) {
                    // ante timeout o respuesta perdida, ms-ofertas pudo haber confirmado el descuento
                    descontadas.put(e.getKey(), e.getValue());
                    throw timeoutOError5xx;
                }
            }
            Voucher nuevo = armarVoucher(comprador.id(), cantidades, ofertas);
            nuevo.setIdempotencyKey(clave);
            try {
                Voucher guardado = repository.saveAndFlush(nuevo);
                return VoucherResponse.desde(guardado);
            } catch (DataIntegrityViolationException duplicado) {
                if (clave != null) {
                    Voucher existente = repository.findByIdempotencyKey(clave).orElse(null);
                    if (existente != null) {
                        compensar(descontadas);
                        exigirDueno(existente, comprador);
                        return VoucherResponse.desde(existente);
                    }
                }
                throw duplicado;
            }
        } catch (RuntimeException error) {
            compensar(descontadas);
            throw error;
        }
    }

    private Voucher armarVoucher(Long usuarioId, Map<Long, Integer> cantidades, Map<Long, OfertaRemota> ofertas) {
        Voucher voucher = new Voucher();
        voucher.setCodigo(generarCodigo());
        voucher.setUsuarioId(usuarioId);
        voucher.setFecha(System.currentTimeMillis());
        voucher.setEstado(EstadoVoucher.EMITIDO);
        long total = 0; // long: un total muy grande no cabe en un int
        double co2 = 0;
        for (Map.Entry<Long, Integer> e : cantidades.entrySet()) {
            OfertaRemota o = ofertas.get(e.getKey());
            int cantidad = e.getValue();
            VoucherItem item = new VoucherItem();
            item.setOfertaId(o.id());
            item.setProveedorId(o.proveedorId());
            item.setNombreProducto(o.nombre());
            item.setCantidad(cantidad);
            item.setPrecioUnitario(o.precioOferta());
            item.setCo2Kg(o.co2PorUnidadKg() * cantidad);
            item.setPuntoRetiro(o.puntoRetiro() + ", " + o.comuna());
            voucher.agregarItem(item);
            total += (long) o.precioOferta() * cantidad;
            co2 += item.getCo2Kg();
        }
        if (total > Integer.MAX_VALUE) {
            throw new ReglaNegocioException("El total de la compra es demasiado alto");
        }
        voucher.setTotal((int) total);
        voucher.setCo2TotalKg(co2);
        return voucher;
    }

    /** Cada persona ve solo lo suyo: el comprador, sus compras; la tienda, solo sus ítems; el administrador, todo. */
    @Transactional(readOnly = true)
    public List<VoucherResponse> listar(UsuarioActual usuario) {
        if ("PROVEEDOR".equals(usuario.rol())) {
            return repository.buscarPorProveedor(usuario.id()).stream()
                    .map(v -> VoucherResponse.desdeParaProveedor(v, usuario.id()))
                    .toList();
        }
        List<Voucher> vouchers = usuario.esAdmin()
                ? repository.findAll(Sort.by(Sort.Direction.DESC, "fecha"))
                : repository.findByUsuarioIdOrderByFechaDesc(usuario.id());
        return vouchers.stream().map(VoucherResponse::desde).toList();
    }

    @Transactional(readOnly = true)
    public VoucherResponse obtener(String codigo, UsuarioActual usuario) {
        Voucher voucher = repository.findByCodigo(codigo).orElseThrow(() -> noExiste(codigo));
        if (!usuario.esAdmin()) exigirDueno(voucher, usuario);
        return VoucherResponse.desde(voucher);
    }

    /** Solo se permite pasar de EMITIDO a RETIRADO. */
    @Transactional
    public VoucherResponse cambiarEstado(String codigo, EstadoVoucher nuevo, UsuarioActual comprador) {
        Voucher voucher = buscarParaModificar(codigo, comprador);
        if (nuevo != EstadoVoucher.RETIRADO) {
            throw new ReglaNegocioException("Un voucher solo puede pasar a RETIRADO");
        }
        if (voucher.getEstado() == EstadoVoucher.RETIRADO) {
            throw new ReglaNegocioException("El voucher " + codigo + " ya fue retirado");
        }
        voucher.setEstado(EstadoVoucher.RETIRADO);
        return VoucherResponse.desde(repository.save(voucher));
    }

    /**
     * Anula un voucher no retirado y devuelve su stock a ms-ofertas en una sola petición.
     * Primero se borra con flush, sin confirmar la transacción: si ms-ofertas falla, el borrado
     * se deshace y el voucher se mantiene.
     */
    @Transactional
    public void anular(String codigo, UsuarioActual comprador) {
        Voucher voucher = buscarParaModificar(codigo, comprador);
        if (voucher.getEstado() == EstadoVoucher.RETIRADO) {
            throw new ReglaNegocioException("No se puede anular un voucher que ya fue retirado");
        }
        Map<Long, Integer> cantidades = new LinkedHashMap<>();
        voucher.getItems().forEach(i -> cantidades.merge(i.getOfertaId(), i.getCantidad(), Integer::sum));
        repository.delete(voucher);
        repository.flush();
        ofertasClient.reponerStock(cantidades);
    }

    /** Bloquea la fila del voucher y comprueba que sea de quien hace la petición. */
    private Voucher buscarParaModificar(String codigo, UsuarioActual comprador) {
        Voucher voucher = repository.buscarParaModificar(codigo).orElseThrow(() -> noExiste(codigo));
        exigirDueno(voucher, comprador);
        return voucher;
    }

    private void exigirDueno(Voucher voucher, UsuarioActual usuario) {
        if (!voucher.getUsuarioId().equals(usuario.id())) {
            throw new SinPermisoException("Este voucher es de otra persona");
        }
    }

    private RecursoNoEncontradoException noExiste(String codigo) {
        return new RecursoNoEncontradoException("No existe el voucher " + codigo);
    }

    /** Devuelve el stock ya descontado. Si no puede, lo registra para corregirlo a mano. */
    private void compensar(Map<Long, Integer> descontadas) {
        if (descontadas.isEmpty()) return;
        try {
            ofertasClient.reponerStock(descontadas);
        } catch (RuntimeException e) {
            log.error("No se pudo devolver el stock {}. Hay que corregirlo a mano.", descontadas, e);
        }
    }

    /** Código legible de retiro, por ejemplo CS-KQPA-0427. */
    String generarCodigo() {
        String codigo;
        do {
            StringBuilder letras = new StringBuilder();
            for (int i = 0; i < 4; i++) letras.append(LETRAS.charAt(random.nextInt(LETRAS.length())));
            codigo = String.format("CS-%s-%04d", letras, random.nextInt(10_000));
        } while (repository.existsByCodigo(codigo));
        return codigo;
    }
}
