package cl.costostock.usuarios.seguridad;

import org.springframework.security.oauth2.jwt.Jwt;

/** Quién hace la petición, según su token. No se usa lo que diga el cuerpo de la petición. */
public record UsuarioActual(Long id, String nombre, String rol) {

    public static UsuarioActual desde(Jwt token) {
        return new UsuarioActual(Long.valueOf(token.getSubject()),
                token.getClaimAsString("nombre"), token.getClaimAsString("rol"));
    }

    public boolean esAdmin() {
        return "ADMIN".equals(rol);
    }
}
