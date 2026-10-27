package cl.costostock.app.data.repository

import android.database.sqlite.SQLiteConstraintException
import cl.costostock.app.data.local.aModelo
import cl.costostock.app.data.local.dao.UsuarioDao
import cl.costostock.app.data.local.entity.UsuarioEntity
import cl.costostock.app.data.session.PasswordHasher
import cl.costostock.app.data.session.SessionManager
import cl.costostock.app.model.Catalogos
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
    val nombreComercial: String? = null,
    val rut: String? = null,
    val direccion: String? = null,
    val comuna: String? = null
)

class AuthRepository(
    private val usuarioDao: UsuarioDao,
    private val session: SessionManager
) {

    @OptIn(ExperimentalCoroutinesApi::class)
    val usuarioActual: Flow<Usuario?> = session.usuarioId.flatMapLatest { id ->
        if (id == null) flowOf(null) else usuarioDao.observarPorId(id).map { it?.aModelo() }
    }

    suspend fun login(email: String, password: String): Result<Usuario> {
        val entidad = usuarioDao.buscarPorEmail(email.trim().lowercase())
            ?: return Result.failure(IllegalArgumentException("No existe una cuenta con ese correo"))
        if (!PasswordHasher.verificar(password, entidad.salt, entidad.passwordHash)) {
            return Result.failure(IllegalArgumentException("Contraseña incorrecta"))
        }
        session.iniciar(entidad.id)
        return Result.success(entidad.aModelo())
    }

    suspend fun registrar(datos: DatosRegistro): Result<Usuario> {
        val email = datos.email.trim().lowercase()
        if (usuarioDao.buscarPorEmail(email) != null) {
            return Result.failure(IllegalArgumentException("Ese correo ya está registrado"))
        }
        val salt = PasswordHasher.nuevoSalt()
        // la tienda se ubica en el centro de su comuna (todas son de la V Región)
        val ubicacionTienda = datos.comuna?.let { Catalogos.comunas[it] }
        val entidad = UsuarioEntity(
            nombre = datos.nombre.trim(),
            email = email,
            telefono = datos.telefono.replace(" ", ""),
            passwordHash = PasswordHasher.hash(datos.password, salt),
            salt = salt,
            rol = datos.rol.name,
            nombreComercial = datos.nombreComercial?.trim(),
            rut = datos.rut?.trim(),
            // Los proveedores quedan pendientes hasta que el administrador los valide
            aprobado = datos.rol != Rol.PROVEEDOR,
            direccion = datos.direccion?.trim(),
            comuna = datos.comuna,
            latitud = ubicacionTienda?.latitud,
            longitud = ubicacionTienda?.longitud
        )
        return try {
            val id = usuarioDao.insertar(entidad)
            session.iniciar(id)
            Result.success(entidad.copy(id = id).aModelo())
        } catch (e: SQLiteConstraintException) {
            Result.failure(IllegalArgumentException("Ese correo ya está registrado"))
        }
    }

    fun cerrarSesion() = session.cerrar()
}
