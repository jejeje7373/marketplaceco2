package cl.costostock.ofertas.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Datos que envía la app para crear (POST) o editar (PUT) una oferta.
 * Las anotaciones validan el JSON antes de llegar al servicio (@Valid en el controlador).
 * Los largos máximos calzan con las columnas de la base de datos (y con las del voucher).
 * No incluye el proveedor ni el estado: el dueño se obtiene del token y solo el administrador modera.
 * La comuna, el contorno exacto de la región y la vigencia se revisan en OfertaService.
 */
public record OfertaRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(min = 3, max = 60, message = "El nombre debe tener entre 3 y 60 caracteres") String nombre,
        @NotBlank(message = "La descripción es obligatoria")
        @Size(min = 10, max = 500, message = "La descripción debe tener entre 10 y 500 caracteres") String descripcion,
        @NotBlank(message = "La categoría es obligatoria")
        @Size(max = 40, message = "La categoría puede tener hasta 40 caracteres") String categoria,
        @Positive(message = "El precio original debe ser mayor a 0")
        @Max(value = 10_000_000, message = "El precio original es demasiado alto") int precioOriginal,
        @Positive(message = "El precio de oferta debe ser mayor a 0") int precioOferta,
        @PositiveOrZero(message = "El stock no puede ser negativo")
        @Max(value = 9_999, message = "El stock puede ser de hasta 9.999 unidades") int stock,
        @Positive(message = "La vigencia es obligatoria") long vigenciaHasta,
        @NotBlank(message = "El punto de retiro es obligatorio")
        @Size(max = 100, message = "El punto de retiro puede tener hasta 100 caracteres") String puntoRetiro,
        @NotBlank(message = "La comuna es obligatoria") String comuna,
        @DecimalMin(value = "-34.0", message = "La ubicación debe estar en la V Región")
        @DecimalMax(value = "-32.0", message = "La ubicación debe estar en la V Región") double latitud,
        @DecimalMin(value = "-72.0", message = "La ubicación debe estar en la V Región")
        @DecimalMax(value = "-69.9", message = "La ubicación debe estar en la V Región") double longitud,
        @Size(max = 500, message = "La ruta de la imagen puede tener hasta 500 caracteres") String imagen,
        @PositiveOrZero(message = "El CO2 no puede ser negativo") double co2PorUnidadKg,
        Long version
) {
    public OfertaRequest(
            String nombre, String descripcion, String categoria, int precioOriginal, int precioOferta,
            int stock, long vigenciaHasta, String puntoRetiro, String comuna, double latitud,
            double longitud, String imagen, double co2PorUnidadKg) {
        this(nombre, descripcion, categoria, precioOriginal, precioOferta, stock, vigenciaHasta,
                puntoRetiro, comuna, latitud, longitud, imagen, co2PorUnidadKg, null);
    }
}
