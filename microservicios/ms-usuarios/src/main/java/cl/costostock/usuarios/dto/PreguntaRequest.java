package cl.costostock.usuarios.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Cuerpo de POST /api/preguntas. Quién pregunta se obtiene del token. */
public record PreguntaRequest(
        @NotNull(message = "La oferta es obligatoria") Long ofertaId,
        @NotBlank(message = "La pregunta es obligatoria")
        @Size(min = 5, max = 200, message = "La pregunta debe tener entre 5 y 200 caracteres") String texto
) {
}
