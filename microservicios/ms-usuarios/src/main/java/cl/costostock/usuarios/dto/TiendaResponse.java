package cl.costostock.usuarios.dto;

import cl.costostock.usuarios.model.Usuario;

/** Datos públicos de una tienda: no incluye correo, teléfono ni RUT. */
public record TiendaResponse(
        Long id,
        String nombre,
        String direccion,
        String comuna,
        Double latitud,
        Double longitud
) {
    public static TiendaResponse desde(Usuario u) {
        return new TiendaResponse(u.getId(), u.nombrePublico(), u.getDireccion(), u.getComuna(),
                u.getLatitud(), u.getLongitud());
    }
}
