package cl.costostock.usuarios.dto;

/** Respuesta del login, el registro y la renovación: el token JWT y los datos de la cuenta. */
public record SesionResponse(String token, UsuarioResponse usuario) {
}
