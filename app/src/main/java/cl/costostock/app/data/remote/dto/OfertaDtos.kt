package cl.costostock.app.data.remote.dto

/**
 * DTOs (objetos de transferencia) del microservicio ms-ofertas.
 * Gson convierte el JSON a estas clases usando el mismo nombre de cada campo.
 */

/** Respuesta de GET/POST/PUT/PATCH /api/ofertas. */
data class OfertaDto(
    val id: Long,
    val proveedorId: Long,
    val nombreProveedor: String,
    val nombre: String,
    val descripcion: String,
    val categoria: String,
    val precioOriginal: Int,
    val precioOferta: Int,
    val stock: Int,
    val vigenciaHasta: Long,
    val puntoRetiro: String,
    val comuna: String,
    val latitud: Double,
    val longitud: Double,
    val imagen: String?,
    val co2PorUnidadKg: Double,
    val estado: String,
    val creadoEn: Long,
    val version: Long? = null
)

/**
 * Cuerpo de POST /api/ofertas (publicar) y PUT /api/ofertas/{id} (editar).
 * No lleva el proveedor ni el estado: el servidor obtiene la tienda del token.
 */
data class OfertaRequestDto(
    val nombre: String,
    val descripcion: String,
    val categoria: String,
    val precioOriginal: Int,
    val precioOferta: Int,
    val stock: Int,
    val vigenciaHasta: Long,
    val puntoRetiro: String,
    val comuna: String,
    val latitud: Double,
    val longitud: Double,
    val imagen: String,
    val co2PorUnidadKg: Double,
    val version: Long? = null
)

/** Cuerpo de PATCH /api/ofertas/{id}/estado. */
data class CambioEstadoOfertaDto(val estado: String)
