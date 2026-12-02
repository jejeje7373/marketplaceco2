package cl.costostock.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import cl.costostock.app.data.local.entity.CarritoConProducto
import cl.costostock.app.data.local.entity.CarritoItemEntity
import cl.costostock.app.data.local.entity.CompraConItems
import cl.costostock.app.data.local.entity.CompraEntity
import cl.costostock.app.data.local.entity.CompraItemEntity
import cl.costostock.app.data.local.entity.ConteoEstrellas
import cl.costostock.app.data.local.entity.MetricasVentas
import cl.costostock.app.data.local.entity.PreguntaEntity
import cl.costostock.app.data.local.entity.PreguntaPendiente
import cl.costostock.app.data.local.entity.ProductoEntity
import cl.costostock.app.data.local.entity.ResenaEntity
import cl.costostock.app.data.local.entity.TiendaEntity
import cl.costostock.app.data.local.entity.TiendaResumen
import cl.costostock.app.data.local.entity.UsuarioEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UsuarioDao {
    @Upsert
    suspend fun upsert(usuario: UsuarioEntity)

    @Upsert
    suspend fun upsertTodos(usuarios: List<UsuarioEntity>)

    @Query("SELECT * FROM usuarios WHERE id = :id")
    fun observarPorId(id: Long): Flow<UsuarioEntity?>

    @Query("SELECT * FROM usuarios WHERE rol = 'PROVEEDOR' AND aprobado = 0 ORDER BY id DESC")
    fun observarProveedoresPendientes(): Flow<List<UsuarioEntity>>

    @Query("DELETE FROM usuarios WHERE id = :id")
    suspend fun eliminar(id: Long)

    @Query("DELETE FROM usuarios")
    suspend fun borrarTodos()

    @Query("DELETE FROM usuarios WHERE rol = 'PROVEEDOR' AND aprobado = 0")
    suspend fun borrarPendientes()

    /** Al iniciar sesión se borran los datos de la cuenta anterior. */
    @Transaction
    suspend fun reemplazarPor(usuario: UsuarioEntity) {
        borrarTodos()
        upsert(usuario)
    }

    /** Actualiza la lista de proveedores por validar (solo la descarga el administrador). */
    @Transaction
    suspend fun reemplazarPendientes(pendientes: List<UsuarioEntity>) {
        borrarPendientes()
        upsertTodos(pendientes)
    }
}

@Dao
interface ProductoDao {
    @Insert
    suspend fun insertar(producto: ProductoEntity): Long

    /** Inserta o actualiza (sin borrar la fila, así el carrito que apunta al producto se mantiene). */
    @Upsert
    suspend fun upsert(producto: ProductoEntity)

    @Upsert
    suspend fun upsertTodos(productos: List<ProductoEntity>)

    /** Borra del caché local las ofertas que ya no existen en el microservicio. */
    @Query("DELETE FROM productos WHERE id NOT IN (:ids)")
    suspend fun eliminarExcepto(ids: List<Long>)

    @Query("DELETE FROM productos")
    suspend fun borrarTodos()

    @Query("DELETE FROM productos WHERE id = :id")
    suspend fun eliminar(id: Long)

    @Query("UPDATE productos SET stock = stock + :cantidad WHERE id = :id")
    suspend fun reponerStock(id: Long, cantidad: Int)

    @Query("SELECT * FROM productos WHERE estado = 'APROBADA' ORDER BY vigenciaHasta ASC")
    fun observarAprobados(): Flow<List<ProductoEntity>>

    @Query("SELECT * FROM productos WHERE id = :id")
    fun observarPorId(id: Long): Flow<ProductoEntity?>

    @Query("SELECT * FROM productos WHERE id = :id")
    suspend fun obtenerPorId(id: Long): ProductoEntity?

    @Query("SELECT * FROM productos WHERE proveedorId = :proveedorId ORDER BY creadoEn DESC")
    fun observarDeProveedor(proveedorId: Long): Flow<List<ProductoEntity>>

    @Query("SELECT * FROM productos WHERE estado = 'PENDIENTE' ORDER BY creadoEn ASC")
    fun observarPendientes(): Flow<List<ProductoEntity>>

    /** Descuenta stock solo si alcanza; devuelve las filas modificadas (0 = sin stock). */
    @Query("UPDATE productos SET stock = stock - :cantidad WHERE id = :id AND stock >= :cantidad")
    suspend fun descontarStock(id: Long, cantidad: Int): Int
}

@Dao
interface CarritoDao {
    @Transaction
    @Query("SELECT * FROM carrito WHERE usuarioId = :usuarioId ORDER BY id")
    fun observarItems(usuarioId: Long): Flow<List<CarritoConProducto>>

    @Transaction
    @Query("SELECT * FROM carrito WHERE usuarioId = :usuarioId ORDER BY id")
    suspend fun obtenerItems(usuarioId: Long): List<CarritoConProducto>

    @Query("SELECT COALESCE(SUM(cantidad), 0) FROM carrito WHERE usuarioId = :usuarioId")
    fun observarCantidadTotal(usuarioId: Long): Flow<Int>

    @Query("SELECT * FROM carrito WHERE usuarioId = :usuarioId AND productoId = :productoId LIMIT 1")
    suspend fun buscar(usuarioId: Long, productoId: Long): CarritoItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(item: CarritoItemEntity)

    @Query("UPDATE carrito SET cantidad = :cantidad WHERE id = :id")
    suspend fun actualizarCantidad(id: Long, cantidad: Int)

    @Query("DELETE FROM carrito WHERE id = :id")
    suspend fun eliminar(id: Long)

    @Query("DELETE FROM carrito WHERE usuarioId = :usuarioId")
    suspend fun vaciar(usuarioId: Long)
}

@Dao
interface CompraDao {
    @Insert
    suspend fun insertarCompra(compra: CompraEntity): Long

    @Insert
    suspend fun insertarItems(items: List<CompraItemEntity>)

    @Transaction
    @Query("SELECT * FROM compras WHERE usuarioId = :usuarioId ORDER BY fecha DESC")
    fun observarDeUsuario(usuarioId: Long): Flow<List<CompraConItems>>

    @Transaction
    @Query("SELECT * FROM compras WHERE id = :id")
    fun observarPorId(id: Long): Flow<CompraConItems?>

    @Query("SELECT codigoVoucher FROM compras WHERE usuarioId = :usuarioId")
    suspend fun obtenerCodigos(usuarioId: Long): List<String>

    @Query(
        """SELECT DISTINCT c.codigoVoucher FROM compras c
           INNER JOIN compra_items ci ON ci.compraId = c.id
           WHERE ci.proveedorId = :proveedorId"""
    )
    suspend fun obtenerCodigosDeProveedor(proveedorId: Long): List<String>

    @Query("SELECT * FROM compras WHERE codigoVoucher = :codigo LIMIT 1")
    suspend fun obtenerPorCodigo(codigo: String): CompraEntity?

    @Query("SELECT * FROM compra_items WHERE compraId = :compraId")
    suspend fun obtenerItems(compraId: Long): List<CompraItemEntity>

    @Query("UPDATE compras SET estado = :estado WHERE codigoVoucher = :codigo")
    suspend fun actualizarEstado(codigo: String, estado: String)

    /** Sus ítems se borran solos por la clave foránea con CASCADE. */
    @Query("DELETE FROM compras WHERE codigoVoucher = :codigo")
    suspend fun eliminarPorCodigo(codigo: String)

    @Query(
        """SELECT COALESCE(SUM(cantidad), 0) AS unidades,
                  COALESCE(SUM(cantidad * precioUnitario), 0) AS ingresos,
                  COALESCE(SUM(co2Kg), 0.0) AS co2Kg
           FROM compra_items WHERE proveedorId = :proveedorId"""
    )
    fun observarMetricasProveedor(proveedorId: Long): Flow<MetricasVentas>
}

@Dao
interface PreguntaDao {
    @Upsert
    suspend fun upsert(pregunta: PreguntaEntity)

    @Upsert
    suspend fun upsertTodas(preguntas: List<PreguntaEntity>)

    @Query("DELETE FROM preguntas")
    suspend fun borrarTodas()

    /** Reemplaza la copia local por las preguntas que el servidor le permite ver a esta cuenta. */
    @Transaction
    suspend fun reemplazarTodas(preguntas: List<PreguntaEntity>) {
        borrarTodas()
        upsertTodas(preguntas)
    }

    /** Preguntas públicas (aprobadas) más las propias del usuario, aunque sigan en revisión. */
    @Query(
        """SELECT * FROM preguntas WHERE productoId = :productoId
           AND (estado = 'APROBADA' OR usuarioId = :usuarioId) ORDER BY fecha ASC"""
    )
    fun observarVisibles(productoId: Long, usuarioId: Long): Flow<List<PreguntaEntity>>

    /** Las rechazadas no cuentan para el máximo de 2 preguntas por producto. */
    @Query(
        """SELECT COUNT(*) FROM preguntas WHERE productoId = :productoId
           AND usuarioId = :usuarioId AND estado != 'RECHAZADA'"""
    )
    suspend fun contarDeUsuario(productoId: Long, usuarioId: Long): Int

    @Query(
        """SELECT COUNT(*) FROM preguntas p INNER JOIN productos pr ON pr.id = p.productoId
           WHERE pr.proveedorId = :proveedorId AND p.estado = 'APROBADA' AND p.respuesta IS NULL"""
    )
    fun observarSinResponder(proveedorId: Long): Flow<Int>

    @Query(
        """SELECT p.*, pr.nombre AS nombreProducto, pr.nombreProveedor AS nombreTienda
           FROM preguntas p INNER JOIN productos pr ON pr.id = p.productoId
           WHERE p.estado = 'PENDIENTE' ORDER BY p.fecha ASC"""
    )
    fun observarPendientes(): Flow<List<PreguntaPendiente>>
}

/**
 * Consulta base de tiendas con sus estrellas y ventas. Las tiendas y calificaciones vienen de
 * ms-usuarios; las ventas se calculan con las compras guardadas en este teléfono.
 */
private const val SQL_TIENDAS =
    """SELECT t.*,
              (SELECT AVG(r.estrellas) FROM resenas r WHERE r.proveedorId = t.id) AS calificacion,
              (SELECT COUNT(*) FROM resenas r WHERE r.proveedorId = t.id) AS numResenas,
              (SELECT COUNT(DISTINCT ci.compraId) FROM compra_items ci WHERE ci.proveedorId = t.id) AS ventas,
              (SELECT COALESCE(SUM(ci.co2Kg), 0.0) FROM compra_items ci WHERE ci.proveedorId = t.id) AS co2Kg
       FROM tiendas t"""

@Dao
interface TiendaDao {
    @Query(SQL_TIENDAS + " ORDER BY nombre")
    fun observarTiendas(): Flow<List<TiendaResumen>>

    @Query(SQL_TIENDAS + " WHERE t.id = :id")
    fun observarTienda(id: Long): Flow<TiendaResumen?>

    @Query("SELECT estrellas, COUNT(*) AS cantidad FROM resenas WHERE proveedorId = :proveedorId GROUP BY estrellas")
    fun observarDistribucion(proveedorId: Long): Flow<List<ConteoEstrellas>>

    /** Mis calificaciones de una compra: se unen por el código del voucher. */
    @Query(
        """SELECT r.* FROM resenas r INNER JOIN compras c ON c.codigoVoucher = r.codigoVoucher
           WHERE c.id = :compraId"""
    )
    fun observarResenasDeCompra(compraId: Long): Flow<List<ResenaEntity>>

    @Query("SELECT COUNT(*) FROM tiendas")
    suspend fun contar(): Int

    @Upsert
    suspend fun upsert(tienda: TiendaEntity)

    @Upsert
    suspend fun upsertTodas(tiendas: List<TiendaEntity>)

    @Upsert
    suspend fun upsertResena(resena: ResenaEntity)

    @Upsert
    suspend fun upsertResenas(resenas: List<ResenaEntity>)

    @Query("DELETE FROM tiendas")
    suspend fun borrarTiendas()

    @Query("DELETE FROM resenas")
    suspend fun borrarResenas()

    /** Reemplaza las tiendas y sus calificaciones en una sola transacción. */
    @Transaction
    suspend fun reemplazarTodo(tiendas: List<TiendaEntity>, resenas: List<ResenaEntity>) {
        borrarTiendas()
        upsertTodas(tiendas)
        borrarResenas()
        upsertResenas(resenas)
    }
}
