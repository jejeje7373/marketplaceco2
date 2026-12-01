package cl.costostock.usuarios.dto;

import cl.costostock.usuarios.model.Rol;
import cl.costostock.usuarios.model.Usuario;

/** Datos privados de una cuenta, sin el hash. Solo los reciben su dueño y el administrador. */
public record UsuarioResponse(
        Long id,
        String nombre,
        String email,
        String telefono,
        Rol rol,
        boolean aprobado,
        String nombreComercial,
        String rut,
        String direccion,
        String comuna,
        Double latitud,
        Double longitud
) {
    public static UsuarioResponse desde(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getNombre(), u.getEmail(), u.getTelefono(), u.getRol(),
                u.isAprobado(), u.getNombreComercial(), u.getRut(), u.getDireccion(), u.getComuna(),
                u.getLatitud(), u.getLongitud());
    }
}
