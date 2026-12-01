package cl.costostock.app.data.remote.dto

/** DTOs del microservicio ms-usuarios: cuentas, tiendas, calificaciones y preguntas. */

/** Cuerpo de POST /api/auth/login. */
data class LoginDto(val email: String, val password: String)

/** Cuerpo de POST /api/auth/registro. Los datos de la tienda van solo si es proveedor. */
data class RegistroDto(
    val nombre: String,
    val email: String,
    val telefono: String,
    val password: String,
    val rol: String,
    val nombreComercial: String?,
    val rut: String?,
    val direccion: String?,
    val comuna: String?,
    val latitud: Double?,
    val longitud: Double?
)

/** Respuesta del login, el registro y GET /api/auth/sesion: el token JWT y la cuenta. */
data class SesionDto(val token: String, val usuario: UsuarioDto)

/** Una cuenta. El servidor nunca envía la contraseña ni su hash. */
data class UsuarioDto(
    val id: Long,
    val nombre: String,
    val email: String,
    val telefono: String,
    val rol: String,
    val aprobado: Boolean,
    val nombreComercial: String?,
    val rut: String?,
    val direccion: String?,
    val comuna: String?,
    val latitud: Double?,
    val longitud: Double?
)

/** Datos públicos de una tienda (GET /api/tiendas). */
data class TiendaDto(
    val id: Long,
    val nombre: String,
    val direccion: String,
    val comuna: String,
    val latitud: Double,
    val longitud: Double
)

/** Una calificación. El código del voucher llega solo si es de quien consulta. */
data class ResenaDto(
    val id: Long,
    val proveedorId: Long,
    val estrellas: Int,
    val fecha: Long,
    val codigoVoucher: String?
)

/** Cuerpo de POST /api/resenas. */
data class CalificarDto(val codigoVoucher: String, val proveedorId: Long, val estrellas: Int)

data class PreguntaDto(
    val id: Long,
    val ofertaId: Long,
    val usuarioId: Long,
    val nombreUsuario: String,
    val texto: String,
    val respuesta: String?,
    val fecha: Long,
    val estado: String
)

/** Cuerpo de POST /api/preguntas. */
data class PreguntarDto(val ofertaId: Long, val texto: String)

/** Cuerpo de PATCH /api/preguntas/{id}/respuesta. */
data class ResponderDto(val respuesta: String)

/** Cuerpo de PATCH /api/preguntas/{id}/estado. */
data class CambioEstadoPreguntaDto(val estado: String)
