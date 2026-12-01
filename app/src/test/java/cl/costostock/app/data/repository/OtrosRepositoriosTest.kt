package cl.costostock.app.data.repository

import cl.costostock.app.data.local.dao.TiendaDao
import cl.costostock.app.data.local.dao.UsuarioDao
import cl.costostock.app.data.local.entity.ConteoEstrellas
import cl.costostock.app.data.local.entity.ResenaEntity
import cl.costostock.app.data.local.entity.TiendaEntity
import cl.costostock.app.data.local.entity.TiendaResumen
import cl.costostock.app.data.remote.api.ClimaApiService
import cl.costostock.app.data.remote.api.UsuariosApiService
import cl.costostock.app.data.remote.dto.CalificarDto
import cl.costostock.app.data.remote.dto.ClimaActualDto
import cl.costostock.app.data.remote.dto.ClimaResponseDto
import cl.costostock.app.data.remote.dto.LoginDto
import cl.costostock.app.data.remote.dto.RegistroDto
import cl.costostock.app.data.remote.dto.ResenaDto
import cl.costostock.app.data.remote.dto.SesionDto
import cl.costostock.app.data.remote.dto.TiendaDto
import cl.costostock.app.data.session.SessionManager
import cl.costostock.app.model.Catalogos
import cl.costostock.app.model.Coordenada
import cl.costostock.app.model.Rol
import cl.costostock.app.testutil.Datos
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/** API externa de clima: se mockea el servicio Retrofit de Open-Meteo. */
class ClimaRepositoryTest {

    private val api = mockk<ClimaApiService>()
    private val repo = ClimaRepository(api)

    @Test
    fun convierte_la_respuesta_de_open_meteo() = runTest {
        coEvery { api.climaActual(-33.0, -71.5, any(), any()) } returns
            ClimaResponseDto(ClimaActualDto(18.4, 70, 0.0, 3, 12.0))

        val clima = repo.climaActual(-33.0, -71.5).getOrThrow()

        assertEquals(18.4, clima.temperatura, 0.01)
        assertEquals("Nublado", clima.descripcion)
    }

    @Test
    fun falla_si_la_api_no_envia_datos() = runTest {
        coEvery { api.climaActual(any(), any(), any(), any()) } returns ClimaResponseDto(null)

        assertEquals("El servicio de clima no envió datos", repo.climaActual(0.0, 0.0).exceptionOrNull()?.message)
    }

    @Test
    fun sin_internet_devuelve_error_en_vez_de_caerse() = runTest {
        coEvery { api.climaActual(any(), any(), any(), any()) } throws IOException()

        assertTrue(repo.climaActual(0.0, 0.0).isFailure)
    }
}

/** Login y registro en ms-usuarios (Retrofit mockeado), con el token en SessionManager y la cuenta en Room. */
class AuthRepositoryTest {

    private val usuarioDao = mockk<UsuarioDao>(relaxed = true)
    private val session = mockk<SessionManager>(relaxed = true)
    private val api = mockk<UsuariosApiService>()

    private fun repo(): AuthRepository {
        every { session.usuarioId } returns MutableStateFlow(1L)
        every { usuarioDao.observarPorId(1) } returns flowOf(Datos.usuarioEntity())
        return AuthRepository(usuarioDao, session, api)
    }

    private val datos = DatosRegistro(
        " Pedro Soto ", " Nuevo@Correo.cl ", "+56 9 1234-5678", "Clave1234", Rol.PROVEEDOR,
        "Almacén Central", "76.123.456-0", "Av. Libertad 1150", "Viña del Mar"
    )

    private suspend fun registroEnviado(registro: DatosRegistro): RegistroDto {
        val enviado = slot<RegistroDto>()
        coEvery { api.registrar(capture(enviado)) } returns SesionDto("token", Datos.proveedorDto(aprobado = false))
        assertTrue(repo().registrar(registro).isSuccess)
        return enviado.captured
    }

    @Test
    fun login_correcto_guarda_la_cuenta_antes_de_abrir_la_sesion() = runTest {
        coEvery { api.login(LoginDto("comprador@costostock.cl", "Comprador123")) } returns
            SesionDto("token-nuevo", Datos.usuarioDto())

        val usuario = repo().login(" comprador@costostock.cl ", "Comprador123").getOrThrow()

        assertEquals(Rol.COMPRADOR, usuario.rol)
        coVerifyOrder {
            usuarioDao.reemplazarPor(match { it.id == 1L }) // borra los datos de la cuenta anterior
            session.iniciar(1, "token-nuevo")
        }
    }

    @Test
    fun login_incorrecto_muestra_el_mensaje_del_servidor_y_no_abre_sesion() = runTest {
        coEvery { api.login(any()) } throws HttpException(
            Response.error<SesionDto>(
                401, """{"error":"Correo o contraseña incorrectos"}""".toResponseBody("application/json".toMediaType())
            )
        )

        val error = repo().login("x@correo.cl", "mala").exceptionOrNull()

        assertEquals("Correo o contraseña incorrectos", error?.message)
        verify(exactly = 0) { session.iniciar(any(), any()) }
    }

    @Test
    fun login_sin_conexion_devuelve_un_error_claro() = runTest {
        coEvery { api.login(any()) } throws IOException()

        assertTrue(repo().login("x@correo.cl", "Clave1234").exceptionOrNull()!!.message!!.contains("No hay conexión"))
    }

    @Test
    fun registrar_una_tienda_envia_el_punto_exacto_elegido_en_el_mapa() = runTest {
        val enviado = registroEnviado(datos.copy(ubicacion = Coordenada(-33.0301, -71.5402)))

        assertEquals(-33.0301, enviado.latitud!!, 0.0)
        assertEquals(-71.5402, enviado.longitud!!, 0.0)
        assertEquals("+56912345678", enviado.telefono)
        assertEquals("Pedro Soto", enviado.nombre)
        verify { session.iniciar(15, "token") }
    }

    @Test
    fun sin_punto_en_el_mapa_se_usa_el_centro_de_la_comuna() = runTest {
        val enviado = registroEnviado(datos)

        assertEquals(Catalogos.comunas.getValue("Viña del Mar").latitud, enviado.latitud!!, 0.0)
    }

    @Test
    fun un_comprador_no_envia_ubicacion() = runTest {
        assertNull(registroEnviado(DatosRegistro("Ana", "ana@correo.cl", "912345678", "Clave1234", Rol.COMPRADOR)).latitud)
    }

    @Test
    fun renovar_cambia_el_token_y_actualiza_la_cuenta() = runTest {
        every { session.token } returns "viejo"
        every { session.renovar("viejo", "nuevo") } returns true
        coEvery { api.sesion() } returns SesionDto("nuevo", Datos.proveedorDto())

        repo().renovarSesion()

        coVerify { usuarioDao.upsert(match { it.id == 15L && it.aprobado }) }
    }

    @Test
    fun si_se_cierra_la_sesion_mientras_se_renueva_no_se_guarda_nada() = runTest {
        every { session.token } returns "viejo"
        every { session.renovar("viejo", "nuevo") } returns false // ya se cerró
        coEvery { api.sesion() } returns SesionDto("nuevo", Datos.usuarioDto())

        repo().renovarSesion()

        coVerify(exactly = 0) { usuarioDao.upsert(any()) }
    }

    @Test
    fun renovar_sin_sesion_o_sin_conexion_no_hace_nada() = runTest {
        every { session.token } returns null
        repo().renovarSesion()
        coVerify(exactly = 0) { api.sesion() }

        every { session.token } returns "viejo"
        coEvery { api.sesion() } throws IOException()
        repo().renovarSesion()
        coVerify(exactly = 0) { usuarioDao.upsert(any()) }
    }

    @Test
    fun usuario_actual_y_cerrar_sesion_borra_los_datos_de_la_cuenta() = runTest {
        val r = repo()

        assertEquals("Camila Rojas", r.usuarioActual.first()?.nombre)
        r.cerrarSesion()
        coVerifyOrder {
            session.cerrar()
            usuarioDao.borrarTodos()
        }
    }
}

/** Tiendas, calificaciones y validación de proveedores: ms-usuarios (Retrofit) y su copia en Room. */
class TiendaRepositoryTest {

    private val dao = mockk<TiendaDao>(relaxed = true)
    private val usuarioDao = mockk<UsuarioDao>(relaxed = true)
    private val api = mockk<UsuariosApiService>()

    private fun repo() = TiendaRepository(dao, usuarioDao, api)

    @Test
    fun convierte_tiendas_y_completa_la_distribucion_de_estrellas() = runTest {
        every { dao.observarTiendas() } returns flowOf(
            listOf(TiendaResumen(8, "Almacén Central", "Av. Libertad 1150", "Viña del Mar", -33.0, -71.5, 4.5, 2, 3, 10.0))
        )
        every { dao.observarTienda(8) } returns flowOf(null)
        every { dao.observarDistribucion(8) } returns flowOf(listOf(ConteoEstrellas(5, 2)))
        every { dao.observarResenasDeCompra(3) } returns flowOf(listOf(ResenaEntity(1, 8, 4, 0, "CS-ABCD-0001")))
        every { usuarioDao.observarProveedoresPendientes() } returns
            flowOf(listOf(Datos.usuarioEntity(15, Rol.PROVEEDOR)))
        val repo = repo()

        assertEquals("Almacén Central", repo.tiendas.first().single().nombre)
        assertNull(repo.tienda(8).first())
        assertEquals(mapOf(1 to 0, 2 to 0, 3 to 0, 4 to 0, 5 to 2), repo.distribucionEstrellas(8).first())
        assertEquals(mapOf(8L to 4), repo.calificacionesDeCompra(3).first())
        assertEquals(15L, repo.proveedoresPendientes.first().single().id)
    }

    @Test
    fun sincronizar_reemplaza_las_tiendas_y_calificaciones_guardadas() = runTest {
        coEvery { api.tiendas() } returns
            listOf(TiendaDto(16, "Panadería Rosa", "Av. Libertad 500", "Viña del Mar", -33.015, -71.551))
        coEvery { api.resenas() } returns listOf(ResenaDto(1, 16, 5, 0, null))

        assertTrue(repo().sincronizar().isSuccess)
        coVerify { dao.reemplazarTodo(match { it.single().id == 16L }, match { it.single().codigoVoucher == null }) }
    }

    @Test
    fun si_falla_una_de_las_dos_descargas_no_se_borra_nada() = runTest {
        coEvery { api.tiendas() } returns emptyList()
        coEvery { api.resenas() } throws IOException()

        assertTrue(repo().sincronizar().isFailure)
        coVerify(exactly = 0) { dao.reemplazarTodo(any(), any()) }
    }

    @Test
    fun calificar_envia_el_voucher_y_guarda_la_respuesta() = runTest {
        coEvery { api.calificar(CalificarDto("CS-ABCD-0001", 8, 5)) } returns ResenaDto(70, 8, 5, 0, "CS-ABCD-0001")

        assertTrue(repo().calificar("CS-ABCD-0001", 8, 5).isSuccess)
        coVerify { dao.upsertResena(ResenaEntity(70, 8, 5, 0, "CS-ABCD-0001")) }
    }

    @Test
    fun al_aprobar_una_tienda_deja_de_estar_pendiente_y_aparece_en_el_mapa() = runTest {
        coEvery { api.proveedoresPendientes() } returns listOf(Datos.proveedorDto(aprobado = false))
        coEvery { api.aprobarProveedor(15) } returns Datos.proveedorDto()

        assertTrue(repo().sincronizarPendientes().isSuccess)
        assertTrue(repo().aprobarProveedor(15).isSuccess)

        coVerify { usuarioDao.reemplazarPendientes(match { it.single().id == 15L }) }
        coVerify { usuarioDao.eliminar(15) }
        coVerify { dao.upsert(TiendaEntity(15, "PetWorld", "Av. Urmeneta 400", "Limache", -32.985, -71.275)) }
    }

    @Test
    fun rechazar_solo_borra_la_copia_local_si_el_servidor_acepta() = runTest {
        coEvery { api.rechazarProveedor(15) } returns Response.success(Unit)
        coEvery { api.rechazarProveedor(8) } returns
            Response.error(409, """{"error":"Esa cuenta no está esperando aprobación"}""".toResponseBody())

        assertTrue(repo().rechazarProveedor(15).isSuccess)
        assertEquals("Esa cuenta no está esperando aprobación", repo().rechazarProveedor(8).exceptionOrNull()?.message)
        coVerify(exactly = 1) { usuarioDao.eliminar(15) }
        coVerify(exactly = 0) { usuarioDao.eliminar(8) }
    }
}
