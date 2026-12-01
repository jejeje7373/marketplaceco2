package cl.costostock.app.viewmodel

import cl.costostock.app.data.repository.ProductoRepository
import cl.costostock.app.data.repository.TiendaRepository
import cl.costostock.app.nativo.UbicacionHelper
import cl.costostock.app.model.Coordenada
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Inicio del comprador: sincronización con ms-ofertas, filtros y ubicación (GPS mockeado). */
class HomeViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val productoRepository = mockk<ProductoRepository>()
    private val tiendaRepository = mockk<TiendaRepository>()
    private val gps = mockk<UbicacionHelper>()

    private fun crear(
        sincronizacion: Result<Int> = Result.success(2),
        sincronizacionTiendas: Result<Unit> = Result.success(Unit),
        ubicacion: Coordenada? = Datos.VALPARAISO
    ): HomeViewModel {
        every { productoRepository.aprobados } returns flowOf(
            listOf(Datos.producto(1, "Pan de molde integral"), Datos.producto(2, "Audífonos", categoria = "Tecnología"))
        )
        coEvery { productoRepository.sincronizar() } returns sincronizacion
        every { tiendaRepository.tiendas } returns flowOf(listOf(Datos.tienda()))
        coEvery { tiendaRepository.sincronizar() } returns sincronizacionTiendas
        every { gps.ultimaUbicacion } returns ubicacion
        return HomeViewModel(productoRepository, tiendaRepository, gps)
    }

    @Test
    fun al_abrir_sincroniza_y_muestra_las_ofertas_cercanas() = runTest {
        val vm = crear()
        observar(vm.uiState)

        coVerify { productoRepository.sincronizar() }
        coVerify { tiendaRepository.sincronizar() }
        assertNull(vm.uiState.value.mensaje)
        assertEquals(2, vm.uiState.value.productos.size)
        assertEquals(2, vm.uiState.value.tiendas.single().ofertasActivas)
        assertFalse(vm.uiState.value.sinConexion)
    }

    @Test
    fun sin_conexion_avisa_y_sigue_mostrando_datos_locales() = runTest {
        val vm = crear(sincronizacion = Result.failure(Exception("sin red")))
        observar(vm.uiState)

        assertTrue(vm.uiState.value.sinConexion)
        assertTrue(vm.uiState.value.mensaje!!.contains("Sin conexión"))
        assertEquals(2, vm.uiState.value.productos.size)

        vm.mensajeMostrado()
        assertNull(vm.uiState.value.mensaje)
    }

    @Test
    fun si_solo_falla_ms_usuarios_avisa_por_las_tiendas_pero_no_dice_que_las_ofertas_estan_sin_conexion() = runTest {
        val vm = crear(sincronizacionTiendas = Result.failure(Exception("sin red")))
        observar(vm.uiState)

        assertFalse(vm.uiState.value.sinConexion)
        assertTrue(vm.uiState.value.mensaje!!.contains("tiendas"))
    }

    @Test
    fun filtros_de_busqueda_categoria_y_radio() = runTest {
        val vm = crear()
        observar(vm.uiState)

        vm.onBusquedaChange("pan")
        assertEquals(1, vm.uiState.value.productos.size)

        vm.onBusquedaChange("")
        vm.onCategoriaChange("Tecnología")
        assertEquals("Audífonos", vm.uiState.value.productos.single().producto.nombre)
        assertTrue(vm.uiState.value.filtros.activos)

        vm.limpiarFiltros()
        vm.onRadioKmChange(0.0)
        assertTrue(vm.uiState.value.productos.isEmpty())
    }

    @Test
    fun seleccionar_tienda_y_alternar_cercania() = runTest {
        val vm = crear()
        observar(vm.uiState)

        vm.seleccionarTienda(8)
        assertEquals(8L, vm.uiState.value.tiendaSeleccionada?.tienda?.id)

        vm.alternarCercania()
        assertFalse(vm.uiState.value.ordenandoPorCercania)
    }

    @Test
    fun sin_ubicacion_muestra_todas_las_ofertas_y_pide_el_permiso_una_vez() = runTest {
        val vm = crear(ubicacion = null)
        observar(vm.uiState)

        assertEquals(2, vm.uiState.value.productos.size)
        assertNull(vm.uiState.value.productos.first().distanciaKm)
        assertFalse(vm.uiState.value.ordenandoPorCercania)
        assertTrue(vm.debeSolicitarUbicacion())
        assertFalse(vm.debeSolicitarUbicacion())
    }

    @Test
    fun permiso_de_ubicacion_rechazado_muestra_mensaje() = runTest {
        val vm = crear(ubicacion = null)
        observar(vm.uiState)

        vm.onPermisoUbicacion(false)

        assertTrue(vm.uiState.value.mensaje!!.contains("Activa la ubicación"))
    }

    @Test
    fun gps_apagado_muestra_mensaje() = runTest {
        val vm = crear(ubicacion = null)
        observar(vm.uiState)
        coEvery { gps.obtenerUbicacion() } returns null

        vm.onPermisoUbicacion(true)

        assertTrue(vm.uiState.value.mensaje!!.contains("GPS"))
    }

    @Test
    fun ubicacion_fuera_de_la_region_avisa() = runTest {
        val vm = crear(ubicacion = null)
        observar(vm.uiState)
        coEvery { gps.obtenerUbicacion() } returns Datos.SANTIAGO

        vm.onPermisoUbicacion(true)

        assertTrue(vm.uiState.value.mensaje!!.contains("fuera"))
        assertFalse(vm.uiState.value.ubicacionEnRegion)
        // el radio no se aplica desde Santiago: se muestran todas, sin distancias
        assertEquals(2, vm.uiState.value.productos.size)
        assertNull(vm.uiState.value.productos.first().distanciaKm)
        assertFalse(vm.uiState.value.ordenandoPorCercania)
    }

    @Test
    fun sin_ubicacion_los_filtros_siguen_funcionando_y_el_radio_no_se_aplica() = runTest {
        val vm = crear(ubicacion = null)
        observar(vm.uiState)

        vm.onRadioKmChange(0.0)
        assertEquals(2, vm.uiState.value.productos.size)

        vm.onCategoriaChange("Tecnología")
        assertEquals("Audífonos", vm.uiState.value.productos.single().producto.nombre)
    }

    @Test
    fun ubicacion_en_la_region_ordena_por_cercania() = runTest {
        val vm = crear(ubicacion = null)
        observar(vm.uiState)
        coEvery { gps.obtenerUbicacion() } returns Datos.VALPARAISO

        vm.onPermisoUbicacion(true)

        assertTrue(vm.uiState.value.ordenandoPorCercania)
        assertTrue(vm.uiState.value.ubicacionEnRegion)
        assertEquals(2, vm.uiState.value.productos.size)
    }
}
