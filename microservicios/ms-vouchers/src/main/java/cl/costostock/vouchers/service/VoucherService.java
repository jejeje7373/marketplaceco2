package cl.costostock.vouchers.service;

import cl.costostock.vouchers.client.OfertaRemota;
import cl.costostock.vouchers.client.OfertasClient;
import cl.costostock.vouchers.dto.CrearVoucherRequest;
import cl.costostock.vouchers.dto.VoucherResponse;
import cl.costostock.vouchers.exception.RecursoNoEncontradoException;
import cl.costostock.vouchers.exception.ReglaNegocioException;
import cl.costostock.vouchers.model.EstadoVoucher;
import cl.costostock.vouchers.model.Voucher;
import cl.costostock.vouchers.model.VoucherItem;
import cl.costostock.vouchers.repository.VoucherRepository;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lógica de negocio de los vouchers: emitir, consultar, marcar como retirado y anular. */
@Service
public class VoucherService {

    private static final String LETRAS = "ABCDEFGHJKLMNPQRSTUVWXYZ"; // sin I ni O para no confundirlas
    private final SecureRandom random = new SecureRandom();

    private final VoucherRepository repository;
    private final OfertasClient ofertasClient;

    public VoucherService(VoucherRepository repository, OfertasClient ofertasClient) {
        this.repository = repository;
        this.ofertasClient = ofertasClient;
    }

    /**
     * Emite un voucher: consulta cada oferta en ms-ofertas, descuenta su stock y guarda la compra.
     * Si alguna oferta falla, devuelve el stock que ya se había descontado (compensación).
     */
    @Transactional
    public VoucherResponse crear(CrearVoucherRequest request) {
        // si la misma oferta viene dos veces se suman sus cantidades
        Map<Long, Integer> cantidades = new LinkedHashMap<>();
        request.items().forEach(i -> cantidades.merge(i.ofertaId(), i.cantidad(), Integer::sum));

        Map<Long, OfertaRemota> ofertas = new LinkedHashMap<>();
        cantidades.keySet().forEach(id -> ofertas.put(id, ofertasClient.obtener(id)));

        List<Long> descontadas = new ArrayList<>();
        try {
            for (Map.Entry<Long, Integer> e : cantidades.entrySet()) {
                ofertasClient.descontarStock(e.getKey(), e.getValue());
                descontadas.add(e.getKey());
            }
        } catch (RuntimeException error) {
            descontadas.forEach(id -> reponerSinFallar(id, cantidades.get(id)));
            throw error;
        }

        Voucher voucher = new Voucher();
        voucher.setCodigo(generarCodigo());
        voucher.setUsuarioId(request.usuarioId());
        voucher.setFecha(System.currentTimeMillis());
        voucher.setEstado(EstadoVoucher.EMITIDO);
        int total = 0;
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
            total += o.precioOferta() * cantidad;
            co2 += item.getCo2Kg();
        }
        voucher.setTotal(total);
        voucher.setCo2TotalKg(co2);
        return VoucherResponse.desde(repository.save(voucher));
    }

    /** Lista los vouchers de un comprador, los que incluyen productos de un proveedor, o todos. */
    @Transactional(readOnly = true)
    public List<VoucherResponse> listar(Long usuarioId, Long proveedorId) {
        List<Voucher> vouchers;
        if (proveedorId != null) vouchers = repository.buscarPorProveedor(proveedorId);
        else if (usuarioId != null) vouchers = repository.findByUsuarioIdOrderByFechaDesc(usuarioId);
        else vouchers = repository.findAll(Sort.by(Sort.Direction.DESC, "fecha"));
        return vouchers.stream().map(VoucherResponse::desde).toList();
    }

    @Transactional(readOnly = true)
    public VoucherResponse obtener(String codigo) {
        return VoucherResponse.desde(buscar(codigo));
    }

    /** Solo se permite pasar de EMITIDO a RETIRADO. */
    @Transactional
    public VoucherResponse cambiarEstado(String codigo, EstadoVoucher nuevo) {
        Voucher voucher = buscar(codigo);
        if (nuevo != EstadoVoucher.RETIRADO) {
            throw new ReglaNegocioException("Un voucher solo puede pasar a RETIRADO");
        }
        if (voucher.getEstado() == EstadoVoucher.RETIRADO) {
            throw new ReglaNegocioException("El voucher " + codigo + " ya fue retirado");
        }
        voucher.setEstado(EstadoVoucher.RETIRADO);
        return VoucherResponse.desde(repository.save(voucher));
    }

    /** Anula un voucher no retirado: devuelve el stock a ms-ofertas y borra el registro. */
    @Transactional
    public void anular(String codigo) {
        Voucher voucher = buscar(codigo);
        if (voucher.getEstado() == EstadoVoucher.RETIRADO) {
            throw new ReglaNegocioException("No se puede anular un voucher que ya fue retirado");
        }
        voucher.getItems().forEach(i -> ofertasClient.reponerStock(i.getOfertaId(), i.getCantidad()));
        repository.delete(voucher);
    }

    private Voucher buscar(String codigo) {
        return repository.findByCodigo(codigo)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el voucher " + codigo));
    }

    private void reponerSinFallar(Long ofertaId, int cantidad) {
        try {
            ofertasClient.reponerStock(ofertaId, cantidad);
        } catch (RuntimeException ignorado) {
            // si tampoco se puede reponer, el error original es el que se informa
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
