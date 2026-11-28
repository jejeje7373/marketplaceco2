package cl.costostock.app.data.repository

import cl.costostock.app.data.local.dao.PreguntaDao
import cl.costostock.app.data.local.dao.ProductoDao
import cl.costostock.app.data.local.dao.UsuarioDao
import cl.costostock.app.data.local.entity.PreguntaEntity
import cl.costostock.app.data.remote.api.OfertasApiService
import cl.costostock.app.data.remote.dto.CambioEstadoOfertaDto
import cl.costostock.app.data.remote.dto.OfertaDto
import cl.costostock.app.data.remote.dto.OfertaRequestDto
import cl.costostock.app.model.EstadoPublicacion
import cl.costostock.app.model.Rol
import cl.costostock.app.testutil.Datos
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/**
 * Prueba la sincronización de ofertas entre el microservicio (Retrofit) y el caché local (Room).
 * Se mockean los DAO de Room y el servicio Retrofit: no se usa base de datos ni red real.
 */
class ProductoRepositoryTest {

    private val productoDao = mockk<ProductoDao>(relaxed = true)
    private val preguntaDao = mockk<PreguntaDao>(relaxed = true)
    private val usuarioDao = mockk<UsuarioDao>(relaxed = true)
    private val api = mockk<OfertasApiService>()
    private lateinit var repo: ProductoRepository

    private fun error(codigo: Int, mensaje: String) = HttpException(
        Response.error<OfertaDto>(codigo, """{"error":"$mensaje"}""".toResponseBody("application/json".toMediaType()))
    )

    @Before
    fun preparar() {
        every { productoDao.observarAprobados() } returns flowOf(listOf(Datos.productoEntity()))
        every { productoDao.observarPendientes() } returns flowOf(listOf(Datos.productoEntity(id = 9, estado = "PENDIENTE")))
        every { usuarioDao.observarProveedoresPendientes() } returns flowOf(listOf(Datos.usuarioEntity(15, Rol.PROVEEDOR)))
        every { preguntaDao.observarPendientes() } returns flowOf(emptyList())
        repo = ProductoRepository(productoDao, preguntaDao, usuarioDao, api)
    }

    @Test
    fun sincronizar_guarda_en_room_las_ofertas_del_servidor() = runTest {
        coEvery { api.listar() } returns listOf(Datos.ofertaDto(1), Datos.ofertaDto(2))

        val resultado = repo.sincronizar()

        assertEquals(2, resultado.getOrNull())
        coVerify { productoDao.upsertTodos(match { it.size == 2 && it[1].id == 2L }) }
        coVerify { productoDao.eliminarExcepto(listOf(1L, 2L)) }
    }

    @Test
    fun sincronizar_sin_conexion_mantiene_los_datos_locales() = runTest {
        coEvery { api.listar() } throws IOException("sin red")

        val resultado = repo.sincronizar()

        assertTrue(resultado.isFailure)
        assertTrue(resultado.exceptionOrNull()!!.message!!.contains("No hay conexión"))
        coVerify(exactly = 0) { productoDao.upsertTodos(any()) }
        coVerify(exactly = 0) { productoDao.eliminarExcepto(any()) }
    }

    @Test
    fun publicar_envia_post_y_guarda_la_oferta_creada() = runTest {
        val enviado = slot<OfertaRequestDto>()
        coEvery { api.crear(capture(enviado)) } returns Datos.ofertaDto(id = 22)
        val datos = NuevaPublicacion(
            "Pan de molde", "Pan de molde que vence mañana", "Alimentos", 2790, 990, 30, 24,
            "Av. Libertad 1150", "Viña del Mar", -33.01, -71.55, "categoria:Alimentos"
        )

        val resultado = repo.publicar(Datos.proveedor(), datos)

        assertEquals(22L, resultado.getOrNull())
        assertEquals("Almacén Central", enviado.captured.nombreProveedor)
        assertEquals(2.5, enviado.captured.co2PorUnidadKg, 0.001)        // factor de la categoría Alimentos
        assertEquals("APROBADA", enviado.captured.estado)
        assertTrue(enviado.captured.vigenciaHasta > System.currentTimeMillis() + 23 * Datos.HORA)
        coVerify { productoDao.upsert(match { it.id == 22L }) }
    }

    @Test
    fun publicar_muestra_el_mensaje_de_error_del_microservicio() = runTest {
        coEvery { api.crear(any()) } throws error(409, "El precio de oferta debe ser menor al precio original")

        val resultado = repo.publicar(Datos.proveedor(), NuevaPublicacion(
            "Pan", "Descripción larga", "Alimentos", 100, 200, 1, 1, "Calle 1", "Viña del Mar", -33.0, -71.5, "x"
        ))

        assertEquals("El precio de oferta debe ser menor al precio original", resultado.exceptionOrNull()?.message)
        coVerify(exactly = 0) { productoDao.upsert(any()) }
    }

    @Test
    fun editar_envia_put_con_los_cambios() = runTest {
        val enviado = slot<OfertaRequestDto>()
        coEvery { api.actualizar(1, capture(enviado)) } returns Datos.ofertaDto(stock = 5)

        val resultado = repo.editar(Datos.producto(), EdicionOferta(" Nueva descripción ", 890, 5))

        assertTrue(resultado.isSuccess)
        assertEquals("Nueva descripción", enviado.captured.descripcion)
        assertEquals(890, enviado.captured.precioOferta)
        assertEquals(5, enviado.captured.stock)
        coVerify { productoDao.upsert(match { it.stock == 5 }) }
    }

    @Test
    fun eliminar_borra_en_el_servidor_y_luego_en_room() = runTest {
        coEvery { api.eliminar(1) } returns Response.success(Unit)

        assertTrue(repo.eliminar(1).isSuccess)
        coVerify { productoDao.eliminar(1) }
    }

    @Test
    fun eliminar_no_borra_localmente_si_el_servidor_responde_error() = runTest {
        coEvery { api.eliminar(1) } returns Response.error(404, """{"error":"No existe la oferta 1"}""".toResponseBody())

        val resultado = repo.eliminar(1)

        assertEquals("No existe la oferta 1", resultado.exceptionOrNull()?.message)
        coVerify(exactly = 0) { productoDao.eliminar(any()) }
    }

    @Test
    fun cambiar_estado_envia_patch_y_guarda_la_respuesta() = runTest {
        coEvery { api.cambiarEstado(9, CambioEstadoOfertaDto("APROBADA")) } returns Datos.ofertaDto(id = 9)

        assertTrue(repo.cambiarEstado(9, EstadoPublicacion.APROBADA).isSuccess)
        coVerify { productoDao.upsert(match { it.id == 9L && it.estado == "APROBADA" }) }
    }

    @Test
    fun los_flujos_convierten_entidades_de_room_a_modelos() = runTest {
        assertEquals("Pan de molde integral", repo.aprobados.first().single().nombre)
        assertEquals(EstadoPublicacion.PENDIENTE, repo.pendientes.first().single().estado)
        assertEquals(Rol.PROVEEDOR, repo.proveedoresPendientes.first().single().rol)
    }

    @Test
    fun una_pregunta_nueva_queda_pendiente_de_moderacion() = runTest {
        val guardada = slot<PreguntaEntity>()
        coEvery { preguntaDao.insertar(capture(guardada)) } returns 1

        repo.preguntar(1, Datos.comprador(), "  ¿Tiene azúcar?  ")

        assertEquals("PENDIENTE", guardada.captured.estado)
        assertEquals("Camila", guardada.captured.nombreUsuario) // solo el primer nombre
        assertEquals("¿Tiene azúcar?", guardada.captured.texto)
    }

    @Test
    fun moderacion_y_respuestas_llaman_al_dao() = runTest {
        coEvery { preguntaDao.contarDeUsuario(1, 1) } returns 2

        repo.aprobarPregunta(5)
        repo.rechazarPregunta(6)
        repo.responder(5, " Sí ")
        repo.aprobarProveedor(15)
        repo.rechazarProveedor(16)

        assertEquals(2, repo.preguntasDeUsuario(1, 1))
        coVerify { preguntaDao.actualizarEstado(5, "APROBADA") }
        coVerify { preguntaDao.actualizarEstado(6, "RECHAZADA") }
        coVerify { preguntaDao.responder(5, "Sí") }
        coVerify { usuarioDao.actualizarAprobacion(15, true) }
        coVerify { usuarioDao.eliminar(16) }
    }
}
