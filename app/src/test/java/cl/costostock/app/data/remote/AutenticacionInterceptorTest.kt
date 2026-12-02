package cl.costostock.app.data.remote

import cl.costostock.app.data.session.SessionManager
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** El token se agrega a cada petición y un 401 cierra la sesión. */
class AutenticacionInterceptorTest {

    private val session = mockk<SessionManager>(relaxed = true)
    private val chain = mockk<Interceptor.Chain>()
    private val enviada = slot<Request>()

    private fun ejecutar(token: String?, codigo: Int) {
        every { session.token } returns token
        every { chain.request() } returns Request.Builder().url("http://10.0.2.2:8081/api/ofertas").build()
        every { chain.proceed(capture(enviada)) } answers {
            Response.Builder().request(enviada.captured).protocol(Protocol.HTTP_1_1)
                .code(codigo).message("").build()
        }
        AutenticacionInterceptor(session).intercept(chain)
    }

    @Test
    fun agrega_el_token_a_la_peticion() {
        ejecutar(token = "abc", codigo = 200)

        assertEquals("Bearer abc", enviada.captured.header("Authorization"))
        verify(exactly = 0) { session.cerrarSiEs(any()) }
    }

    @Test
    fun sin_sesion_no_agrega_nada_ni_cierra_la_sesion_aunque_responda_401() {
        ejecutar(token = null, codigo = 401) // por ejemplo, un login con la contraseña incorrecta

        assertNull(enviada.captured.header("Authorization"))
        verify(exactly = 0) { session.cerrarSiEs(any()) }
    }

    @Test
    fun si_el_token_vencio_se_cierra_esa_sesion() {
        ejecutar(token = "vencido", codigo = 401)

        verify { session.cerrarSiEs("vencido") }
    }

    @Test
    fun un_403_no_cierra_la_sesion() {
        ejecutar(token = "abc", codigo = 403)

        verify(exactly = 0) { session.cerrarSiEs(any()) }
    }

    @Test
    fun rutas_publicas_no_envian_token_ni_cierran_sesion_en_401() {
        every { session.token } returns "jwt-vigente"
        listOf(
            "http://10.0.2.2:8083/api/auth/login",
            "http://10.0.2.2:8083/api/auth/registro",
            "http://10.0.2.2:8083/api/tiendas"
        ).forEach { url ->
            val peticion = slot<Request>()
            every { chain.request() } returns Request.Builder().url(url).build()
            every { chain.proceed(capture(peticion)) } answers {
                Response.Builder()
                    .request(peticion.captured)
                    .protocol(Protocol.HTTP_1_1)
                    .code(401)
                    .message("Unauthorized")
                    .build()
            }

            AutenticacionInterceptor(session).intercept(chain)

            assertNull(peticion.captured.header("Authorization"))
        }

        verify(exactly = 0) { session.cerrarSiEs(any()) }
    }
}
