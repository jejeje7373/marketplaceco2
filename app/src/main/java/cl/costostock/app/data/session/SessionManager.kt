package cl.costostock.app.data.session

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Guarda localmente qué usuario tiene la sesión iniciada (solo su id).
 * Se expone como StateFlow para que la UI reaccione al login/logout.
 */
class SessionManager(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _usuarioId = MutableStateFlow(leerId())
    val usuarioId: StateFlow<Long?> = _usuarioId.asStateFlow()

    fun iniciar(id: Long) {
        prefs.edit().putLong(KEY_USUARIO, id).apply()
        _usuarioId.value = id
    }

    fun cerrar() {
        prefs.edit().remove(KEY_USUARIO).apply()
        _usuarioId.value = null
    }

    private fun leerId(): Long? =
        if (prefs.contains(KEY_USUARIO)) prefs.getLong(KEY_USUARIO, -1L) else null

    private companion object {
        const val PREFS = "sesion_costostock"
        const val KEY_USUARIO = "usuario_id"
    }
}
