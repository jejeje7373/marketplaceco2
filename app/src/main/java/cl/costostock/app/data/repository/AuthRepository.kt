package cl.costostock.app.data.repository

import cl.costostock.app.data.local.aModelo
import cl.costostock.app.data.local.dao.UsuarioDao
import cl.costostock.app.data.remote.aEntidad
import cl.costostock.app.data.remote.api.UsuariosApiService
import cl.costostock.app.data.remote.dto.LoginDto
import cl.costostock.app.data.remote.dto.RegistroDto
import cl.costostock.app.data.remote.dto.SesionDto
import cl.costostock.app.data.remote.llamarApi
import cl.costostock.app.data.session.SessionManager
import cl.costostock.app.model.Catalogos
import cl.costostock.app.model.Coordenada
import cl.costostock.app.model.Rol
import cl.costostock.app.model.Usuario
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

data class DatosRegistro(
    val nombre: String,
    val email: String,
    val telefono: String,
    val password: String,
    val rol: Rol,
    // Solo para proveedores
    val nombreComercial: String? = null,
    val rut: String? = null,
    val direccion: String? = null,
    val comuna: String? = null,
    /** Punto exacto elegido en el mapa (si no se eligió, se usa el centro de la comuna). */
    val ubicacion: Coordenada? = null
)

/**
 * Cuentas: ms-usuarios revisa la contraseña y entrega un token JWT. En el teléfono solo se guardan
 * el token (SessionManager) y los datos de la cuenta (Room), para no pedir el login cada vez.
 */
class AuthRepository(
    private val usuarioDao: UsuarioDao,
    private val session: SessionManager,
    private val usuariosApi: UsuariosApiService
) {

    @OptIn(ExperimentalCoroutinesApi::class)
    val usuarioActual: Flow<Usuario?> = session.usuarioId.flatMapLatest { id ->
        if (id == null) flowOf(null) else usuarioDao.observarPorId(id).map { it?.aModelo() }
    }

    /** POST /api/auth/login */
    suspend fun login(email: String, password: String): Result<Usuario> = llamarApi {
        iniciarSesion(usuariosApi.login(LoginDto(email.trim(), password)))
    }

    /** POST /api/auth/registro. Los proveedores quedan pendientes hasta que el administrador los valide. */
    suspend fun registrar(datos: DatosRegistro): Result<Usuario> = llamarApi {
        val ubicacion = datos.ubicacion ?: datos.comuna?.let { Catalogos.comunas[it] }
        iniciarSesion(
            usuariosApi.registrar(
                RegistroDto(
                    nombre = datos.nombre.trim(),
                    email = datos.email.trim(),
                    telefono = datos.telefono.replace(" ", "").replace("-", ""),
                    password = datos.password,
                    rol = datos.rol.name,
                    nombreComercial = datos.nombreComercial?.trim(),
                    rut = datos.rut?.trim(),
                    direccion = datos.direccion?.trim(),
                    comuna = datos.comuna,
                    latitud = ubicacion?.latitud,
                    longitud = ubicacion?.longitud
                )
            )
        )
    }

    /**
     * GET /api/auth/sesion: trae un token nuevo y los datos actuales (por ejemplo, si la tienda ya
     * fue aprobada). Sin conexión no pasa nada: se sigue con la sesión guardada.
     */
    suspend fun renovarSesion() {
        val tokenAnterior = session.token ?: return
        llamarApi {
            val renovada = usuariosApi.sesion()
            // si la persona cerró la sesión mientras respondía el servidor, no se vuelve a abrir
            if (session.renovar(tokenAnterior, renovada.token)) usuarioDao.upsert(renovada.usuario.aEntidad())
        }
    }

    /** Cierra la sesión y borra del teléfono los datos de la cuenta. */
    suspend fun cerrarSesion() {
        session.cerrar()
        usuarioDao.borrarTodos()
    }

    private suspend fun iniciarSesion(sesion: SesionDto): Usuario {
        val entidad = sesion.usuario.aEntidad()
        usuarioDao.reemplazarPor(entidad) // primero la cuenta, porque la UI la busca al cambiar la sesión
        session.iniciar(entidad.id, sesion.token)
        return entidad.aModelo()
    }
}
