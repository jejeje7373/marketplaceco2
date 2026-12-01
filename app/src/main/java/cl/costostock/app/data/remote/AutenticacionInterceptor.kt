package cl.costostock.app.data.remote

import cl.costostock.app.data.session.SessionManager
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Agrega el token JWT a cada petición a los microservicios propios.
 * Si responden 401 (el token venció o no es válido), cierra la sesión y la app vuelve al login.
 */
class AutenticacionInterceptor(private val session: SessionManager) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val token = session.token ?: return chain.proceed(chain.request())
        val peticion = chain.request().newBuilder()
            .header("Authorization", "Bearer $token")
            .build()
        val respuesta = chain.proceed(peticion)
        if (respuesta.code == 401) session.cerrarSiEs(token)
        return respuesta
    }
}
