package cl.costostock.ofertas.dto;

import jakarta.validation.constraints.Min;

/** Cuerpo de PATCH /api/ofertas/{id}/stock/descontar y /stock/reponer. */
public record CambioStockRequest(@Min(value = 1, message = "La cantidad debe ser al menos 1") int cantidad) {
}
