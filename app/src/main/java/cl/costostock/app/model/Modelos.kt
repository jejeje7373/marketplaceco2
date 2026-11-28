package cl.costostock.app.model

import java.text.NumberFormat
import java.util.Locale

/** Perfiles de usuario definidos en el caso Costo Stock. */
enum class Rol(val etiqueta: String) {
    COMPRADOR("Comprador"),
    PROVEEDOR("Proveedor"),
    ADMIN("Administrador")
}

/** Estado de una publicación: el administrador debe aprobarla antes de mostrarse. */
enum class EstadoPublicacion(val etiqueta: String) {
    PENDIENTE("Pendiente"),
    APROBADA("Aprobada"),
    RECHAZADA("Rechazada")
}

data class Usuario(
    val id: Long,
    val nombre: String,
    val email: String,
    val telefono: String,
    val rol: Rol,
    val nombreComercial: String? = null,
    val rut: String? = null,
    val aprobado: Boolean = true,
    val direccion: String? = null,
    val comuna: String? = null,
    val ubicacion: Coordenada? = null
)

/** Tienda (proveedor aprobado) que se muestra en el mapa y en su perfil público. */
data class Tienda(
    val id: Long,
    val nombre: String,
    val direccion: String,
    val comuna: String,
    val ubicacion: Coordenada,
    val calificacion: Double?,      // promedio de estrellas, null si aún no tiene reseñas
    val numResenas: Int,
    val ventas: Int,
    val co2EvitadoKg: Double
)

data class Producto(
    val id: Long,
    val proveedorId: Long,
    val nombreProveedor: String,
    val nombre: String,
    val descripcion: String,
    val categoria: String,
    val precioOriginal: Int,
    val precioOferta: Int,
    val stock: Int,
    val vigenciaHasta: Long,          // epoch millis en que termina la oferta
    val puntoRetiro: String,
    val comuna: String,
    val latitud: Double,
    val longitud: Double,
    val imagen: String,               // URL remota o ruta local de una foto
    val co2PorUnidadKg: Double,
    val estado: EstadoPublicacion,
    val creadoEn: Long
) {
    val descuentoPorcentaje: Int
        get() = if (precioOriginal <= 0) 0
        else (((precioOriginal - precioOferta) * 100.0) / precioOriginal).toInt()

    fun estaVigente(ahora: Long = System.currentTimeMillis()): Boolean =
        vigenciaHasta > ahora && stock > 0
}

data class ItemCarrito(
    val id: Long,
    val producto: Producto,
    val cantidad: Int
) {
    val subtotal: Int get() = producto.precioOferta * cantidad
    val co2Kg: Double get() = producto.co2PorUnidadKg * cantidad
}

data class ItemCompra(
    val productoId: Long,
    val nombreProducto: String,
    val cantidad: Int,
    val precioUnitario: Int,
    val co2Kg: Double,
    val puntoRetiro: String,
    val proveedorId: Long
)

/** Una compra genera un voucher digital de retiro con el desglose de CO2 evitado. */
data class Compra(
    val id: Long,
    val usuarioId: Long,
    val codigoVoucher: String,
    val fecha: Long,
    val total: Int,
    val co2TotalKg: Double,
    val ultimos4Tarjeta: String,
    val items: List<ItemCompra>,
    val estado: EstadoVoucher = EstadoVoucher.EMITIDO
)

/** Estado del voucher en el microservicio ms-vouchers. */
enum class EstadoVoucher(val etiqueta: String) {
    EMITIDO("Listo para retiro"),
    RETIRADO("Retirado")
}

data class Pregunta(
    val id: Long,
    val productoId: Long,
    val usuarioId: Long,
    val nombreUsuario: String,
    val texto: String,
    val respuesta: String?,
    val fecha: Long,
    val estado: EstadoPublicacion = EstadoPublicacion.APROBADA
)

/** Pregunta esperando moderación del administrador. */
data class PreguntaPorModerar(
    val pregunta: Pregunta,
    val nombreProducto: String,
    val nombreTienda: String
)

fun Double.formatoEstrellas(): String = String.format(Locale("es", "CL"), "%.1f", this)

fun Double.formatoDistancia(): String =
    if (this < 1) "${(this * 1000).toInt()} m" else String.format(Locale("es", "CL"), "%.1f km", this)

/** Ubicación usada solo en memoria para ordenar por cercanía (no se guarda). */
data class Coordenada(val latitud: Double, val longitud: Double)

fun Int.formatoPrecio(): String {
    val numberFormat = NumberFormat.getNumberInstance(Locale("es", "CL"))
    return "$${numberFormat.format(this)}"
}

fun Double.formatoKg(): String = String.format(Locale("es", "CL"), "%.1f kg", this)
