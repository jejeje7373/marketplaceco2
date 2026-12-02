package cl.costostock.app.viewmodel

import cl.costostock.app.data.local.entity.MetricasVentas
import cl.costostock.app.data.repository.AuthRepository
import cl.costostock.app.data.repository.CompraRepository
import cl.costostock.app.data.repository.EdicionOferta
import cl.costostock.app.data.repository.ProductoRepository
import cl.costostock.app.data.repository.TiendaRepository
import cl.costostock.app.model.DireccionSugerida
import cl.costostock.app.model.EstadoPublicacion
import cl.costostock.app.model.Pregunta
import cl.costostock.app.model.PreguntaPorModerar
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Panel del proveedor (CRUD de ofertas), formulario de publicación y moderación del administrador. */
class ProveedorViewModelsTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val productoRepository = mockk<ProductoRepository>(relaxed = true)
    private val compraRepository = mockk<CompraRepository>()
    private val authRepository = mockk<AuthRepository>(relaxed = true)
    private val tiendaRepository = mockk<TiendaRepository>()
    private val gps = mockk<UbicacionHelper>()

    // ---------- Panel: editar y eliminar ofertas ----------

    private fun panel(): PanelProveedorViewModel {
        every { authRepository.usuarioActual } returns flowOf(Datos.proveedor())
        every { productoRepository.deProveedor(8) } returns flowOf(
            listOf(Datos.producto(1), Datos.producto(2, estado = EstadoPublicacion.PENDIENTE))
        )
        every { productoRepository.preguntasSinResponder(8) } returns flowOf(1)
        every { compraRepository.metricasProveedor(8) } returns flowOf(MetricasVentas(18, 50_000, 40.0))
        coEvery { productoRepository.sincronizar() } returns Result.success(2)
        coEvery { productoRepository.sincronizarPreguntas() } returns Result.success(Unit)
        coEvery { compraRepository.sincronizarVentasProveedor(any()) } returns Result.success(0)
        return PanelProveedorViewModel(productoRepository, compraRepository, authRepository)
    }

    @Test
    fun panel_sincroniza_y_cuenta_ofertas_activas_y_pendientes() = runTest {
        val vm = panel()
        observar(vm.uiState)

        coVerify { productoRepository.sincronizar() }
        coVerify { productoRepository.sincronizarPreguntas() }
        coVerify { compraRepository.sincronizarVentasProveedor(8) }
        assertEquals(1, vm.uiState.value.activos)
        assertEquals(1, vm.uiState.value.pendientes)
        assertEquals(18, vm.uiState.value.metricas.unidades)
    }

    @Test
    fun editar_con_datos_invalidos_no_llama_al_servidor() = runTest {
        val vm = panel()
        observar(vm.uiState)

        vm.editar(Datos.producto(), "Descripción válida del pan", "5000", "10") // oferta > original (2790)

        assertTrue(vm.uiState.value.mensaje!!.isNotBlank())
        coVerify(exactly = 0) { productoRepository.editar(any(), any()) }
    }

    @Test
    fun editar_valido_envia_put() = runTest {
        val vm = panel()
        observar(vm.uiState)
        coEvery { productoRepository.editar(any(), any()) } returns Result.success(Unit)

        vm.editar(Datos.producto(), "Pan integral fresco del día", "890", "5")

        coVerify { productoRepository.editar(any(), EdicionOferta("Pan integral fresco del día", 890, 5)) }
        assertTrue(vm.uiState.value.mensaje!!.contains("actualizada"))
        vm.mensajeMostrado()
        assertNull(vm.uiState.value.mensaje)
    }

    @Test
    fun eliminar_muestra_el_resultado() = runTest {
        val vm = panel()
        observar(vm.uiState)
        coEvery { productoRepository.eliminar(1) } returns Result.failure(Exception("No existe la oferta 1"))

        vm.eliminar(Datos.producto())

        assertEquals("No existe la oferta 1", vm.uiState.value.mensaje)
        assertFalse(vm.uiState.value.procesando)
    }

    // ---------- Publicar ----------

    private fun publicar(aprobado: Boolean = true): PublicarProductoViewModel {
        every { authRepository.usuarioActual } returns flowOf(Datos.proveedor(aprobado))
        return PublicarProductoViewModel(productoRepository, authRepository, gps)
    }

    private fun PublicarProductoViewModel.llenar() {
        onNombreChange("Pan de molde")
        onDescripcionChange("Pan de molde integral que vence mañana")
        onCategoriaChange("Alimentos")
        onPrecioOriginalChange("2790")
        onPrecioOfertaChange("990")
        onStockChange("20")
        onVigenciaChange("24")
        onImagenSeleccionada("/fotos/pan.jpg")
    }

    @Test
    fun publicar_prellena_la_direccion_de_la_tienda() = runTest {
        val vm = publicar()

        assertEquals("Av. Libertad 1150", vm.uiState.value.direccion.valor)
        assertEquals("Viña del Mar", vm.uiState.value.comuna.valor)
    }

    @Test
    fun publicar_formulario_vacio_marca_errores() = runTest {
        val vm = publicar()
        vm.onImagenSeleccionada(null)

        vm.publicar()

        assertEquals("Revisa los campos marcados en rojo", vm.uiState.value.mensaje)
        assertTrue(vm.uiState.value.errorImagen != null)
        coVerify(exactly = 0) { productoRepository.publicar(any()) }
    }

    @Test
    fun publicar_valido_envia_post_al_microservicio() = runTest {
        val vm = publicar()
        coEvery { productoRepository.publicar(any()) } returns Result.success(22)
        vm.llenar()

        assertEquals(64, vm.uiState.value.descuento)
        assertEquals(2.5, vm.uiState.value.co2PorUnidad!!, 0.01)
        vm.publicar()

        assertTrue(vm.uiState.value.publicado)
        coVerify { productoRepository.publicar(match { it.nombre == "Pan de molde" && it.stock == 20 }) }
        vm.reiniciar()
        assertEquals("", vm.uiState.value.nombre.valor)
    }

    @Test
    fun publicar_sin_servidor_muestra_el_error() = runTest {
        val vm = publicar()
        coEvery { productoRepository.publicar(any()) } returns Result.failure(Exception("No hay conexión"))
        vm.llenar()

        vm.publicar()

        assertFalse(vm.uiState.value.publicado)
        assertEquals("No hay conexión", vm.uiState.value.mensaje)
        vm.mensajeMostrado()
        assertNull(vm.uiState.value.mensaje)
    }

    @Test
    fun proveedor_sin_aprobar_no_puede_publicar_hasta_que_lo_validan() = runTest {
        val cuenta = MutableStateFlow<Usuario?>(Datos.proveedor(aprobado = false))
        every { authRepository.usuarioActual } returns cuenta
        val vm = PublicarProductoViewModel(productoRepository, authRepository, gps)

        coVerify { authRepository.renovarSesion() } // pregunta si ya lo aprobaron
        vm.publicar()
        assertTrue(vm.uiState.value.mensaje!!.contains("validada"))

        vm.onDireccionChange("Blanco 1131")
        cuenta.value = Datos.proveedor(aprobado = true)
        assertTrue(vm.uiState.value.proveedorAprobado)
        assertEquals("Blanco 1131", vm.uiState.value.direccion.valor) // no borra lo que ya escribió
    }

    @Test
    fun cambiar_el_precio_original_revalida_la_oferta() = runTest {
        val vm = publicar()
        vm.onPrecioOriginalChange("2790")
        vm.onPrecioOfertaChange("990")
        assertNull(vm.uiState.value.precioOferta.error)

        vm.onPrecioOriginalChange("500")
        assertTrue(vm.uiState.value.precioOferta.error != null)
    }

    @Test
    fun ubicacion_por_gps_y_por_mapa() = runTest {
        val vm = publicar()

        coEvery { gps.obtenerUbicacion() } returns null
        vm.usarUbicacionActual()
        assertTrue(vm.uiState.value.mensaje!!.contains("GPS"))

        coEvery { gps.obtenerUbicacion() } returns Datos.SANTIAGO
        vm.usarUbicacionActual()
        assertNull(vm.uiState.value.ubicacionGps)

        coEvery { gps.obtenerUbicacion() } returns Datos.VALPARAISO
        vm.usarUbicacionActual()
        assertEquals(Datos.VALPARAISO, vm.uiState.value.ubicacionGps)

        vm.setUbicacionMapa(Datos.SANTIAGO, "Alameda 100", "Viña del Mar")
        assertTrue(vm.uiState.value.mensaje!!.contains("fuera"))
        assertEquals(Datos.VALPARAISO, vm.uiState.value.ubicacionGps) // conserva el punto válido

        vm.setUbicacionMapa(Datos.VALPARAISO, "Blanco 1131", "Valparaíso")
        assertEquals("Valparaíso", vm.uiState.value.comuna.valor)

        vm.onSugerenciaElegida(DireccionSugerida("Av. Borgoño 21300", "Concón"))
        assertNull(vm.uiState.value.ubicacionGps) // el punto anterior era de otra dirección
        assertEquals("Concón", vm.uiState.value.comuna.valor)
        assertNull(vm.uiState.value.direccion.error)

        vm.onDireccionChange("Calle")
        vm.onComunaChange("Santiago")
        assertTrue(vm.uiState.value.direccion.error != null)
        assertTrue(vm.uiState.value.comuna.error != null)

        vm.onPermisoDenegado("cámara")
        assertTrue(vm.uiState.value.mensaje!!.contains("cámara"))
    }

    // ---------- Administrador ----------

    private val pregunta = PreguntaPorModerar(
        Pregunta(5, 1, 3, "Ana", "¿Tiene garantía?", null, 0, EstadoPublicacion.PENDIENTE), "Audífonos", "TechZone"
    )

    private fun admin(sincronizacionPendientes: Result<Unit> = Result.success(Unit)): AdminViewModel {
        every { productoRepository.pendientes } returns flowOf(listOf(Datos.producto(9, estado = EstadoPublicacion.PENDIENTE)))
        every { tiendaRepository.proveedoresPendientes } returns flowOf(listOf(Datos.proveedor(false)))
        every { productoRepository.preguntasPendientes } returns flowOf(listOf(pregunta))
        coEvery { productoRepository.sincronizar() } returns Result.success(1)
        coEvery { productoRepository.sincronizarPreguntas() } returns Result.success(Unit)
        coEvery { tiendaRepository.sincronizarPendientes() } returns sincronizacionPendientes
        return AdminViewModel(productoRepository, tiendaRepository)
    }

    @Test
    fun admin_avisa_si_no_pudo_actualizar_las_solicitudes() = runTest {
        val vm = admin(sincronizacionPendientes = Result.failure(Exception("No hay conexión")))
        observar(vm.uiState)

        assertEquals("No hay conexión", vm.uiState.value.mensaje)
        coVerify { productoRepository.sincronizarPreguntas() }
    }

    @Test
    fun admin_aprueba_y_rechaza_publicaciones_en_el_microservicio() = runTest {
        val vm = admin()
        observar(vm.uiState)
        val p = vm.uiState.value.publicaciones.single()
        coEvery { productoRepository.cambiarEstado(9, EstadoPublicacion.APROBADA) } returns Result.success(Unit)
        coEvery { productoRepository.cambiarEstado(9, EstadoPublicacion.RECHAZADA) } returns Result.failure(Exception("sin red"))

        vm.aprobarPublicacion(p)
        assertTrue(vm.uiState.value.mensaje!!.contains("visible"))

        vm.rechazarPublicacion(p)
        assertEquals("sin red", vm.uiState.value.mensaje)
    }

    @Test
    fun admin_modera_preguntas_y_proveedores() = runTest {
        val vm = admin()
        observar(vm.uiState)
        coEvery { productoRepository.moderarPregunta(5, any()) } returns Result.success(Unit)
        coEvery { tiendaRepository.aprobarProveedor(8) } returns Result.success(Unit)
        coEvery { tiendaRepository.rechazarProveedor(8) } returnsMany listOf(
            Result.success(Unit), Result.failure(Exception("Esa cuenta no está esperando aprobación"))
        )

        vm.aprobarPregunta(pregunta)
        assertTrue(vm.uiState.value.mensaje!!.contains("Audífonos"))
        vm.rechazarPregunta(pregunta)
        assertTrue(vm.uiState.value.mensaje!!.contains("rechazada"))
        vm.aprobarProveedor(Datos.proveedor(false))
        assertTrue(vm.uiState.value.mensaje!!.contains("Almacén Central"))
        vm.rechazarProveedor(Datos.proveedor(false))
        assertEquals("Solicitud de proveedor rechazada", vm.uiState.value.mensaje)
        vm.rechazarProveedor(Datos.proveedor(false))
        assertEquals("Esa cuenta no está esperando aprobación", vm.uiState.value.mensaje)
        vm.mensajeMostrado()
        assertNull(vm.uiState.value.mensaje)

        coVerify { productoRepository.moderarPregunta(5, EstadoPublicacion.APROBADA) }
        coVerify { productoRepository.moderarPregunta(5, EstadoPublicacion.RECHAZADA) }
    }

    @Test
    fun etiqueta_de_estado_de_una_publicacion() {
        assertEquals("Activa", Datos.producto().etiquetaEstado())
        assertEquals("Pendiente", Datos.producto(estado = EstadoPublicacion.PENDIENTE).etiquetaEstado())
        assertEquals("Agotado", Datos.producto(stock = 0).etiquetaEstado())
        assertEquals("Expirada", Datos.producto(vigenciaHasta = 1).etiquetaEstado())
    }
}
