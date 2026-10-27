package cl.costostock.app.data.repository

import androidx.room.withTransaction
import cl.costostock.app.data.local.AppDatabase
import cl.costostock.app.data.local.aModelo
import cl.costostock.app.data.local.entity.CarritoItemEntity
import cl.costostock.app.data.local.entity.CompraEntity
import cl.costostock.app.data.local.entity.CompraItemEntity
import cl.costostock.app.data.local.entity.MetricasVentas
import cl.costostock.app.domain.co2.Co2Calculator
import cl.costostock.app.model.Compra
import cl.costostock.app.model.ItemCarrito
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale
import kotlin.random.Random

/** Carrito, pasarela de pago simulada y emisión de vouchers. */
class CompraRepository(private val db: AppDatabase) {

    private val carritoDao = db.carritoDao()
    private val compraDao = db.compraDao()
    private val productoDao = db.productoDao()

    // ---------- Carrito ----------

    fun carrito(usuarioId: Long): Flow<List<ItemCarrito>> =
        carritoDao.observarItems(usuarioId).map { lista -> lista.map { it.aModelo() } }

    fun cantidadEnCarrito(usuarioId: Long): Flow<Int> = carritoDao.observarCantidadTotal(usuarioId)

    /** Agrega unidades sumando a lo que ya había, sin superar el stock. */
    suspend fun agregarAlCarrito(usuarioId: Long, productoId: Long, cantidad: Int): Result<Unit> {
        val producto = productoDao.obtenerPorId(productoId)
            ?: return Result.failure(IllegalStateException("El producto ya no existe"))
        val existente = carritoDao.buscar(usuarioId, productoId)
        val total = (existente?.cantidad ?: 0) + cantidad
        if (total > producto.stock) {
            return Result.failure(IllegalStateException("Solo quedan ${producto.stock} unidades"))
        }
        carritoDao.guardar(
            CarritoItemEntity(
                id = existente?.id ?: 0,
                usuarioId = usuarioId,
                productoId = productoId,
                cantidad = total
            )
        )
        return Result.success(Unit)
    }

    suspend fun cambiarCantidad(itemId: Long, cantidad: Int) =
        if (cantidad <= 0) carritoDao.eliminar(itemId) else carritoDao.actualizarCantidad(itemId, cantidad)

    suspend fun quitar(itemId: Long) = carritoDao.eliminar(itemId)

    // ---------- Compra ----------

    /**
     * Simula la pasarela de pago y, si todo es válido, en una sola transacción:
     * descuenta stock, registra la compra con su CO2 evitado y vacía el carrito.
     */
    suspend fun pagar(usuarioId: Long, ultimos4Tarjeta: String): Result<Long> {
        delay(1_500) // tiempo de respuesta simulado de la pasarela de pago
        return try {
            val compraId = db.withTransaction {
                val items = carritoDao.obtenerItems(usuarioId)
                check(items.isNotEmpty()) { "Tu carrito está vacío" }
                val ahora = System.currentTimeMillis()
                items.forEach { item ->
                    check(item.producto.vigenciaHasta > ahora) {
                        "La oferta de ${item.producto.nombre} ya expiró"
                    }
                    val filas = productoDao.descontarStock(item.producto.id, item.item.cantidad)
                    check(filas == 1) { "No hay stock suficiente de ${item.producto.nombre}" }
                }
                val co2Items = items.map {
                    Co2Calculator.co2Evitado(it.producto.co2PorUnidadKg, it.item.cantidad)
                }
                val id = compraDao.insertarCompra(
                    CompraEntity(
                        usuarioId = usuarioId,
                        codigoVoucher = generarCodigo(),
                        fecha = ahora,
                        total = items.sumOf { it.producto.precioOferta * it.item.cantidad },
                        co2TotalKg = co2Items.sum(),
                        ultimos4Tarjeta = ultimos4Tarjeta
                    )
                )
                compraDao.insertarItems(items.mapIndexed { i, it ->
                    CompraItemEntity(
                        compraId = id,
                        productoId = it.producto.id,
                        proveedorId = it.producto.proveedorId,
                        nombreProducto = it.producto.nombre,
                        cantidad = it.item.cantidad,
                        precioUnitario = it.producto.precioOferta,
                        co2Kg = co2Items[i],
                        puntoRetiro = "${it.producto.puntoRetiro}, ${it.producto.comuna}"
                    )
                })
                carritoDao.vaciar(usuarioId)
                id
            }
            Result.success(compraId)
        } catch (e: IllegalStateException) {
            Result.failure(e)
        }
    }

    fun compras(usuarioId: Long): Flow<List<Compra>> =
        compraDao.observarDeUsuario(usuarioId).map { lista -> lista.map { it.aModelo() } }

    fun compra(id: Long): Flow<Compra?> = compraDao.observarPorId(id).map { it?.aModelo() }

    fun metricasProveedor(proveedorId: Long): Flow<MetricasVentas> =
        compraDao.observarMetricasProveedor(proveedorId)

    private fun generarCodigo(): String {
        val letras = ('A'..'Z').filter { it != 'O' && it != 'I' }
        val parte = (1..4).map { letras.random() }.joinToString("")
        return String.format(Locale.US, "CS-%s-%04d", parte, Random.nextInt(0, 10_000))
    }
}
