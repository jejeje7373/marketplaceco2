package cl.costostock.usuarios.dto;

import cl.costostock.usuarios.model.Rol;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Cuerpo de POST /api/auth/registro. Usa las mismas reglas que el formulario de la app (Validators).
 * Los datos de la tienda son obligatorios solo para proveedores: eso se revisa en AuthService.
 */
public record RegistroRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(min = 3, max = 80, message = "El nombre debe tener entre 3 y 80 caracteres") String nombre,
        @NotBlank(message = "El correo es obligatorio")
        @Size(max = 120, message = "El correo puede tener hasta 120 caracteres")
        @Pattern(regexp = "^\\s*[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\\s*$",
                message = "El formato del correo es inválido") String email,
        @NotBlank(message = "El teléfono es obligatorio")
        @Pattern(regexp = "^(\\+?56)?9\\d{8}$", message = "El teléfono debe ser chileno: +56912345678") String telefono,
        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 8, max = 64, message = "La contraseña debe tener entre 8 y 64 caracteres")
        @Pattern(regexp = "^(?=.*\\p{Lu})(?=.*\\d).*$",
                message = "La contraseña debe incluir una mayúscula y un número") String password,
        @NotNull(message = "El perfil es obligatorio") Rol rol,
        @Size(max = 80, message = "El nombre de la tienda puede tener hasta 80 caracteres") String nombreComercial,
        @Size(max = 12, message = "El RUT puede tener hasta 12 caracteres") String rut,
        @Size(max = 100, message = "La dirección puede tener hasta 100 caracteres") String direccion,
        String comuna,
        Double latitud,
        Double longitud
) {
}
