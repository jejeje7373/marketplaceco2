package cl.costostock.app.data.remote

import cl.costostock.app.data.remote.dto.OfertaDto
import cl.costostock.app.testutil.Datos
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/** Traducción de errores de red a mensajes para el usuario y conversión de DTOs. */
class ErroresRemotosTest {

    @Test
    fun llamar_api_envuelve_el_exito() = runTest {
        assertEquals(5, llamarApi { 5 }.getOrNull())
    }

    @Test
    fun error_http_usa_el_mensaje_json_del_microservicio() {
        val e = HttpException(Response.error<OfertaDto>(409, """{"error":"Solo quedan 2 unidades"}""".toResponseBody()))
        assertEquals("Solo quedan 2 unidades", e.mensajeAmigable())
    }

    @Test
    fun error_http_sin_json_muestra_el_codigo() {
        val e = HttpException(Response.error<OfertaDto>(500, "falla".toResponseBody()))
        assertEquals("El servidor respondió con un error (500)", e.mensajeAmigable())
    }

    @Test
    fun otros_errores() {
        assertTrue(IOException().mensajeAmigable().startsWith("No hay conexión"))
        assertEquals("propio", ErrorRemoto("propio").mensajeAmigable())
        assertEquals("raro", IllegalStateException("raro").mensajeAmigable())
        assertEquals("Ocurrió un error inesperado", IllegalStateException().mensajeAmigable())
    }

    @Test(expected = HttpException::class)
    fun exigir_exito_lanza_error_si_el_codigo_no_es_2xx() {
        Response.error<Unit>(404, "".toResponseBody()).exigirExito()
    }

    @Test
    fun conversion_de_dtos_a_entidades() {
        val entidad = Datos.ofertaDto().aEntidad()
        assertEquals("categoria:Alimentos", entidad.imagen) // sin imagen usa la ilustración de la categoría

        val request = Datos.producto().aRequest()
        assertEquals("Pan de molde integral", request.nombre)
        assertEquals(2.5, request.co2PorUnidadKg, 0.0)

        val compra = Datos.voucherDto().aEntidad("4242")
        assertEquals("CS-ABCD-0001", compra.codigoVoucher)
        assertEquals(7L, Datos.voucherDto().items.single().aEntidad(7).compraId)
    }
}
