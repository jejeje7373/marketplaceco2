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
}
