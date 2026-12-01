package cl.costostock.app.viewmodel

import androidx.lifecycle.SavedStateHandle
import cl.costostock.app.data.repository.AuthRepository
import cl.costostock.app.data.repository.CompraRepository
import cl.costostock.app.data.repository.TiendaRepository
import cl.costostock.app.model.EstadoVoucher
import cl.costostock.app.nativo.NotificacionHelper
import cl.costostock.app.nativo.UbicacionHelper
import cl.costostock.app.testutil.Datos
import cl.costostock.app.testutil.MainDispatcherRule
import cl.costostock.app.testutil.observar
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Carrito, pago (checkout), vouchers e historial de compras. Notificaciones y GPS se mockean. */
class CompraViewModelsTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val compraRepository = mockk<CompraRepository>(relaxed = true)
    private val authRepository = mockk<AuthRepository>()
    private val tiendaRepository = mockk<TiendaRepository>(relaxed = true)
    private val notificaciones = mockk<NotificacionHelper>(relaxed = true)
    private val gps = mockk<UbicacionHelper>()

    init {
        every { authRepository.usuarioActual } returns flowOf(Datos.comprador())
    }

    // ---------- Carrito ----------

    @Test
    fun carrito_avisa_ofertas_que_vencen_en_menos_de_una_hora() = runTest {
        val porVencer = Datos.producto(vigenciaHasta = System.currentTimeMillis() + 30 * 60_000)
        every { compraRepository.carrito(1) } returns flowOf(listOf(Datos.itemCarrito(producto = porVencer)))

        val vm = CarritoViewModel(compraRepository, authRepository, notificaciones)
        observar(vm.uiState)

        verify { notificaciones.notificarOfertaPorVencer(1, "Pan de molde integral", any()) }
        assertEquals(1, vm.uiState.value.items.size)
    }

    @Test
    fun carrito_cambiar_cantidad_respeta_el_stock_y_quitar() = runTest {
        every { compraRepository.carrito(1) } returns flowOf(emptyList())
        val vm = CarritoViewModel(compraRepository, authRepository, notificaciones)
        val item = Datos.itemCarrito(cantidad = 2, producto = Datos.producto(stock = 3))

        vm.cambiarCantidad(item, +5)
        vm.quitar(item)

        coVerify { compraRepository.cambiarCantidad(1, 3) }
        coVerify { compraRepository.quitar(1) }
    }

    // ---------- Checkout ----------

    private fun checkout(): CheckoutViewModel {
        every { compraRepository.carrito(1) } returns flowOf(listOf(Datos.itemCarrito(cantidad = 2)))
        every { gps.ultimaUbicacion } returns Datos.VALPARAISO
        return CheckoutViewModel(compraRepository, authRepository, notificaciones, gps)
    }

    private fun CheckoutViewModel.llenarTarjeta() {
        onTitularChange("Camila Rojas")
        onNumeroChange("4242 4242 4242 4242")
        onVencimientoChange("1235")
        onCvvChange("123")
    }

    @Test
    fun checkout_calcula_total_y_co2_del_traslado_con_el_gps() = runTest {
        val vm = checkout()
        observar(vm.uiState)

        assertEquals(1980, vm.uiState.value.total)
        assertTrue(vm.uiState.value.distanciaKm in 1.0..10.0)
        assertTrue(vm.uiState.value.co2Neto < vm.uiState.value.co2Total)
    }

    @Test
    fun checkout_con_tarjeta_invalida_no_paga() = runTest {
        val vm = checkout()
        observar(vm.uiState)

        vm.pagar()

        assertEquals(1, vm.uiState.value.form.intentosFallidos)
        coVerify(exactly = 0) { compraRepository.pagar(any(), any()) }
    }

    @Test
    fun checkout_pago_exitoso_notifica_y_vibra() = runTest {
        val vm = checkout()
        observar(vm.uiState)
        coEvery { compraRepository.pagar(1, "4242") } returns Result.success(5)
        every { compraRepository.compra(5) } returns flowOf(Datos.compra())

        vm.llenarTarjeta()
        vm.pagar()

        assertEquals(5L, vm.uiState.value.form.compraExitosaId)
        verify { notificaciones.notificarVoucher(1, "CS-ABCD-0001", 5.0) }
        verify { notificaciones.vibrar() }
    }

    @Test
    fun checkout_error_del_servidor_se_muestra() = runTest {
        val vm = checkout()
        observar(vm.uiState)
        coEvery { compraRepository.pagar(any(), any()) } returns Result.failure(Exception("Solo quedan 2 unidades"))

        vm.llenarTarjeta()
        vm.pagar()

        assertEquals("Solo quedan 2 unidades", vm.uiState.value.form.errorGeneral)
        assertFalse(vm.uiState.value.form.procesando)
    }

    // ---------- Voucher ----------

    private fun voucher(estado: EstadoVoucher = EstadoVoucher.EMITIDO): VoucherViewModel {
        every { compraRepository.compra(1) } returns flowOf(Datos.compra(estado))
        every { tiendaRepository.tiendas } returns flowOf(listOf(Datos.tienda()))
        every { tiendaRepository.calificacionesDeCompra(1) } returns flowOf(emptyMap())
        return VoucherViewModel(SavedStateHandle(mapOf("compraId" to 1L)), compraRepository, tiendaRepository)
    }

    @Test
    fun voucher_emitido_se_puede_marcar_como_retirado() = runTest {
        val vm = voucher()
        observar(vm.uiState)
        coEvery { compraRepository.marcarRetirado("CS-ABCD-0001") } returns Result.success(Unit)

        assertTrue(vm.uiState.value.puedeModificarse)
        assertEquals(listOf(8L), vm.uiState.value.tiendasDeLaCompra)
        vm.marcarRetirado()

        assertTrue(vm.uiState.value.mensaje!!.contains("Retiro confirmado"))
        assertFalse(vm.uiState.value.procesando)
        vm.mensajeMostrado()
        assertNull(vm.uiState.value.mensaje)
    }

    @Test
    fun voucher_retirado_no_se_puede_modificar() = runTest {
        val vm = voucher(EstadoVoucher.RETIRADO)
        observar(vm.uiState)

        assertFalse(vm.uiState.value.puedeModificarse)
    }

    @Test
    fun anular_voucher_exitoso_y_con_error() = runTest {
        val vm = voucher()
        observar(vm.uiState)
        coEvery { compraRepository.anular("CS-ABCD-0001") } returns Result.failure(Exception("No hay conexión"))

        vm.anular()
        assertEquals("No hay conexión", vm.uiState.value.mensaje)
        assertFalse(vm.uiState.value.anulado)

        coEvery { compraRepository.anular("CS-ABCD-0001") } returns Result.success(Unit)
        vm.anular()
        assertTrue(vm.uiState.value.anulado)
    }

    @Test
    fun calificar_tienda() = runTest {
        val vm = voucher()
        observar(vm.uiState)

        coEvery { tiendaRepository.calificar("CS-ABCD-0001", 8, 5) } returns Result.success(Unit)
        coEvery { tiendaRepository.calificar("CS-ABCD-0001", 8, 3) } returns Result.failure(Exception("No hay conexión"))

        vm.calificar(8, 0)   // inválida: se ignora
        vm.calificar(8, 5)
        coVerify(exactly = 1) { tiendaRepository.calificar(any(), any(), any()) }
        assertTrue(vm.uiState.value.mensaje!!.contains("Gracias"))

        vm.calificar(8, 3)
        assertEquals("No hay conexión", vm.uiState.value.mensaje)
    }

    // ---------- Historial ----------

    @Test
    fun historial_sincroniza_vouchers_y_suma_el_impacto() = runTest {
        every { compraRepository.compras(1) } returns flowOf(listOf(Datos.compra(), Datos.compra()))

        val vm = ComprasViewModel(compraRepository, authRepository)
        observar(vm.uiState)

        coVerify { compraRepository.sincronizarVouchers(1) }
        assertEquals(10.0, vm.uiState.value.co2Total, 0.01)
        assertEquals(3960, vm.uiState.value.totalGastado)
        assertEquals(4, vm.uiState.value.unidades)
    }
}
