package cl.costostock.app.data.repository

import cl.costostock.app.data.local.dao.PreguntaDao
import cl.costostock.app.data.local.dao.ProductoDao
import cl.costostock.app.data.remote.api.OfertasApiService
import cl.costostock.app.data.remote.api.UsuariosApiService
import cl.costostock.app.data.remote.dto.CambioEstadoOfertaDto
import cl.costostock.app.data.remote.dto.CambioEstadoPreguntaDto
import cl.costostock.app.data.remote.dto.OfertaDto
import cl.costostock.app.data.remote.dto.OfertaRequestDto
import cl.costostock.app.data.remote.dto.PreguntarDto
import cl.costostock.app.data.remote.dto.ResponderDto
import cl.costostock.app.model.EstadoPublicacion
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
    private val api = mockk<OfertasApiService>()
    private val usuariosApi = mockk<UsuariosApiService>()
    private lateinit var repo: ProductoRepository

    private fun error(codigo: Int, mensaje: String) = HttpException(
        Response.error<OfertaDto>(codigo, """{"error":"$mensaje"}""".toResponseBody("application/json".toMediaType()))
    )

    @Before
    fun preparar() {
        every { productoDao.observarAprobados() } returns flowOf(listOf(Datos.productoEntity()))
        every { productoDao.observarPendientes() } returns flowOf(listOf(Datos.productoEntity(id = 9, estado = "PENDIENTE")))
        every { preguntaDao.observarPendientes() } returns flowOf(emptyList())
        repo = ProductoRepository(productoDao, preguntaDao, api, usuariosApi)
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

        val resultado = repo.publicar(datos)

        assertEquals(22L, resultado.getOrNull())
        assertEquals("Pan de molde", enviado.captured.nombre)
        assertEquals(2.5, enviado.captured.co2PorUnidadKg, 0.001)        // factor de la categoría Alimentos
        assertTrue(enviado.captured.vigenciaHasta > System.currentTimeMillis() + 23 * Datos.HORA)
        coVerify { productoDao.upsert(match { it.id == 22L }) }
    }

    @Test
    fun publicar_muestra_el_mensaje_de_error_del_microservicio() = runTest {
        coEvery { api.crear(any()) } throws error(409, "El precio de oferta debe ser menor al precio original")

        val resultado = repo.publicar(NuevaPublicacion(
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
    }

    // ---------- Preguntas (ms-usuarios) ----------

    @Test
    fun sincronizar_preguntas_reemplaza_la_copia_local() = runTest {
        coEvery { usuariosApi.preguntas() } returns listOf(Datos.preguntaDto(5), Datos.preguntaDto(6, "APROBADA"))

        assertTrue(repo.sincronizarPreguntas().isSuccess)
        coVerify { preguntaDao.reemplazarTodas(match { it.size == 2 && it[0].productoId == 1L }) }
    }

    @Test
    fun preguntar_envia_el_texto_y_guarda_la_pregunta_pendiente() = runTest {
        coEvery { usuariosApi.preguntar(PreguntarDto(1, "¿Tiene azúcar?")) } returns Datos.preguntaDto()
        coEvery { preguntaDao.contarDeUsuario(1, 1) } returns 1

        assertTrue(repo.preguntar(1, "  ¿Tiene azúcar?  ").isSuccess)

        coVerify { preguntaDao.upsert(match { it.id == 5L && it.estado == "PENDIENTE" }) }
        assertEquals(1, repo.preguntasDeUsuario(1, 1))
    }

    @Test
    fun si_el_servidor_rechaza_la_pregunta_no_se_guarda() = runTest {
        coEvery { usuariosApi.preguntar(any()) } throws error(409, "Ya hiciste las 2 preguntas permitidas")

        assertEquals("Ya hiciste las 2 preguntas permitidas", repo.preguntar(1, "¿Otra?").exceptionOrNull()?.message)
        coVerify(exactly = 0) { preguntaDao.upsert(any()) }
    }

    @Test
    fun moderar_y_responder_guardan_lo_que_responde_el_servidor() = runTest {
        coEvery { usuariosApi.moderarPregunta(5, CambioEstadoPreguntaDto("APROBADA")) } returns
            Datos.preguntaDto(estado = "APROBADA")
        coEvery { usuariosApi.responder(5, ResponderDto("Sí")) } returns
            Datos.preguntaDto(estado = "APROBADA", respuesta = "Sí")

        assertTrue(repo.moderarPregunta(5, EstadoPublicacion.APROBADA).isSuccess)
        coVerify { preguntaDao.upsert(match { it.estado == "APROBADA" && it.respuesta == null }) }

        assertTrue(repo.responder(5, " Sí ").isSuccess)
        coVerify { preguntaDao.upsert(match { it.respuesta == "Sí" }) }
    }

    @Test
    fun sincronizar_lista_vacia_borra_todos_los_productos_locales() = runTest {
        coEvery { api.listar() } returns emptyList()

        val resultado = repo.sincronizar()

        assertEquals(0, resultado.getOrNull())
        coVerify { productoDao.borrarTodos() }
        coVerify(exactly = 0) { productoDao.eliminarExcepto(any()) }
    }

    @Test
    fun editar_incluye_version_remota_para_bloqueo_optimista() = runTest {
        val enviado = slot<OfertaRequestDto>()
        coEvery { api.obtener(1) } returns Datos.ofertaDto().copy(version = 4L)
        coEvery { api.actualizar(1, capture(enviado)) } returns Datos.ofertaDto(stock = 5).copy(version = 5L)

        val resultado = repo.editar(Datos.producto(), EdicionOferta("Nueva descripción", 890, 5))

        assertTrue(resultado.isSuccess)
        assertEquals(4L, enviado.captured.version)
    }
}
