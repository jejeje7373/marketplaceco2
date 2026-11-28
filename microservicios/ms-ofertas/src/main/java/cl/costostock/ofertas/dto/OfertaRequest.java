package cl.costostock.ofertas.dto;

import cl.costostock.ofertas.model.EstadoOferta;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Datos que envía la app para crear (POST) o editar (PUT) una oferta.
 * Las anotaciones validan el JSON antes de llegar al servicio (@Valid en el controlador).
 * Las coordenadas se limitan a la Región de Valparaíso.
 */
public record OfertaRequest(
        @NotNull(message = "El proveedor es obligatorio") Long proveedorId,
        @NotBlank(message = "El nombre de la tienda es obligatorio") String nombreProveedor,
        @NotBlank(message = "El nombre es obligatorio")
        @Size(min = 3, max = 60, message = "El nombre debe tener entre 3 y 60 caracteres") String nombre,
        @NotBlank(message = "La descripción es obligatoria")
        @Size(min = 10, max = 500, message = "La descripción debe tener entre 10 y 500 caracteres") String descripcion,
        @NotBlank(message = "La categoría es obligatoria") String categoria,
        @Positive(message = "El precio original debe ser mayor a 0") int precioOriginal,
        @Positive(message = "El precio de oferta debe ser mayor a 0") int precioOferta,
        @PositiveOrZero(message = "El stock no puede ser negativo") int stock,
        @Positive(message = "La vigencia es obligatoria") long vigenciaHasta,
        @NotBlank(message = "El punto de retiro es obligatorio") String puntoRetiro,
        @NotBlank(message = "La comuna es obligatoria") String comuna,
        @DecimalMin(value = "-34.0", message = "La ubicación debe estar en la V Región")
        @DecimalMax(value = "-32.0", message = "La ubicación debe estar en la V Región") double latitud,
        @DecimalMin(value = "-72.0", message = "La ubicación debe estar en la V Región")
        @DecimalMax(value = "-69.9", message = "La ubicación debe estar en la V Región") double longitud,
        String imagen,
        @PositiveOrZero(message = "El CO2 no puede ser negativo") double co2PorUnidadKg,
        EstadoOferta estado
) {
}
