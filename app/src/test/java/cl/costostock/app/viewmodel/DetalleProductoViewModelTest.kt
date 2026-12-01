package cl.costostock.app.viewmodel

import androidx.lifecycle.SavedStateHandle
import cl.costostock.app.data.repository.AuthRepository
import cl.costostock.app.data.repository.ClimaRepository
import cl.costostock.app.data.repository.CompraRepository
import cl.costostock.app.data.repository.ProductoRepository
import cl.costostock.app.data.repository.TiendaRepository
import cl.costostock.app.domain.clima.Clima
import cl.costostock.app.model.Producto
import cl.costostock.app.testutil.Datos
import cl.costostock.app.testutil.MainDispatcherRule
import cl.costostock.app.testutil.observar
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Detalle del producto: clima de la API externa, carrito y preguntas al vendedor. */
class DetalleProductoViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val productoRepository = mockk<ProductoRepository>(relaxed = true)
    private val compraRepository = mockk<CompraRepository>()
    private val authRepository = mockk<AuthRepository>()
    private val tiendaRepository = mockk<TiendaRepository>()
    private val climaRepository = mockk<ClimaRepository>()

    private fun crear(
        producto: Producto = Datos.producto(stock = 3),
        clima: Result<Clima> = Result.success(Clima(18.0, 60, 0.0, 10.0, 0))
    ): DetalleProductoViewModel {
        every { productoRepository.producto(1) } returns flowOf(producto)
        every { productoRepository.preguntas(1, 1) } returns flowOf(emptyList())
        every { tiendaRepository.tienda(8) } returns flowOf(Datos.tienda())
        every { authRepository.usuarioActual } returns flowOf(Datos.comprador())
        coEvery { climaRepository.climaActual(any(), any()) } returns clima
        coEvery { productoRepository.sincronizarPreguntas() } returns Result.success(Unit)
        return DetalleProductoViewModel(
            SavedStateHandle(mapOf("productoId" to 1L)),
            productoRepository, compraRepository, authRepository, tiendaRepository, climaRepository
        )
    }

    @Test
    fun consulta_el_clima_del_punto_de_retiro() = runTest {
        val vm = crear()
        observar(vm.uiState)

        val clima = vm.uiState.value.clima as EstadoClima.Listo
        assertEquals("Despejado", clima.clima.descripcion)
        assertEquals("Buen clima para ir a retirar tu compra.", clima.recomendacion)
        coVerify { climaRepository.climaActual(-33.0128, -71.5502) }
    }

    @Test
    fun si_falla_el_clima_se_puede_reintentar() = runTest {
        val vm = crear(clima = Result.failure(Exception()))
        observar(vm.uiState)
        assertTrue(vm.uiState.value.clima is EstadoClima.Error)

        coEvery { climaRepository.climaActual(any(), any()) } returns Result.success(Clima(30.0, 40, 0.0, 5.0, 0))
        vm.cargarClima(Datos.producto())

        assertTrue((vm.uiState.value.clima as EstadoClima.Listo).recomendacion.contains("calor"))
    }

    @Test
    fun la_cantidad_no_supera_el_stock() = runTest {
        val vm = crear()
        observar(vm.uiState)

        repeat(5) { vm.cambiarCantidad(+1) }
        assertEquals(3, vm.uiState.value.form.cantidad)
        assertEquals(7.5, vm.uiState.value.co2Seleccion, 0.01)
        assertTrue(vm.uiState.value.esComprador)
    }

    @Test
    fun agregar_al_carrito() = runTest {
        val vm = crear()
        observar(vm.uiState)
        coEvery { compraRepository.agregarAlCarrito(1, 1, 1) } returns Result.success(Unit)

        vm.agregarAlCarrito()

        assertEquals(1, vm.uiState.value.form.agregados)
        assertEquals("Agregado al carrito 🛒", vm.uiState.value.form.mensaje)
        vm.mensajeMostrado()
        assertNull(vm.uiState.value.form.mensaje)
    }

    @Test
    fun agregar_al_carrito_muestra_error_del_repositorio() = runTest {
        val vm = crear()
        observar(vm.uiState)
        coEvery { compraRepository.agregarAlCarrito(any(), any(), any()) } returns
            Result.failure(IllegalStateException("Solo quedan 3 unidades"))

        vm.agregarAlCarrito()

        assertEquals("Solo quedan 3 unidades", vm.uiState.value.form.mensaje)
    }

    @Test
    fun no_se_agrega_una_oferta_vencida() = runTest {
        val vm = crear(producto = Datos.producto(vigenciaHasta = 1))
        observar(vm.uiState)

        vm.agregarAlCarrito()

        assertEquals("Esta oferta ya no está disponible", vm.uiState.value.form.mensaje)
    }

    @Test
    fun pregunta_valida_se_envia_a_moderacion() = runTest {
        val vm = crear()
        observar(vm.uiState)
        coEvery { productoRepository.preguntasDeUsuario(1, 1) } returns 0
        coEvery { productoRepository.preguntar(1, "¿Tiene azúcar añadida?") } returns Result.success(Unit)

        vm.onPreguntaChange("¿Tiene azúcar añadida?")
        vm.enviarPregunta()

        coVerify { productoRepository.sincronizarPreguntas() } // al abrir el producto
        assertTrue(vm.uiState.value.form.mensaje!!.contains("administrador"))
        assertEquals("", vm.uiState.value.form.pregunta.valor)
    }

    @Test
    fun si_la_pregunta_no_se_puede_enviar_se_conserva_el_texto() = runTest {
        val vm = crear()
        observar(vm.uiState)
        coEvery { productoRepository.preguntasDeUsuario(1, 1) } returns 0
        coEvery { productoRepository.preguntar(any(), any()) } returns Result.failure(Exception("No hay conexión"))

        vm.onPreguntaChange("¿Tiene azúcar añadida?")
        vm.enviarPregunta()

        assertEquals("No hay conexión", vm.uiState.value.form.mensaje)
        assertEquals("¿Tiene azúcar añadida?", vm.uiState.value.form.pregunta.valor)
        assertEquals(false, vm.uiState.value.form.enviando)
    }

    @Test
    fun no_se_permiten_mas_de_dos_preguntas() = runTest {
        val vm = crear()
        observar(vm.uiState)
        coEvery { productoRepository.preguntasDeUsuario(1, 1) } returns 2

        vm.onPreguntaChange("¿Otra pregunta más?")
        vm.enviarPregunta()

        assertTrue(vm.uiState.value.form.pregunta.error!!.contains("2 preguntas"))
        coVerify(exactly = 0) { productoRepository.preguntar(any(), any()) }
    }

    @Test
    fun responder_una_pregunta() = runTest {
        val vm = crear()
        observar(vm.uiState)

        vm.empezarRespuesta(5)
        vm.enviarRespuesta()                    // vacía: error de validación
        assertTrue(vm.uiState.value.form.respuesta.error != null)

        coEvery { productoRepository.responder(5, "Sí, sin azúcar") } returnsMany listOf(
            Result.failure(Exception("No hay conexión")), Result.success(Unit)
        )
        vm.onRespuestaChange("Sí, sin azúcar")
        vm.enviarRespuesta()
        assertEquals("No hay conexión", vm.uiState.value.form.mensaje)
        assertEquals(5L, vm.uiState.value.form.respondiendoId) // sigue abierta para reintentar

        vm.enviarRespuesta()
        assertEquals("Respuesta publicada", vm.uiState.value.form.mensaje)
        assertNull(vm.uiState.value.form.respondiendoId)
    }
}
