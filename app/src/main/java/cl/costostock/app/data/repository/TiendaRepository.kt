package cl.costostock.app.data.repository

import cl.costostock.app.data.local.aModelo
import cl.costostock.app.data.local.dao.TiendaDao
import cl.costostock.app.data.local.dao.UsuarioDao
import cl.costostock.app.data.local.entity.TiendaEntity
import cl.costostock.app.data.remote.aEntidad
import cl.costostock.app.data.remote.api.UsuariosApiService
import cl.costostock.app.data.remote.dto.CalificarDto
import cl.costostock.app.data.remote.exigirExito
import cl.costostock.app.data.remote.llamarApi
import cl.costostock.app.model.Tienda
import cl.costostock.app.model.Usuario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Tiendas del mapa, calificaciones y validación de proveedores.
 * ms-usuarios es la fuente oficial y Room guarda una copia para verlas sin conexión.
 */
class TiendaRepository(
    private val tiendaDao: TiendaDao,
    private val usuarioDao: UsuarioDao,
    private val usuariosApi: UsuariosApiService
) {

    val tiendas: Flow<List<Tienda>> =
        tiendaDao.observarTiendas().map { lista -> lista.map { it.aModelo() } }

    val proveedoresPendientes: Flow<List<Usuario>> =
        usuarioDao.observarProveedoresPendientes().map { lista -> lista.map { it.aModelo() } }

    fun tienda(id: Long): Flow<Tienda?> = tiendaDao.observarTienda(id).map { it?.aModelo() }

    /** Cantidad de reseñas por número de estrellas (1..5). */
    fun distribucionEstrellas(proveedorId: Long): Flow<Map<Int, Int>> =
        tiendaDao.observarDistribucion(proveedorId).map { lista ->
            (1..5).associateWith { estrellas -> lista.firstOrNull { it.estrellas == estrellas }?.cantidad ?: 0 }
        }

    /** Estrellas que el comprador ya dio en una compra, por tienda. */
    fun calificacionesDeCompra(compraId: Long): Flow<Map<Long, Int>> =
        tiendaDao.observarResenasDeCompra(compraId).map { lista -> lista.associate { it.proveedorId to it.estrellas } }

    /** GET /api/tiendas y GET /api/resenas: actualiza la copia de Room. */
    suspend fun sincronizar(): Result<Unit> = llamarApi {
        val tiendas = usuariosApi.tiendas()
        val resenas = usuariosApi.resenas()
        tiendaDao.reemplazarTodo(tiendas.map { it.aEntidad() }, resenas.map { it.aEntidad() })
    }

    /** POST /api/resenas: el servidor comprueba que la compra sea propia, de esa tienda y ya retirada. */
    suspend fun calificar(codigoVoucher: String, proveedorId: Long, estrellas: Int): Result<Unit> = llamarApi {
        val resena = usuariosApi.calificar(CalificarDto(codigoVoucher, proveedorId, estrellas))
        tiendaDao.upsertResena(resena.aEntidad())
    }

    // ---------- Validación de proveedores (administrador) ----------

    /** GET /api/usuarios/pendientes */
    suspend fun sincronizarPendientes(): Result<Unit> = llamarApi {
        usuarioDao.reemplazarPendientes(usuariosApi.proveedoresPendientes().map { it.aEntidad() })
    }

    /** PATCH /api/usuarios/{id}/aprobar: deja de estar pendiente y aparece en el mapa. */
    suspend fun aprobarProveedor(id: Long): Result<Unit> = llamarApi {
        val aprobado = usuariosApi.aprobarProveedor(id)
        usuarioDao.eliminar(id)
        if (aprobado.latitud != null && aprobado.longitud != null) {
            tiendaDao.upsert(
                TiendaEntity(
                    id = aprobado.id,
                    nombre = aprobado.nombreComercial ?: aprobado.nombre,
                    direccion = aprobado.direccion.orEmpty(),
                    comuna = aprobado.comuna.orEmpty(),
                    latitud = aprobado.latitud,
                    longitud = aprobado.longitud
                )
            )
        }
    }

    /** DELETE /api/usuarios/{id}: rechazar la solicitud elimina la cuenta. */
    suspend fun rechazarProveedor(id: Long): Result<Unit> = llamarApi {
        usuariosApi.rechazarProveedor(id).exigirExito()
        usuarioDao.eliminar(id)
    }
}
