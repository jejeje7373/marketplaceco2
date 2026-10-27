package cl.costostock.app.data.repository

import cl.costostock.app.data.local.aModelo
import cl.costostock.app.data.local.dao.TiendaDao
import cl.costostock.app.data.local.entity.ResenaEntity
import cl.costostock.app.model.Tienda
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Tiendas del mapa, su perfil público y las calificaciones que dejan los compradores. */
class TiendaRepository(private val tiendaDao: TiendaDao) {

    val tiendas: Flow<List<Tienda>> =
        tiendaDao.observarTiendas().map { lista -> lista.map { it.aModelo() } }

    fun tienda(id: Long): Flow<Tienda?> = tiendaDao.observarTienda(id).map { it?.aModelo() }

    /** Cantidad de reseñas por número de estrellas (1..5). */
    fun distribucionEstrellas(proveedorId: Long): Flow<Map<Int, Int>> =
        tiendaDao.observarDistribucion(proveedorId).map { lista ->
            (1..5).associateWith { estrellas -> lista.firstOrNull { it.estrellas == estrellas }?.cantidad ?: 0 }
        }

    /** Estrellas que el comprador ya dio en una compra, por tienda. */
    fun calificacionesDeCompra(compraId: Long): Flow<Map<Long, Int>> =
        tiendaDao.observarResenasDeCompra(compraId).map { lista -> lista.associate { it.proveedorId to it.estrellas } }

    suspend fun calificar(compraId: Long, proveedorId: Long, usuarioId: Long, estrellas: Int) =
        tiendaDao.guardarResena(
            ResenaEntity(
                proveedorId = proveedorId,
                usuarioId = usuarioId,
                compraId = compraId,
                estrellas = estrellas,
                fecha = System.currentTimeMillis()
            )
        )
}
