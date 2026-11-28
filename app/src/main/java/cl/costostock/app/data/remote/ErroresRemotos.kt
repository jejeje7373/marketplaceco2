package cl.costostock.app.data.remote

import com.google.gson.JsonParser
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/**
 * Ejecuta una llamada de red y la envuelve en Result: así la app nunca se cae por un error de red,
 * y el ViewModel decide qué mensaje mostrar.
 */
suspend fun <T> llamarApi(bloque: suspend () -> T): Result<T> =
    try {
        Result.success(bloque())
    } catch (e: CancellationException) {
        throw e // se respeta la cancelación de corrutinas (por ejemplo al salir de la pantalla)
    } catch (e: Exception) {
        Result.failure(ErrorRemoto(e.mensajeAmigable(), e))
    }

/** Error de red ya traducido a un mensaje para el usuario. */
class ErrorRemoto(mensaje: String, causa: Throwable? = null) : Exception(mensaje, causa)

/** Para endpoints que responden 204 sin cuerpo: lanza HttpException si el código no es 2xx. */
fun Response<Unit>.exigirExito() {
    if (!isSuccessful) throw HttpException(this)
}

/** Traduce la excepción a un texto entendible. Los microservicios envían {"error": "..."}. */
fun Throwable.mensajeAmigable(): String = when (this) {
    is ErrorRemoto -> message.orEmpty()
    is HttpException -> mensajeDelServidor(this) ?: "El servidor respondió con un error (${code()})"
    is IOException -> "No hay conexión con el servidor de CostoStock. Revisa que los microservicios estén encendidos."
    else -> message ?: "Ocurrió un error inesperado"
}

private fun mensajeDelServidor(e: HttpException): String? = runCatching {
    val cuerpo = e.response()?.errorBody()?.string() ?: return null
    JsonParser.parseString(cuerpo).asJsonObject.get("error")?.asString
}.getOrNull()
