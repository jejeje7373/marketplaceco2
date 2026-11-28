package cl.costostock.vouchers.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Cuerpo de POST /api/vouchers. La app solo envía qué ofertas y cuántas unidades:
 * el precio, el CO2 y el stock se consultan a ms-ofertas para no confiar en datos del cliente.
 */
public record CrearVoucherRequest(
        @NotNull(message = "El usuario es obligatorio") Long usuarioId,
        @NotEmpty(message = "El voucher debe tener al menos un producto") List<@Valid Item> items
) {
    public record Item(
            @NotNull(message = "La oferta es obligatoria") Long ofertaId,
            @Min(value = 1, message = "La cantidad debe ser al menos 1") int cantidad
    ) {
    }
}
