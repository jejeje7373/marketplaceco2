package cl.costostock.ofertas.dto;

import cl.costostock.ofertas.model.EstadoOferta;
import jakarta.validation.constraints.NotNull;

/** Cuerpo de PATCH /api/ofertas/{id}/estado (moderación del administrador). */
public record CambioEstadoRequest(@NotNull(message = "El estado es obligatorio") EstadoOferta estado) {
}
