package cl.costostock.app.data.repository

import cl.costostock.app.data.remote.aEntidad
import cl.costostock.app.data.remote.aRequest
import cl.costostock.app.data.remote.api.OfertasApiService
import cl.costostock.app.data.remote.api.UsuariosApiService
import cl.costostock.app.data.remote.dto.CambioEstadoOfertaDto
import cl.costostock.app.data.remote.dto.CambioEstadoPreguntaDto
import cl.costostock.app.data.remote.dto.OfertaRequestDto
import cl.costostock.app.data.remote.dto.PreguntarDto
import cl.costostock.app.data.remote.dto.ResponderDto
import cl.costostock.app.data.remote.exigirExito
import cl.costostock.app.data.remote.llamarApi
import cl.costostock.app.data.local.aModelo
import cl.costostock.app.data.local.dao.PreguntaDao
import cl.costostock.app.data.local.dao.ProductoDao
import cl.costostock.app.domain.co2.Co2Calculator
import cl.costostock.app.model.EstadoPublicacion
import cl.costostock.app.model.Pregunta
import cl.costostock.app.model.PreguntaPorModerar
import cl.costostock.app.model.Producto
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
 * Ofertas (ms-ofertas) y sus preguntas (ms-usuarios): los microservicios son la fuente oficial y
 * Room funciona como caché. Las pantallas leen de Room (también sin conexión) y las escrituras van
 * primero al servidor.
 */
class ProductoRepository(
    private val productoDao: ProductoDao,
    private val preguntaDao: PreguntaDao,
    private val ofertasApi: OfertasApiService,
    private val usuariosApi: UsuariosApiService
) {
    val aprobados: Flow<List<Producto>> =
        productoDao.observarAprobados().map { lista -> lista.map { it.aModelo() } }

    val pendientes: Flow<List<Producto>> =
        productoDao.observarPendientes().map { lista -> lista.map { it.aModelo() } }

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
        if (remotas.isEmpty()) {
            productoDao.borrarTodos()
        } else {
            productoDao.upsertTodos(remotas.map { it.aEntidad() })
            productoDao.eliminarExcepto(remotas.map { it.id })
        }
        remotas.size
    }

    /** POST /api/ofertas. El servidor la guarda a nombre de la tienda del token y queda aprobada. */
    suspend fun publicar(datos: NuevaPublicacion): Result<Long> = llamarApi {
        val creada = ofertasApi.crear(
            OfertaRequestDto(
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
                co2PorUnidadKg = Co2Calculator.factorPorUnidad(datos.categoria)
            )
        )
        productoDao.upsert(creada.aEntidad())
        creada.id
    }

    /** PUT /api/ofertas/{id}: el proveedor cambia descripción, precio de oferta o stock. */
    suspend fun editar(producto: Producto, edicion: EdicionOferta): Result<Unit> = llamarApi {
        val versionActual = runCatching { ofertasApi.obtener(producto.id).version }.getOrNull()
        val actualizada = ofertasApi.actualizar(
            producto.id,
            producto.aRequest().copy(
                descripcion = edicion.descripcion.trim(),
                precioOferta = edicion.precioOferta,
                stock = edicion.stock,
                version = versionActual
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

    // ---------- Preguntas en ms-usuarios (máx. 2 por comprador y producto, moderadas por el admin) ----------

    /** GET /api/preguntas: el servidor envía solo las que esta cuenta puede ver. */
    suspend fun sincronizarPreguntas(): Result<Unit> = llamarApi {
        preguntaDao.reemplazarTodas(usuariosApi.preguntas().map { it.aEntidad() })
    }

    /** Preguntas aprobadas del producto más las propias del usuario que siguen en revisión. */
    fun preguntas(productoId: Long, usuarioId: Long): Flow<List<Pregunta>> =
        preguntaDao.observarVisibles(productoId, usuarioId).map { lista -> lista.map { it.aModelo() } }

    val preguntasPendientes: Flow<List<PreguntaPorModerar>> =
        preguntaDao.observarPendientes().map { lista -> lista.map { it.aModelo() } }

    /** PATCH /api/preguntas/{id}/estado: el administrador aprueba o rechaza. */
    suspend fun moderarPregunta(preguntaId: Long, estado: EstadoPublicacion): Result<Unit> = llamarApi {
        val moderada = usuariosApi.moderarPregunta(preguntaId, CambioEstadoPreguntaDto(estado.name))
        preguntaDao.upsert(moderada.aEntidad())
    }

    suspend fun preguntasDeUsuario(productoId: Long, usuarioId: Long): Int =
        preguntaDao.contarDeUsuario(productoId, usuarioId)

    /** POST /api/preguntas: queda pendiente hasta que el administrador la apruebe. */
    suspend fun preguntar(productoId: Long, texto: String): Result<Unit> = llamarApi {
        preguntaDao.upsert(usuariosApi.preguntar(PreguntarDto(productoId, texto.trim())).aEntidad())
    }

    /** PATCH /api/preguntas/{id}/respuesta: solo puede responder la tienda que publicó la oferta. */
    suspend fun responder(preguntaId: Long, respuesta: String): Result<Unit> = llamarApi {
        preguntaDao.upsert(usuariosApi.responder(preguntaId, ResponderDto(respuesta.trim())).aEntidad())
    }

    fun preguntasSinResponder(proveedorId: Long): Flow<Int> =
        preguntaDao.observarSinResponder(proveedorId)
}
