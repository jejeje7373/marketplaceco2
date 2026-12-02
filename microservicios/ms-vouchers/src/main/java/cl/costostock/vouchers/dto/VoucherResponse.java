package cl.costostock.vouchers.dto;

import cl.costostock.vouchers.model.EstadoVoucher;
import cl.costostock.vouchers.model.Voucher;
import java.util.List;

/** Lo que responde el microservicio. Se arma desde la entidad para no exponer la relación JPA. */
public record VoucherResponse(
        Long id,
        String codigo,
        Long usuarioId,
        long fecha,
        int total,
        double co2TotalKg,
        EstadoVoucher estado,
        List<Item> items
) {
    public record Item(
            Long ofertaId,
            Long proveedorId,
            String nombreProducto,
            int cantidad,
            int precioUnitario,
            double co2Kg,
            String puntoRetiro
    ) {
    }

    public static VoucherResponse desde(Voucher v) {
        return new VoucherResponse(
                v.getId(), v.getCodigo(), v.getUsuarioId(), v.getFecha(), v.getTotal(), v.getCo2TotalKg(),
                v.getEstado(),
                v.getItems().stream()
                        .map(i -> new Item(i.getOfertaId(), i.getProveedorId(), i.getNombreProducto(),
                                i.getCantidad(), i.getPrecioUnitario(), i.getCo2Kg(), i.getPuntoRetiro()))
                        .toList());
    }

    /** Filtra ítems y oculta el usuarioId comprador para que un proveedor vea solo sus ventas. */
    public static VoucherResponse desdeParaProveedor(Voucher v, Long proveedorId) {
        List<Item> propios = v.getItems().stream()
                .filter(i -> proveedorId.equals(i.getProveedorId()))
                .map(i -> new Item(i.getOfertaId(), i.getProveedorId(), i.getNombreProducto(),
                        i.getCantidad(), i.getPrecioUnitario(), i.getCo2Kg(), i.getPuntoRetiro()))
                .toList();
        int totalPropio = propios.stream().mapToInt(i -> i.precioUnitario() * i.cantidad()).sum();
        double co2Propio = propios.stream().mapToDouble(Item::co2Kg).sum();
        return new VoucherResponse(
                v.getId(), v.getCodigo(), 0L, v.getFecha(), totalPropio, co2Propio, v.getEstado(), propios);
    }
}
