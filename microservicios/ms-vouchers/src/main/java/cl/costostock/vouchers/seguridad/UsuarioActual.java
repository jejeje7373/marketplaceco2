package cl.costostock.vouchers.seguridad;

import cl.costostock.vouchers.exception.SinPermisoException;
import org.springframework.security.oauth2.jwt.Jwt;

/** Quién hace la petición, según su token. No se usa lo que diga el cuerpo de la petición. */
public record UsuarioActual(Long id, String nombre, String rol) {

    public static UsuarioActual desde(Jwt token) {
        try {
            return new UsuarioActual(Long.valueOf(token.getSubject()),
                    token.getClaimAsString("nombre"), token.getClaimAsString("rol"));
        } catch (NumberFormatException | NullPointerException e) {
            throw new SinPermisoException("El token no corresponde a un usuario");
        }
    }

    public boolean esAdmin() {
        return "ADMIN".equals(rol);
    }
}
