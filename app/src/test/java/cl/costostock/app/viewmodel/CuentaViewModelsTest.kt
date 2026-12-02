package cl.costostock.app.viewmodel

import androidx.lifecycle.SavedStateHandle
import cl.costostock.app.data.repository.AuthRepository
import cl.costostock.app.data.repository.CompraRepository
import cl.costostock.app.data.repository.ProductoRepository
import cl.costostock.app.data.repository.TiendaRepository
import cl.costostock.app.model.DireccionSugerida
import cl.costostock.app.model.Rol
import cl.costostock.app.model.Usuario
import cl.costostock.app.nativo.UbicacionHelper
import cl.costostock.app.testutil.Datos
import cl.costostock.app.testutil.MainDispatcherRule
import cl.costostock.app.testutil.observar
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Login, registro, sesión y perfil público de la tienda. */
class CuentaViewModelsTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val authRepository = mockk<AuthRepository>(relaxed = true)

    // ---------- Login ----------

    @Test
    fun login_con_campos_vacios_no_consulta_la_base_de_datos() = runTest {
        val vm = LoginViewModel(authRepository)

        vm.ingresar()

        assertEquals(1, vm.uiState.value.intentosFallidos)
        assertTrue(vm.uiState.value.email.error != null)
        coVerify(exactly = 0) { authRepository.login(any(), any()) }
    }

    @Test
    fun login_correcto_y_con_error() = runTest {
        val vm = LoginViewModel(authRepository)
        coEvery { authRepository.login("comprador@costostock.cl", "Comprador123") } returns Result.success(Datos.comprador())
        coEvery { authRepository.login("comprador@costostock.cl", "mala") } returns
            Result.failure(IllegalArgumentException("Contraseña incorrecta"))

        vm.usarCuentaDemo("comprador@costostock.cl", "mala")
        vm.ingresar()
        assertEquals("Contraseña incorrecta", vm.uiState.value.errorGeneral)

        vm.onPasswordChange("Comprador123")
        vm.ingresar()
        assertEquals(Rol.COMPRADOR, vm.uiState.value.usuarioIngresado?.rol)
    }

    // ---------- Registro ----------

    private fun RegistroViewModel.llenarComprador() {
        onNombreChange("Camila Rojas")
        onEmailChange("camila@correo.cl")
        onTelefonoChange("+56 9 1234 5678")
        onPasswordChange("Clave1234")
        onConfirmarChange("Clave1234")
        onTerminosChange(true)
    }

    @Test
    fun registro_vacio_muestra_errores() = runTest {
        val vm = RegistroViewModel(authRepository)
        vm.onRolChange(Rol.PROVEEDOR)

        vm.registrar()

        assertEquals(1, vm.uiState.value.intentosFallidos)
        assertTrue(vm.uiState.value.rut.error != null)
        assertTrue(vm.uiState.value.errorTerminos != null)
    }

    @Test
    fun registro_de_comprador_exitoso() = runTest {
        val vm = RegistroViewModel(authRepository)
        coEvery { authRepository.registrar(any()) } returns Result.success(Datos.comprador())
        vm.llenarComprador()

        assertEquals(3, vm.uiState.value.fortalezaPassword)
        vm.registrar()

        assertEquals(1L, vm.uiState.value.usuarioRegistrado?.id)
        coVerify { authRepository.registrar(match { it.rol == Rol.COMPRADOR && it.rut == null }) }
    }

    @Test
    fun registro_de_proveedor_con_datos_de_tienda() = runTest {
        val vm = RegistroViewModel(authRepository)
        coEvery { authRepository.registrar(any()) } returns Result.failure(IllegalArgumentException("Ese correo ya está registrado"))
        vm.onRolChange(Rol.PROVEEDOR)
        vm.llenarComprador()
        vm.onNombreComercialChange("Almacén Central")
        vm.onRutChange("76.123.456-0")
        vm.onDireccionTiendaChange("Av. Libertad 1150")
        vm.onComunaTiendaChange("Viña del Mar")
        vm.setUbicacionMapa(Datos.VALPARAISO, "Av. Libertad 1150", "Viña del Mar")

        vm.registrar()

        assertEquals("Ese correo ya está registrado", vm.uiState.value.errorGeneral)
        coVerify {
            authRepository.registrar(
                match { it.rol == Rol.PROVEEDOR && it.comuna == "Viña del Mar" && it.ubicacion == Datos.VALPARAISO }
            )
        }
    }

    @Test
    fun el_punto_de_la_tienda_debe_estar_en_la_region_y_se_descarta_si_cambia_la_direccion() = runTest {
        val vm = RegistroViewModel(authRepository)

        vm.setUbicacionMapa(Datos.SANTIAGO, "Alameda 100", "Viña del Mar")
        assertNull(vm.uiState.value.ubicacionTienda)
        assertTrue(vm.uiState.value.errorGeneral!!.contains("fuera"))

        vm.setUbicacionMapa(Datos.VALPARAISO, "Calle Uno", "Viña del Mar")
        vm.onDireccionTiendaChange("Calle Uno 123")     // solo agrega el número: el punto sigue sirviendo
        vm.onComunaTiendaChange("Viña del Mar")         // misma comuna
        assertEquals(Datos.VALPARAISO, vm.uiState.value.ubicacionTienda)
        assertNull(vm.uiState.value.errorGeneral)

        vm.onComunaTiendaChange("Quilpué")
        assertNull(vm.uiState.value.ubicacionTienda)

        vm.setUbicacionMapa(Datos.VALPARAISO, "Calle Uno 123", "Viña del Mar")
        vm.onSugerenciaElegida(DireccionSugerida("Blanco 1131", "Valparaíso"))
        assertNull(vm.uiState.value.ubicacionTienda)
        assertEquals("Blanco 1131", vm.uiState.value.direccionTienda.valor)
        assertNull(vm.uiState.value.direccionTienda.error)
        assertEquals("Valparaíso", vm.uiState.value.comunaTienda.valor)

        val sugeridaConCoordenada = cl.costostock.app.model.Catalogos.direccionesSugeridas.first()
        vm.onSugerenciaElegida(sugeridaConCoordenada)
        assertEquals(sugeridaConCoordenada.coordenada, vm.uiState.value.ubicacionTienda)
    }

    @Test
    fun cambiar_la_clave_revalida_la_confirmacion() = runTest {
        val vm = RegistroViewModel(authRepository)
        vm.onPasswordChange("Clave1234")
        vm.onConfirmarChange("Clave1234")
        assertNull(vm.uiState.value.confirmar.error)

        vm.onPasswordChange("Otra12345")
        assertEquals("Las contraseñas no coinciden", vm.uiState.value.confirmar.error)
    }

    // ---------- Sesión ----------

    @Test
    fun sesion_activa_y_cantidad_en_el_carrito() = runTest {
        val usuario = MutableStateFlow<Usuario?>(Datos.comprador())
        val compraRepository = mockk<CompraRepository>()
        every { authRepository.usuarioActual } returns usuario
        every { compraRepository.cantidadEnCarrito(1) } returns flowOf(3)

        val vm = SesionViewModel(authRepository, compraRepository)
        observar(vm.cantidadCarrito)

        assertTrue(vm.estado.value is EstadoSesion.Activa)
        assertEquals(3, vm.cantidadCarrito.value)

        coVerify { authRepository.renovarSesion() } // al abrir la app
        usuario.value = null
        assertEquals(EstadoSesion.SinSesion, vm.estado.value)
        vm.cerrarSesion()
        coVerify { authRepository.cerrarSesion() }
    }

    // ---------- Perfil de tienda ----------

    @Test
    fun tienda_muestra_solo_ofertas_vigentes_por_categoria() = runTest {
        val tiendaRepository = mockk<TiendaRepository>()
        val productoRepository = mockk<ProductoRepository>()
        val gps = mockk<UbicacionHelper>()
        every { tiendaRepository.tienda(8) } returns flowOf(Datos.tienda())
        every { tiendaRepository.distribucionEstrellas(8) } returns flowOf(mapOf(5 to 4))
        every { productoRepository.deProveedor(8) } returns flowOf(
            listOf(
                Datos.producto(1),
                Datos.producto(2, "Audífonos", categoria = "Tecnología"),
                Datos.producto(3, vigenciaHasta = 1) // vencida: no se muestra
            )
        )
        every { gps.ultimaUbicacion } returns Datos.VALPARAISO

        val vm = TiendaViewModel(SavedStateHandle(mapOf("proveedorId" to 8L)), tiendaRepository, productoRepository, gps)
        observar(vm.uiState)

        assertEquals(2, vm.uiState.value.productos.size)
        assertEquals(listOf("Alimentos", "Tecnología"), vm.uiState.value.categorias)
        assertEquals(64, vm.uiState.value.mayorDescuento)
        assertTrue(vm.uiState.value.distanciaKm!! > 0)

        vm.seleccionarCategoria("Tecnología")
        assertEquals(setOf("Tecnología"), vm.uiState.value.secciones.keys)
        vm.seleccionarCategoria("Tecnología") // tocar de nuevo quita el filtro
        assertNull(vm.uiState.value.categoria)
    }
}
