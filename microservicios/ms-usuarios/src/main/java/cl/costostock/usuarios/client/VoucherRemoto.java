package cl.costostock.usuarios.client;

import java.util.List;

/** Los campos de un voucher de ms-vouchers que este microservicio necesita. */
public record VoucherRemoto(String codigo, Long usuarioId, String estado, List<Item> items) {

    public record Item(Long proveedorId) {
    }

    public boolean fueRetirado() {
        return "RETIRADO".equals(estado);
    }

    /** Indica si en el voucher hay al menos un producto de esa tienda. */
    public boolean incluyeTienda(Long proveedorId) {
        return items.stream().anyMatch(i -> proveedorId.equals(i.proveedorId()));
    }
}
