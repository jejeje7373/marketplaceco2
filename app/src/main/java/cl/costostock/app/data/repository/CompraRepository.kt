package cl.costostock.app.data.repository

import cl.costostock.app.data.local.DatosDePrueba
import cl.costostock.app.data.local.Transaccion
import cl.costostock.app.data.local.aModelo
import cl.costostock.app.data.local.dao.CarritoDao
import cl.costostock.app.data.local.dao.CompraDao
import cl.costostock.app.data.local.dao.ProductoDao
import cl.costostock.app.data.local.entity.CarritoItemEntity
import cl.costostock.app.data.local.entity.MetricasVentas
import cl.costostock.app.data.remote.ErrorRemoto
import cl.costostock.app.data.remote.aEntidad
import cl.costostock.app.data.remote.api.VouchersApiService
import cl.costostock.app.data.remote.dto.CambioEstadoVoucherDto
import cl.costostock.app.data.remote.dto.CrearVoucherDto
import cl.costostock.app.data.remote.dto.ItemVoucherRequestDto
import cl.costostock.app.data.remote.dto.VoucherDto
import cl.costostock.app.data.remote.exigirExito
import cl.costostock.app.data.remote.llamarApi
import cl.costostock.app.model.Compra
import cl.costostock.app.model.EstadoVoucher
import cl.costostock.app.model.ItemCarrito
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

/**
 * Carrito (solo local, en Room) y compras.
 * Los vouchers se emiten en el microservicio ms-vouchers y se guarda una copia en Room
 * para ver el historial sin conexión.
 */
class CompraRepository(
    private val carritoDao: CarritoDao,
    private val compraDao: CompraDao,
    private val productoDao: ProductoDao,
    private val vouchersApi: VouchersApiService,
    private val transaccion: Transaccion
) {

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

    // ---------- Compra (POST /api/vouchers) ----------

    /**
     * 1) Valida el carrito localmente.
     * 2) ms-vouchers revisa el stock con ms-ofertas, lo descuenta y emite el voucher.
     * 3) Se guarda una copia del voucher en Room, se descuenta el stock local y se vacía el carrito
     *    en una sola transacción.
     */
    suspend fun pagar(usuarioId: Long, ultimos4Tarjeta: String): Result<Long> {
        val items = carritoDao.obtenerItems(usuarioId)
        if (items.isEmpty()) return Result.failure(IllegalStateException("Tu carrito está vacío"))
        val ahora = System.currentTimeMillis()
        items.firstOrNull { it.producto.vigenciaHasta <= ahora }?.let {
            return Result.failure(IllegalStateException("La oferta de ${it.producto.nombre} ya expiró"))
        }

        val idempotencyKey = UUID.randomUUID().toString()
        val voucher = llamarApi {
            vouchersApi.crear(
                CrearVoucherDto(
                    items = items.map { ItemVoucherRequestDto(it.producto.id, it.item.cantidad) },
                    idempotencyKey = idempotencyKey
                )
            )
        }.getOrElse { return Result.failure(it) }

        val compraId = transaccion.ejecutar {
            items.forEach { productoDao.descontarStock(it.producto.id, it.item.cantidad) }
            val id = guardarCopiaLocal(voucher, ultimos4Tarjeta)
            carritoDao.vaciar(usuarioId)
            id
        }
        return Result.success(compraId)
    }

    // ---------- Vouchers (GET, PATCH y DELETE en ms-vouchers) ----------

    /**
     * GET /api/vouchers: trae los estados actualizados y los vouchers que falten en Room,
     * y borra los que se anularon desde otro teléfono.
     */
    suspend fun sincronizarVouchers(usuarioId: Long): Result<Int> = llamarApi {
        // se leen antes de consultar, para no borrar una compra que se haga mientras tanto
        sincronizarLista(
            codigosLocales = compraDao.obtenerCodigos(usuarioId),
            remotos = vouchersApi.listar().filter { it.usuarioId == usuarioId }
        )
    }

    /**
     * Sincroniza desde ms-vouchers las ventas que incluyen productos de [proveedorId],
     * para reflejar en el panel compras y anulaciones realizadas de forma remota.
     */
    suspend fun sincronizarVentasProveedor(proveedorId: Long): Result<Int> = llamarApi {
        sincronizarLista(
            codigosLocales = compraDao.obtenerCodigosDeProveedor(proveedorId),
            remotos = vouchersApi.listar().filter { v -> v.items.any { it.proveedorId == proveedorId } }
        )
    }

    private suspend fun sincronizarLista(codigosLocales: List<String>, remotos: List<VoucherDto>): Int {
        remotos.forEach { v ->
            val local = compraDao.obtenerPorCodigo(v.codigo)
            if (local == null) guardarCopiaLocal(v, ultimos4Tarjeta = "----")
            else if (local.estado != v.estado) compraDao.actualizarEstado(v.codigo, v.estado)
        }
        val codigosRemotos = remotos.map { it.codigo }.toSet()
        codigosLocales
            .filter { it !in codigosRemotos && !it.startsWith(DatosDePrueba.PREFIJO_HISTORIAL) }
            .forEach { compraDao.eliminarPorCodigo(it) }
        return remotos.size
    }

    /** PATCH /api/vouchers/{codigo}/estado: el comprador confirma que retiró sus productos. */
    suspend fun marcarRetirado(codigo: String): Result<Unit> = llamarApi {
        val actualizado = vouchersApi.cambiarEstado(codigo, CambioEstadoVoucherDto(EstadoVoucher.RETIRADO.name))
        compraDao.actualizarEstado(codigo, actualizado.estado)
    }

    /** DELETE /api/vouchers/{codigo}: anula la compra; el servidor devuelve el stock a ms-ofertas. */
    suspend fun anular(codigo: String): Result<Unit> = llamarApi {
        vouchersApi.anular(codigo).exigirExito()
        val local = compraDao.obtenerPorCodigo(codigo) ?: return@llamarApi
        transaccion.ejecutar {
            compraDao.obtenerItems(local.id).forEach { productoDao.reponerStock(it.productoId, it.cantidad) }
            compraDao.eliminarPorCodigo(codigo)
        }
    }

    fun compras(usuarioId: Long): Flow<List<Compra>> =
        compraDao.observarDeUsuario(usuarioId).map { lista -> lista.map { it.aModelo() } }

    fun compra(id: Long): Flow<Compra?> = compraDao.observarPorId(id).map { it?.aModelo() }

    fun metricasProveedor(proveedorId: Long): Flow<MetricasVentas> =
        compraDao.observarMetricasProveedor(proveedorId)

    private suspend fun guardarCopiaLocal(voucher: VoucherDto, ultimos4Tarjeta: String): Long {
        val id = compraDao.insertarCompra(voucher.aEntidad(ultimos4Tarjeta))
        compraDao.insertarItems(voucher.items.map { it.aEntidad(id) })
        return id
    }
}
