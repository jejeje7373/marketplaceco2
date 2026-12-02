package cl.costostock.app.data.repository

import cl.costostock.app.data.local.Transaccion
import cl.costostock.app.data.local.dao.CarritoDao
import cl.costostock.app.data.local.dao.CompraDao
import cl.costostock.app.data.local.dao.ProductoDao
import cl.costostock.app.data.local.entity.CarritoItemEntity
import cl.costostock.app.data.local.entity.CompraEntity
import cl.costostock.app.data.local.entity.CompraItemEntity
import cl.costostock.app.data.remote.api.VouchersApiService
import cl.costostock.app.data.remote.dto.CambioEstadoVoucherDto
import cl.costostock.app.data.remote.dto.CrearVoucherDto
import cl.costostock.app.testutil.Datos
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.IOException

/**
 * Prueba el carrito (Room) y el ciclo del voucher con el microservicio ms-vouchers (Retrofit).
 * La transacción de Room se reemplaza por una que solo ejecuta el bloque.
 */
class CompraRepositoryTest {

    private val carritoDao = mockk<CarritoDao>(relaxed = true)
    private val compraDao = mockk<CompraDao>(relaxed = true)
    private val productoDao = mockk<ProductoDao>(relaxed = true)
    private val api = mockk<VouchersApiService>()
    private val sinTransaccion = object : Transaccion {
        override suspend fun <R> ejecutar(bloque: suspend () -> R): R = bloque()
    }
    private val repo = CompraRepository(carritoDao, compraDao, productoDao, api, sinTransaccion)

    private fun compraLocal(estado: String = "EMITIDO") =
        CompraEntity(3, 1, "CS-ABCD-0001", 0, 1980, 5.0, "4242", estado)

    // ---------- Carrito ----------

    @Test
    fun agregar_falla_si_el_producto_no_existe() = runTest {
        coEvery { productoDao.obtenerPorId(99) } returns null

        assertEquals("El producto ya no existe", repo.agregarAlCarrito(1, 99, 1).exceptionOrNull()?.message)
    }

    @Test
    fun agregar_no_permite_superar_el_stock() = runTest {
        coEvery { productoDao.obtenerPorId(1) } returns Datos.productoEntity(stock = 3)
        coEvery { carritoDao.buscar(1, 1) } returns CarritoItemEntity(7, 1, 1, 2)

        val resultado = repo.agregarAlCarrito(1, 1, 2) // ya tenía 2: 2 + 2 > 3

        assertEquals("Solo quedan 3 unidades", resultado.exceptionOrNull()?.message)
        coVerify(exactly = 0) { carritoDao.guardar(any()) }
    }

    @Test
    fun agregar_suma_a_lo_que_ya_habia_en_el_carrito() = runTest {
        coEvery { productoDao.obtenerPorId(1) } returns Datos.productoEntity(stock = 10)
        coEvery { carritoDao.buscar(1, 1) } returns CarritoItemEntity(7, 1, 1, 2)

        assertTrue(repo.agregarAlCarrito(1, 1, 3).isSuccess)
        coVerify { carritoDao.guardar(CarritoItemEntity(7, 1, 1, 5)) }
    }

    @Test
    fun cambiar_cantidad_a_cero_quita_el_producto() = runTest {
        repo.cambiarCantidad(7, 0)
        repo.cambiarCantidad(8, 4)
        repo.quitar(9)

        coVerify { carritoDao.eliminar(7) }
        coVerify { carritoDao.actualizarCantidad(8, 4) }
        coVerify { carritoDao.eliminar(9) }
    }

    // ---------- Pago: POST /api/vouchers ----------

    @Test
    fun pagar_con_carrito_vacio_falla_sin_llamar_al_servidor() = runTest {
        coEvery { carritoDao.obtenerItems(1) } returns emptyList()

        assertEquals("Tu carrito está vacío", repo.pagar(1, "4242").exceptionOrNull()?.message)
        coVerify(exactly = 0) { api.crear(any()) }
    }

    @Test
    fun pagar_rechaza_ofertas_expiradas() = runTest {
        coEvery { carritoDao.obtenerItems(1) } returns
            listOf(Datos.carritoConProducto(producto = Datos.productoEntity(vigenciaHasta = 1)))

        assertTrue(repo.pagar(1, "4242").exceptionOrNull()!!.message!!.contains("ya expiró"))
    }

    @Test
    fun pagar_sin_conexion_no_modifica_el_carrito() = runTest {
        coEvery { carritoDao.obtenerItems(1) } returns listOf(Datos.carritoConProducto())
        coEvery { api.crear(any()) } throws IOException()

        val resultado = repo.pagar(1, "4242")

        assertTrue(resultado.exceptionOrNull()!!.message!!.contains("No hay conexión"))
        coVerify(exactly = 0) { carritoDao.vaciar(any()) }
        coVerify(exactly = 0) { compraDao.insertarCompra(any()) }
    }

    @Test
    fun pagar_emite_el_voucher_y_guarda_una_copia_local() = runTest {
        val enviado = slot<CrearVoucherDto>()
        coEvery { carritoDao.obtenerItems(1) } returns listOf(Datos.carritoConProducto(cantidad = 2))
        coEvery { api.crear(capture(enviado)) } returns Datos.voucherDto()
        coEvery { compraDao.insertarCompra(any()) } returns 5

        val resultado = repo.pagar(1, "4242")

        assertEquals(5L, resultado.getOrNull())
        assertEquals(1L, enviado.captured.items.single().ofertaId)
        assertEquals(2, enviado.captured.items.single().cantidad)
        coVerify { compraDao.insertarCompra(match { it.codigoVoucher == "CS-ABCD-0001" && it.ultimos4Tarjeta == "4242" }) }
        coVerify { compraDao.insertarItems(match<List<CompraItemEntity>> { it.single().compraId == 5L }) }
        coVerify { productoDao.descontarStock(1, 2) }
        coVerify { carritoDao.vaciar(1) }
    }

    // ---------- Vouchers: GET, PATCH y DELETE ----------

    @Test
    fun sincronizar_agrega_vouchers_nuevos_y_actualiza_estados() = runTest {
        coEvery { api.listar() } returns listOf(
            Datos.voucherDto("CS-NUEV-0001"),
            Datos.voucherDto("CS-ABCD-0001", estado = "RETIRADO")
        )
        coEvery { compraDao.obtenerPorCodigo("CS-NUEV-0001") } returns null
        coEvery { compraDao.obtenerPorCodigo("CS-ABCD-0001") } returns compraLocal("EMITIDO")

        assertEquals(2, repo.sincronizarVouchers(1).getOrNull())
        coVerify { compraDao.insertarCompra(match { it.codigoVoucher == "CS-NUEV-0001" }) }
        coVerify { compraDao.actualizarEstado("CS-ABCD-0001", "RETIRADO") }
    }

    @Test
    fun sincronizar_borra_los_vouchers_anulados_en_otro_telefono_pero_no_el_historial_de_ejemplo() = runTest {
        coEvery { compraDao.obtenerCodigos(1) } returns listOf("CS-ABCD-0001", "CS-ANUL-0002", "CS-HIST-0007")
        coEvery { api.listar() } returns listOf(Datos.voucherDto("CS-ABCD-0001"))
        coEvery { compraDao.obtenerPorCodigo("CS-ABCD-0001") } returns compraLocal()

        repo.sincronizarVouchers(1)

        coVerify(exactly = 1) { compraDao.eliminarPorCodigo(any()) }
        coVerify { compraDao.eliminarPorCodigo("CS-ANUL-0002") }
    }

    @Test
    fun sincronizar_sin_conexion_no_borra_nada_e_ignora_vouchers_de_otros() = runTest {
        coEvery { compraDao.obtenerCodigos(1) } returns listOf("CS-ABCD-0001")
        coEvery { api.listar() } throws IOException()
        assertTrue(repo.sincronizarVouchers(1).isFailure)
        coVerify(exactly = 0) { compraDao.eliminarPorCodigo(any()) }

        // una tienda o el administrador reciben vouchers de otras personas: no se guardan como propios
        coEvery { compraDao.obtenerCodigos(8) } returns emptyList()
        coEvery { api.listar() } returns listOf(Datos.voucherDto())
        assertEquals(0, repo.sincronizarVouchers(8).getOrNull())
        coVerify(exactly = 0) { compraDao.insertarCompra(any()) }
    }

    @Test
    fun marcar_retirado_envia_patch_y_actualiza_room() = runTest {
        coEvery { api.cambiarEstado("CS-ABCD-0001", CambioEstadoVoucherDto("RETIRADO")) } returns
            Datos.voucherDto(estado = "RETIRADO")

        assertTrue(repo.marcarRetirado("CS-ABCD-0001").isSuccess)
        coVerify { compraDao.actualizarEstado("CS-ABCD-0001", "RETIRADO") }
    }

    @Test
    fun anular_borra_el_voucher_y_repone_el_stock_local() = runTest {
        coEvery { api.anular("CS-ABCD-0001") } returns Response.success(Unit)
        coEvery { compraDao.obtenerPorCodigo("CS-ABCD-0001") } returns compraLocal()
        coEvery { compraDao.obtenerItems(3) } returns
            listOf(CompraItemEntity(1, 3, 1, 8, "Pan", 2, 990, 5.0, "Av. Libertad 1150"))

        assertTrue(repo.anular("CS-ABCD-0001").isSuccess)
        coVerify { productoDao.reponerStock(1, 2) }
        coVerify { compraDao.eliminarPorCodigo("CS-ABCD-0001") }
    }

    @Test
    fun anular_un_voucher_retirado_muestra_el_error_del_servidor() = runTest {
        coEvery { api.anular("CS-ABCD-0001") } returns Response.error(
            409, """{"error":"No se puede anular un voucher que ya fue retirado"}""".toResponseBody()
        )

        val resultado = repo.anular("CS-ABCD-0001")

        assertEquals("No se puede anular un voucher que ya fue retirado", resultado.exceptionOrNull()?.message)
        coVerify(exactly = 0) { compraDao.eliminarPorCodigo(any()) }
    }

    @Test
    fun los_flujos_de_compras_convierten_a_modelos() = runTest {
        every { carritoDao.observarItems(1) } returns flowOf(listOf(Datos.carritoConProducto(cantidad = 3)))
        every { carritoDao.observarCantidadTotal(1) } returns flowOf(3)

        assertEquals(3, repo.carrito(1).first().single().cantidad)
        assertEquals(3, repo.cantidadEnCarrito(1).first())
    }

    @Test
    fun pagar_envia_idempotency_key_no_vacia() = runTest {
        val enviado = slot<CrearVoucherDto>()
        coEvery { carritoDao.obtenerItems(1) } returns listOf(Datos.carritoConProducto(cantidad = 1))
        coEvery { api.crear(capture(enviado)) } returns Datos.voucherDto()
        coEvery { compraDao.insertarCompra(any()) } returns 5

        val resultado = repo.pagar(1, "4242")

        assertTrue(resultado.isSuccess)
        assertTrue(enviado.captured.idempotencyKey?.isNotBlank() == true)
    }

    @Test
    fun sincronizar_ventas_proveedor_guarda_remotas_y_respeta_historial() = runTest {
        coEvery { compraDao.obtenerCodigosDeProveedor(8) } returns listOf("CS-VIEJ-0001", "CS-HIST-0001")
        coEvery { api.listar() } returns listOf(Datos.voucherDto(codigo = "CS-PROV-0001").copy(usuarioId = 0))
        coEvery { compraDao.obtenerPorCodigo("CS-PROV-0001") } returns null
        coEvery { compraDao.insertarCompra(any()) } returns 9L

        val resultado = repo.sincronizarVentasProveedor(8)

        assertEquals(1, resultado.getOrNull())
        coVerify { compraDao.insertarCompra(any()) }
        coVerify { compraDao.eliminarPorCodigo("CS-VIEJ-0001") }
        coVerify(exactly = 0) { compraDao.eliminarPorCodigo("CS-HIST-0001") }
    }

    @Test
    fun anular_cuando_no_existe_copia_local_termina_con_exito() = runTest {
        coEvery { api.anular("CS-REM-0001") } returns retrofit2.Response.success(Unit)
        coEvery { compraDao.obtenerPorCodigo("CS-REM-0001") } returns null

        val resultado = repo.anular("CS-REM-0001")

        assertTrue(resultado.isSuccess)
        coVerify(exactly = 0) { compraDao.eliminarPorCodigo(any()) }
    }
}
