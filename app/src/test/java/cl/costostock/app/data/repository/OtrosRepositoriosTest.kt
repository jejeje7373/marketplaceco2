package cl.costostock.app.data.repository

import android.database.sqlite.SQLiteConstraintException
import cl.costostock.app.data.local.dao.TiendaDao
import cl.costostock.app.data.local.dao.UsuarioDao
import cl.costostock.app.data.local.entity.ConteoEstrellas
import cl.costostock.app.data.local.entity.ResenaEntity
import cl.costostock.app.data.local.entity.TiendaResumen
import cl.costostock.app.data.local.entity.UsuarioEntity
import cl.costostock.app.data.remote.api.ClimaApiService
import cl.costostock.app.data.remote.dto.ClimaActualDto
import cl.costostock.app.data.remote.dto.ClimaResponseDto
import cl.costostock.app.data.session.PasswordHasher
import cl.costostock.app.data.session.SessionManager
import cl.costostock.app.model.Rol
import cl.costostock.app.testutil.Datos
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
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

/** Login y registro con Room (UsuarioDao) y la sesión guardada en SharedPreferences (SessionManager). */
class AuthRepositoryTest {

    private val usuarioDao = mockk<UsuarioDao>(relaxed = true)
    private val session = mockk<SessionManager>(relaxed = true)

    private fun repo(): AuthRepository {
        every { session.usuarioId } returns MutableStateFlow(1L)
        every { usuarioDao.observarPorId(1) } returns flowOf(Datos.usuarioEntity())
        return AuthRepository(usuarioDao, session)
    }

    private fun conClave(clave: String): UsuarioEntity {
        val salt = PasswordHasher.nuevoSalt()
        return Datos.usuarioEntity(hash = PasswordHasher.hash(clave, salt), salt = salt)
    }

    private val datos = DatosRegistro(
        "Pedro Soto", " Nuevo@Correo.cl ", "+56 9 1234 5678", "Clave1234", Rol.PROVEEDOR,
        "Almacén Central", "76.123.456-0", "Av. Libertad 1150", "Viña del Mar"
    )

    @Test
    fun login_con_correo_inexistente_falla() = runTest {
        coEvery { usuarioDao.buscarPorEmail("x@correo.cl") } returns null

        assertEquals("No existe una cuenta con ese correo", repo().login("x@correo.cl", "a").exceptionOrNull()?.message)
    }

    @Test
    fun login_con_clave_incorrecta_falla() = runTest {
        coEvery { usuarioDao.buscarPorEmail(any()) } returns conClave("Comprador123")

        assertEquals("Contraseña incorrecta", repo().login("comprador@costostock.cl", "otra").exceptionOrNull()?.message)
    }

    @Test
    fun login_correcto_inicia_la_sesion() = runTest {
        coEvery { usuarioDao.buscarPorEmail("comprador@costostock.cl") } returns conClave("Comprador123")

        val resultado = repo().login(" COMPRADOR@costostock.cl ", "Comprador123")

        assertEquals(Rol.COMPRADOR, resultado.getOrNull()?.rol)
        verify { session.iniciar(1) }
    }

    @Test
    fun registrar_proveedor_queda_pendiente_y_ubicado_en_su_comuna() = runTest {
        val guardado = slot<UsuarioEntity>()
        coEvery { usuarioDao.buscarPorEmail("nuevo@correo.cl") } returns null
        coEvery { usuarioDao.insertar(capture(guardado)) } returns 20

        val usuario = repo().registrar(datos).getOrThrow()

        assertEquals(20L, usuario.id)
        assertFalse(guardado.captured.aprobado)                 // espera validación del admin
        assertEquals("+56912345678", guardado.captured.telefono)
        assertTrue(guardado.captured.latitud != null)          // centro de Viña del Mar
        assertFalse(guardado.captured.passwordHash == "Clave1234") // nunca en texto plano
        verify { session.iniciar(20) }
    }

    @Test
    fun registrar_correo_repetido_falla() = runTest {
        coEvery { usuarioDao.buscarPorEmail("nuevo@correo.cl") } returns Datos.usuarioEntity()

        assertEquals("Ese correo ya está registrado", repo().registrar(datos).exceptionOrNull()?.message)
    }

    @Test
    fun registrar_choque_en_la_base_de_datos_se_informa() = runTest {
        coEvery { usuarioDao.buscarPorEmail(any()) } returns null
        coEvery { usuarioDao.insertar(any()) } throws SQLiteConstraintException()

        assertTrue(repo().registrar(datos).isFailure)
    }

    @Test
    fun usuario_actual_y_cerrar_sesion() = runTest {
        val r = repo()

        assertEquals("Camila Rojas", r.usuarioActual.first()?.nombre)
        r.cerrarSesion()
        verify { session.cerrar() }
    }
}

/** Perfil público de tiendas y calificaciones (Room). */
class TiendaRepositoryTest {

    private val dao = mockk<TiendaDao>(relaxed = true)

    @Test
    fun convierte_tiendas_y_completa_la_distribucion_de_estrellas() = runTest {
        every { dao.observarTiendas() } returns flowOf(
            listOf(TiendaResumen(8, "Almacén Central", "Av. Libertad 1150", "Viña del Mar", -33.0, -71.5, 4.5, 2, 3, 10.0))
        )
        every { dao.observarTienda(8) } returns flowOf(null)
        every { dao.observarDistribucion(8) } returns flowOf(listOf(ConteoEstrellas(5, 2)))
        every { dao.observarResenasDeCompra(3) } returns flowOf(listOf(ResenaEntity(1, 8, 1, 3, 4, 0)))
        val repo = TiendaRepository(dao)

        assertEquals("Almacén Central", repo.tiendas.first().single().nombre)
        assertNull(repo.tienda(8).first())
        assertEquals(mapOf(1 to 0, 2 to 0, 3 to 0, 4 to 0, 5 to 2), repo.distribucionEstrellas(8).first())
        assertEquals(mapOf(8L to 4), repo.calificacionesDeCompra(3).first())
    }

    @Test
    fun calificar_guarda_la_resena() = runTest {
        TiendaRepository(dao).calificar(3, 8, 1, 5)

        coVerify { dao.guardarResena(match { it.compraId == 3L && it.estrellas == 5 }) }
    }
}
