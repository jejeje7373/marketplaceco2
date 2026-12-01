package cl.costostock.usuarios.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cuerpo de PATCH /api/preguntas/{id}/respuesta. */
public record RespuestaRequest(
        @NotBlank(message = "La respuesta es obligatoria")
        @Size(min = 2, max = 300, message = "La respuesta debe tener entre 2 y 300 caracteres") String respuesta
) {
}
