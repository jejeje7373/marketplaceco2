package cl.costostock.app.data.session

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Guarda en el teléfono quién inició sesión: su id y el token JWT que entregó ms-usuarios.
 * Nunca guarda la contraseña. El id se expone como StateFlow para que la UI reaccione al login/logout.
 * Los métodos que cambian la sesión usan @Synchronized porque también los llama el hilo de red.
 */
class SessionManager(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    @Volatile
    var token: String? = prefs.getString(KEY_TOKEN, null)
        private set

    // sin token la sesión no sirve (por ejemplo, la que dejó una versión anterior de la app)
    private val _usuarioId = MutableStateFlow(if (token == null) null else leerId())
    val usuarioId: StateFlow<Long?> = _usuarioId.asStateFlow()

    @Synchronized
    fun iniciar(id: Long, nuevoToken: String) {
        prefs.edit().putLong(KEY_USUARIO, id).putString(KEY_TOKEN, nuevoToken).apply()
        token = nuevoToken
        _usuarioId.value = id
    }

    /** Cambia el token solo si la sesión sigue siendo la misma. Devuelve false si se cerró mientras tanto. */
    @Synchronized
    fun renovar(tokenAnterior: String, nuevoToken: String): Boolean {
        if (token != tokenAnterior) return false
        prefs.edit().putString(KEY_TOKEN, nuevoToken).apply()
        token = nuevoToken
        return true
    }

    @Synchronized
    fun cerrar() {
        prefs.edit().remove(KEY_USUARIO).remove(KEY_TOKEN).apply()
        token = null
        _usuarioId.value = null
    }

    /** Cierra la sesión solo si todavía usa el token que rechazó el servidor. */
    @Synchronized
    fun cerrarSiEs(tokenRechazado: String) {
        if (token == tokenRechazado) cerrar()
    }

    private fun leerId(): Long? =
        if (prefs.contains(KEY_USUARIO)) prefs.getLong(KEY_USUARIO, -1L) else null

    private companion object {
        const val PREFS = "sesion_costostock"
        const val KEY_USUARIO = "usuario_id"
        const val KEY_TOKEN = "token"
    }
}
