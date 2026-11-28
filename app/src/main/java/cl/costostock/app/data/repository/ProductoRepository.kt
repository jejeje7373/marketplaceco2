package cl.costostock.app.data.repository

import cl.costostock.app.data.remote.aEntidad
import cl.costostock.app.data.remote.aRequest
import cl.costostock.app.data.remote.api.OfertasApiService
import cl.costostock.app.data.remote.dto.CambioEstadoOfertaDto
import cl.costostock.app.data.remote.dto.OfertaRequestDto
import cl.costostock.app.data.remote.exigirExito
import cl.costostock.app.data.remote.llamarApi
import cl.costostock.app.data.local.aModelo
import cl.costostock.app.data.local.dao.PreguntaDao
import cl.costostock.app.data.local.dao.ProductoDao
import cl.costostock.app.data.local.dao.UsuarioDao
import cl.costostock.app.data.local.entity.PreguntaEntity
import cl.costostock.app.domain.co2.Co2Calculator
import cl.costostock.app.model.EstadoPublicacion
import cl.costostock.app.model.Pregunta
import cl.costostock.app.model.PreguntaPorModerar
import cl.costostock.app.model.Producto
import cl.costostock.app.model.Usuario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class NuevaPublicacion(
    val nombre: String,
    val descripcion: String,
    val categoria: String,
    val precioOriginal: Int,
    val precioOferta: Int,
    val stock: Int,
    val vigenciaHoras: Int,
    val puntoRetiro: String,
    val comuna: String,
    val latitud: Double,
    val longitud: Double,
    val imagen: String
)

/** Cambios que el proveedor puede hacer a una oferta ya publicada. */
data class EdicionOferta(
    val descripcion: String,
    val precioOferta: Int,
    val stock: Int
)

/**
 * Ofertas: el microservicio ms-ofertas es la fuente oficial de los datos y Room funciona como caché.
 * Las pantallas siempre leen de Room (funciona sin conexión) y las escrituras van primero al servidor.
 */
class ProductoRepository(
    private val productoDao: ProductoDao,
    private val preguntaDao: PreguntaDao,
    private val usuarioDao: UsuarioDao,
    private val ofertasApi: OfertasApiService
) {
    val aprobados: Flow<List<Producto>> =
        productoDao.observarAprobados().map { lista -> lista.map { it.aModelo() } }

    val pendientes: Flow<List<Producto>> =
        productoDao.observarPendientes().map { lista -> lista.map { it.aModelo() } }

    val proveedoresPendientes: Flow<List<Usuario>> =
        usuarioDao.observarProveedoresPendientes().map { lista -> lista.map { it.aModelo() } }

    fun producto(id: Long): Flow<Producto?> = productoDao.observarPorId(id).map { it?.aModelo() }

    fun deProveedor(proveedorId: Long): Flow<List<Producto>> =
        productoDao.observarDeProveedor(proveedorId).map { lista -> lista.map { it.aModelo() } }

    // ---------- Sincronización con el microservicio ms-ofertas ----------

    /**
     * GET /api/ofertas: descarga el catálogo y actualiza el caché de Room.
     * Si no hay conexión, Room conserva los últimos datos y la app sigue funcionando.
     */
    suspend fun sincronizar(): Result<Int> = llamarApi {
        val remotas = ofertasApi.listar()
        productoDao.upsertTodos(remotas.map { it.aEntidad() })
        productoDao.eliminarExcepto(remotas.map { it.id })
        remotas.size
    }

    /** POST /api/ofertas. Las publicaciones nuevas quedan aprobadas de inmediato. */
    suspend fun publicar(proveedor: Usuario, datos: NuevaPublicacion): Result<Long> = llamarApi {
        val creada = ofertasApi.crear(
            OfertaRequestDto(
                proveedorId = proveedor.id,
                nombreProveedor = proveedor.nombreComercial ?: proveedor.nombre,
                nombre = datos.nombre.trim(),
                descripcion = datos.descripcion.trim(),
                categoria = datos.categoria,
                precioOriginal = datos.precioOriginal,
                precioOferta = datos.precioOferta,
                stock = datos.stock,
                vigenciaHasta = System.currentTimeMillis() + datos.vigenciaHoras * 3_600_000L,
                puntoRetiro = datos.puntoRetiro.trim(),
                comuna = datos.comuna,
                latitud = datos.latitud,
                longitud = datos.longitud,
                imagen = datos.imagen,
                co2PorUnidadKg = Co2Calculator.factorPorUnidad(datos.categoria),
                estado = EstadoPublicacion.APROBADA.name
            )
        )
        productoDao.upsert(creada.aEntidad())
        creada.id
    }

    /** PUT /api/ofertas/{id}: el proveedor cambia descripción, precio de oferta o stock. */
    suspend fun editar(producto: Producto, edicion: EdicionOferta): Result<Unit> = llamarApi {
        val actualizada = ofertasApi.actualizar(
            producto.id,
            producto.aRequest().copy(
                descripcion = edicion.descripcion.trim(),
                precioOferta = edicion.precioOferta,
                stock = edicion.stock
            )
        )
        productoDao.upsert(actualizada.aEntidad())
    }

    /** DELETE /api/ofertas/{id} */
    suspend fun eliminar(productoId: Long): Result<Unit> = llamarApi {
        ofertasApi.eliminar(productoId).exigirExito()
        productoDao.eliminar(productoId)
    }

    /** PATCH /api/ofertas/{id}/estado: el administrador aprueba o rechaza. */
    suspend fun cambiarEstado(productoId: Long, estado: EstadoPublicacion): Result<Unit> = llamarApi {
        val actualizada = ofertasApi.cambiarEstado(productoId, CambioEstadoOfertaDto(estado.name))
        productoDao.upsert(actualizada.aEntidad())
    }

    suspend fun aprobarProveedor(usuarioId: Long) = usuarioDao.actualizarAprobacion(usuarioId, true)

    suspend fun rechazarProveedor(usuarioId: Long) = usuarioDao.eliminar(usuarioId)

    // ---------- Preguntas (máx. 2 por comprador y producto, moderadas por el admin) ----------

    /** Preguntas aprobadas del producto más las propias del usuario que siguen en revisión. */
    fun preguntas(productoId: Long, usuarioId: Long): Flow<List<Pregunta>> =
        preguntaDao.observarVisibles(productoId, usuarioId).map { lista -> lista.map { it.aModelo() } }

    val preguntasPendientes: Flow<List<PreguntaPorModerar>> =
        preguntaDao.observarPendientes().map { lista -> lista.map { it.aModelo() } }

    suspend fun aprobarPregunta(preguntaId: Long) =
        preguntaDao.actualizarEstado(preguntaId, EstadoPublicacion.APROBADA.name)

    suspend fun rechazarPregunta(preguntaId: Long) =
        preguntaDao.actualizarEstado(preguntaId, EstadoPublicacion.RECHAZADA.name)

    suspend fun preguntasDeUsuario(productoId: Long, usuarioId: Long): Int =
        preguntaDao.contarDeUsuario(productoId, usuarioId)

    suspend fun preguntar(productoId: Long, usuario: Usuario, texto: String) {
        preguntaDao.insertar(
            PreguntaEntity(
                productoId = productoId,
                usuarioId = usuario.id,
                nombreUsuario = usuario.nombre.substringBefore(" "),
                texto = texto.trim(),
                fecha = System.currentTimeMillis(),
                // no se publica hasta que el administrador la apruebe
                estado = EstadoPublicacion.PENDIENTE.name
            )
        )
    }

    suspend fun responder(preguntaId: Long, respuesta: String) =
        preguntaDao.responder(preguntaId, respuesta.trim())

    fun preguntasSinResponder(proveedorId: Long): Flow<Int> =
        preguntaDao.observarSinResponder(proveedorId)
}
