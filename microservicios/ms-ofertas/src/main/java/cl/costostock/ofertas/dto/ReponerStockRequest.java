package cl.costostock.ofertas.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Cuerpo de PATCH /api/ofertas/stock/reponer: todas las ofertas se reponen en una transacción. */
public record ReponerStockRequest(
        @NotEmpty(message = "Debe haber al menos una oferta") List<@NotNull @Valid Item> items
) {
    public record Item(
            @NotNull(message = "La oferta es obligatoria") Long ofertaId,
            @Min(value = 1, message = "La cantidad debe ser al menos 1") int cantidad
    ) {
    }
}
