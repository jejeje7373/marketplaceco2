package cl.costostock.vouchers.client;

/** Los campos de una oferta de ms-ofertas que este microservicio necesita (el resto se ignora). */
public record OfertaRemota(
        Long id,
        Long proveedorId,
        String nombre,
        int precioOferta,
        int stock,
        String puntoRetiro,
        String comuna,
        double co2PorUnidadKg
) {
}
