package cl.costostock.vouchers.dto;

import cl.costostock.vouchers.model.EstadoVoucher;
import jakarta.validation.constraints.NotNull;

/** Cuerpo de PATCH /api/vouchers/{codigo}/estado. */
public record CambioEstadoRequest(@NotNull(message = "El estado es obligatorio") EstadoVoucher estado) {
}
