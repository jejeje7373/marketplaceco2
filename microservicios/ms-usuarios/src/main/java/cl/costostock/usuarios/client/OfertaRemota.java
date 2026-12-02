package cl.costostock.usuarios.client;

/** Los campos de una oferta de ms-ofertas que este microservicio necesita (el resto se ignora). */
public record OfertaRemota(Long id, Long proveedorId, String estado, Long vigenciaHasta) {
    public OfertaRemota(Long id, Long proveedorId, String estado) {
        this(id, proveedorId, estado, null);
    }
}
