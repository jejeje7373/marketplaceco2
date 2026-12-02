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
        val request = chain.request()
        val path = request.url.encodedPath
        val esRutaPublica = path.endsWith("/api/auth/login") ||
            path.endsWith("/api/auth/registro") ||
            path == "/api/tiendas"
        val token = if (esRutaPublica) null else session.token
        val peticion = if (token != null) {
            request.newBuilder().header("Authorization", "Bearer $token").build()
        } else {
            request
        }
        val respuesta = chain.proceed(peticion)
        if (respuesta.code == 401 && token != null) session.cerrarSiEs(token)
        return respuesta
    }
}
