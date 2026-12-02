package cl.costostock.app.data.remote.dto

/** DTOs del microservicio ms-vouchers. */

/**
 * Cuerpo de POST /api/vouchers: solo qué ofertas y cuántas unidades.
 * El servidor pone el precio y obtiene al comprador del token.
 */
data class CrearVoucherDto(
    val items: List<ItemVoucherRequestDto>,
    val idempotencyKey: String? = null
)

data class ItemVoucherRequestDto(
    val ofertaId: Long,
    val cantidad: Int
)

/** Respuesta de los endpoints de /api/vouchers. */
data class VoucherDto(
    val id: Long,
    val codigo: String,
    val usuarioId: Long,
    val fecha: Long,
    val total: Int,
    val co2TotalKg: Double,
    val estado: String,
    val items: List<ItemVoucherDto>
)

data class ItemVoucherDto(
    val ofertaId: Long,
    val proveedorId: Long,
    val nombreProducto: String,
    val cantidad: Int,
    val precioUnitario: Int,
    val co2Kg: Double,
    val puntoRetiro: String
)

/** Cuerpo de PATCH /api/vouchers/{codigo}/estado. */
data class CambioEstadoVoucherDto(val estado: String)
