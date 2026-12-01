package cl.costostock.usuarios.dto;

import cl.costostock.usuarios.model.EstadoPregunta;
import jakarta.validation.constraints.NotNull;

/** Cuerpo de PATCH /api/preguntas/{id}/estado (moderación del administrador). */
public record CambioEstadoRequest(@NotNull(message = "El estado es obligatorio") EstadoPregunta estado) {
}
