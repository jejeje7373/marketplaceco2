package cl.costostock.usuarios.dto;

import cl.costostock.usuarios.model.Resena;

/** Una reseña. El código del voucher se incluye solo si la reseña es de quien la consulta. */
public record ResenaResponse(
        Long id,
        Long proveedorId,
        int estrellas,
        long fecha,
        String codigoVoucher
) {
    public static ResenaResponse desde(Resena r, Long quienConsulta) {
        boolean esSuya = r.getUsuarioId().equals(quienConsulta);
        return new ResenaResponse(r.getId(), r.getProveedorId(), r.getEstrellas(), r.getFecha(),
                esSuya ? r.getCodigoVoucher() : null);
    }
}
