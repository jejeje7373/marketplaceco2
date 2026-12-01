package cl.costostock.usuarios.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Cuerpo de POST /api/resenas. Quién califica se obtiene del token. */
public record ResenaRequest(
        @NotBlank(message = "El voucher es obligatorio") String codigoVoucher,
        @NotNull(message = "La tienda es obligatoria") Long proveedorId,
        @Min(value = 1, message = "La calificación va de 1 a 5 estrellas")
        @Max(value = 5, message = "La calificación va de 1 a 5 estrellas") int estrellas
) {
}
