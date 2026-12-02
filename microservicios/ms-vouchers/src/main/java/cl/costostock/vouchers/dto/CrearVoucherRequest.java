package cl.costostock.vouchers.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Cuerpo de POST /api/vouchers. La app solo envía qué ofertas y cuántas unidades. Para no confiar
 * en datos del cliente, el comprador se obtiene del token y el precio, el CO2 y el stock, de ms-ofertas.
 */
public record CrearVoucherRequest(
        @NotEmpty(message = "El voucher debe tener al menos un producto") List<@Valid Item> items,
        @Size(max = 64, message = "La clave de idempotencia es demasiado larga") String idempotencyKey
) {
    public CrearVoucherRequest(List<Item> items) {
        this(items, null);
    }

    public record Item(
            @NotNull(message = "La oferta es obligatoria") Long ofertaId,
            @Min(value = 1, message = "La cantidad debe ser al menos 1") int cantidad
    ) {
    }
}
