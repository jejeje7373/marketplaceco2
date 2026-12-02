package cl.costostock.app.viewmodel

import cl.costostock.app.data.repository.EdicionOferta
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.costostock.app.data.local.entity.MetricasVentas
import cl.costostock.app.data.repository.AuthRepository
import cl.costostock.app.data.repository.CompraRepository
import cl.costostock.app.data.repository.NuevaPublicacion
import cl.costostock.app.data.repository.ProductoRepository
import cl.costostock.app.data.repository.TiendaRepository
import cl.costostock.app.domain.co2.Co2Calculator
import cl.costostock.app.domain.validation.CampoForm
import cl.costostock.app.domain.validation.ValidationResult
import cl.costostock.app.domain.validation.Validators
import cl.costostock.app.model.Catalogos
import cl.costostock.app.model.Coordenada
import cl.costostock.app.model.DireccionSugerida
import cl.costostock.app.model.EstadoPublicacion
import cl.costostock.app.model.PreguntaPorModerar
import cl.costostock.app.model.Producto
import cl.costostock.app.model.Usuario
import cl.costostock.app.nativo.UbicacionHelper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ------------------------- Panel del proveedor -------------------------

data class PanelProveedorUiState(
    val cargando: Boolean = true,
    val usuario: Usuario? = null,
    val productos: List<Producto> = emptyList(),
    val metricas: MetricasVentas = MetricasVentas(0, 0, 0.0),
    val preguntasSinResponder: Int = 0,
    val procesando: Boolean = false,
    val mensaje: String? = null
) {
    val activos: Int get() = productos.count { it.estado == EstadoPublicacion.APROBADA && it.estaVigente() }
    val pendientes: Int get() = productos.count { it.estado == EstadoPublicacion.PENDIENTE }
}

/** Métricas de ventas e impacto ambiental del proveedor. */
@OptIn(ExperimentalCoroutinesApi::class)
class PanelProveedorViewModel(
    private val productoRepository: ProductoRepository,
    private val compraRepository: CompraRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private data class Operacion(val procesando: Boolean = false, val mensaje: String? = null)
    private val operacion = MutableStateFlow(Operacion())

    val uiState: StateFlow<PanelProveedorUiState> = authRepository.usuarioActual
        .flatMapLatest { usuario ->
            if (usuario == null) flowOf(PanelProveedorUiState(cargando = false))
            else combine(
                productoRepository.deProveedor(usuario.id),
                compraRepository.metricasProveedor(usuario.id),
                productoRepository.preguntasSinResponder(usuario.id)
            ) { productos, metricas, sinResponder ->
                PanelProveedorUiState(false, usuario, productos, metricas, sinResponder)
            }
        }
        .combine(operacion) { estado, op -> estado.copy(procesando = op.procesando, mensaje = op.mensaje) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PanelProveedorUiState())

    init {
        // al abrir el panel trae las ofertas (ms-ofertas), preguntas (ms-usuarios) y ventas (ms-vouchers)
        viewModelScope.launch {
            productoRepository.sincronizar()
            productoRepository.sincronizarPreguntas()
            val proveedorId = authRepository.usuarioActual.firstOrNull()?.id
            if (proveedorId != null) compraRepository.sincronizarVentasProveedor(proveedorId)
        }
    }

    /** PUT /api/ofertas/{id}: valida los campos con las mismas reglas del formulario de publicar. */
    fun editar(producto: Producto, descripcion: String, precioOferta: String, stock: String) {
        val error = listOf(
            Validators.descripcion(descripcion),
            Validators.precioOferta(precioOferta, producto.precioOriginal.toString()),
            Validators.stock(stock)
        ).firstOrNull { !it.esValido }?.error
        if (error != null) {
            operacion.value = Operacion(mensaje = error)
            return
        }
        ejecutar("\"${producto.nombre}\" actualizada en el servidor") {
            productoRepository.editar(producto, EdicionOferta(descripcion, precioOferta.toInt(), stock.toInt()))
        }
    }

    /** DELETE /api/ofertas/{id} */
    fun eliminar(producto: Producto) = ejecutar("\"${producto.nombre}\" eliminada") {
        productoRepository.eliminar(producto.id)
    }

    private fun ejecutar(exito: String, accion: suspend () -> Result<Unit>) {
        operacion.value = Operacion(procesando = true)
        viewModelScope.launch {
            val resultado = accion()
            operacion.value = Operacion(mensaje = resultado.fold({ exito }, { it.message }))
        }
    }

    fun mensajeMostrado() {
        operacion.value = operacion.value.copy(mensaje = null)
    }
}

// ------------------------- Publicar producto -------------------------

data class PublicarUiState(
    val nombre: CampoForm = CampoForm(),
    val descripcion: CampoForm = CampoForm(),
    val categoria: CampoForm = CampoForm(),
    val precioOriginal: CampoForm = CampoForm(),
    val precioOferta: CampoForm = CampoForm(),
    val stock: CampoForm = CampoForm(),
    val vigenciaHoras: CampoForm = CampoForm(valor = "24"),
    val direccion: CampoForm = CampoForm(),
    val comuna: CampoForm = CampoForm(),
    val imagen: String? = null,
    val errorImagen: String? = null,
    val ubicacionGps: Coordenada? = null,
    val ubicando: Boolean = false,
    val proveedorAprobado: Boolean = true,
    val publicando: Boolean = false,
    val intentosFallidos: Int = 0,
    val mensaje: String? = null,
    val publicado: Boolean = false
) {
    /** Vista previa del CO2 que evitará cada unidad vendida según la categoría. */
    val co2PorUnidad: Double?
        get() = categoria.valor.takeIf { it.isNotBlank() }?.let(Co2Calculator::factorPorUnidad)

    val descuento: Int?
        get() {
            val o = precioOriginal.valor.toIntOrNull() ?: return null
            val f = precioOferta.valor.toIntOrNull() ?: return null
            return if (o > 0 && f in 1 until o) ((o - f) * 100) / o else null
        }
}

class PublicarProductoViewModel(
    private val productoRepository: ProductoRepository,
    private val authRepository: AuthRepository,
    private val ubicacionHelper: UbicacionHelper
) : ViewModel() {

    private val _uiState = MutableStateFlow(PublicarUiState())
    val uiState: StateFlow<PublicarUiState> = _uiState

    private var tienda: Usuario? = null

    init {
        // por si el administrador ya aprobó la tienda después de que inició sesión
        viewModelScope.launch { authRepository.renovarSesion() }
        viewModelScope.launch {
            authRepository.usuarioActual.filterNotNull().collect { usuario ->
                val primeraVez = tienda == null
                tienda = usuario
                _uiState.update {
                    val estado = it.copy(proveedorAprobado = usuario.aprobado)
                    if (primeraVez) prellenarConTienda(estado) else estado
                }
            }
        }
    }

    /** Por defecto el punto de retiro es la dirección de la tienda (siempre en la V Región). */
    private fun prellenarConTienda(estado: PublicarUiState): PublicarUiState {
        val t = tienda ?: return estado
        return estado.copy(
            direccion = CampoForm(valor = t.direccion.orEmpty()),
            comuna = CampoForm(valor = t.comuna?.takeIf(Catalogos::esComunaDeLaRegion).orEmpty())
        )
    }

    private val reglaOferta: (String) -> ValidationResult =
        { Validators.precioOferta(it, _uiState.value.precioOriginal.valor) }

    fun onNombreChange(v: String) = _uiState.update { it.copy(nombre = it.nombre.conValor(v, Validators::nombreProducto)) }
    fun onDescripcionChange(v: String) = _uiState.update { it.copy(descripcion = it.descripcion.conValor(v, Validators::descripcion)) }
    fun onCategoriaChange(v: String) = _uiState.update { it.copy(categoria = it.categoria.conValor(v) { c -> Validators.seleccion(c, "una categoría") }) }
    fun onComunaChange(v: String) = _uiState.update { it.copy(comuna = it.comuna.conValor(v, Validators::comunaRegion)) }
    fun onDireccionChange(v: String) = _uiState.update { it.copy(direccion = it.direccion.conValor(v, Validators::direccion)) }

    /** Punto elegido en el mapa. Igual que con el GPS, debe estar dentro de la V Región. */
    fun setUbicacionMapa(coordenada: Coordenada, direccion: String, comuna: String) {
        val enRegion = Validators.ubicacionEnRegion(coordenada)
        _uiState.update {
            if (!enRegion.esValido) it.copy(mensaje = enRegion.error)
            else it.copy(
                ubicacionGps = coordenada,
                direccion = it.direccion.conValor(direccion, Validators::direccion),
                comuna = it.comuna.conValor(comuna, Validators::comunaRegion),
                mensaje = "Ubicación señalada en el mapa 📍"
            )
        }
    }

    /** Al elegir otra dirección se descarta el punto anterior, porque ya no corresponde. */
    fun onSugerenciaElegida(sugerencia: DireccionSugerida) = _uiState.update {
        it.copy(
            ubicacionGps = null,
            direccion = it.direccion.conValor(sugerencia.direccion, Validators::direccion),
            comuna = it.comuna.conValor(sugerencia.comuna, Validators::comunaRegion)
        )
    }

    fun onStockChange(v: String) = _uiState.update { it.copy(stock = it.stock.conValor(v.filter(Char::isDigit), Validators::stock)) }
    fun onVigenciaChange(v: String) = _uiState.update { it.copy(vigenciaHoras = it.vigenciaHoras.conValor(v.filter(Char::isDigit), Validators::vigenciaHoras)) }

    fun onPrecioOriginalChange(v: String) = _uiState.update { estado ->
        val original = estado.precioOriginal.conValor(v.filter(Char::isDigit)) { Validators.precio(it, "el precio original") }
        // la oferta depende del precio original: se revalida si ya fue escrita
        val oferta = if (estado.precioOferta.tocado) {
            estado.precioOferta.validar { Validators.precioOferta(it, original.valor) }
        } else estado.precioOferta
        estado.copy(precioOriginal = original, precioOferta = oferta)
    }

    fun onPrecioOfertaChange(v: String) = _uiState.update {
        it.copy(precioOferta = it.precioOferta.conValor(v.filter(Char::isDigit), reglaOferta))
    }

    fun onImagenSeleccionada(ruta: String?) = _uiState.update {
        if (ruta == null) it.copy(mensaje = "No se pudo obtener la imagen")
        else it.copy(imagen = ruta, errorImagen = null)
    }

    fun onPermisoDenegado(recurso: String) = _uiState.update {
        it.copy(mensaje = "Permiso de $recurso denegado. Puedes habilitarlo en Ajustes.")
    }

    fun usarUbicacionActual() {
        _uiState.update { it.copy(ubicando = true) }
        viewModelScope.launch {
            val coordenada = ubicacionHelper.obtenerUbicacion()
            _uiState.update {
                when {
                    coordenada == null ->
                        it.copy(ubicando = false, mensaje = "No se pudo obtener la ubicación. ¿GPS activado?")
                    // el punto de retiro debe quedar dentro de la V Región
                    !Validators.ubicacionEnRegion(coordenada).esValido ->
                        it.copy(ubicando = false, mensaje = Validators.ubicacionEnRegion(coordenada).error)
                    else ->
                        it.copy(ubicando = false, ubicacionGps = coordenada, mensaje = "Punto de retiro fijado con GPS 📍")
                }
            }
        }
    }

    fun mensajeMostrado() = _uiState.update { it.copy(mensaje = null) }

    /** Limpia el formulario después de publicar (la pestaña conserva su ViewModel). */
    fun reiniciar() = _uiState.update { prellenarConTienda(PublicarUiState(proveedorAprobado = it.proveedorAprobado)) }

    fun publicar() {
        val s = _uiState.value
        if (!s.proveedorAprobado) {
            _uiState.update { it.copy(mensaje = "Tu cuenta aún no ha sido validada por el administrador") }
            return
        }
        val v = s.copy(
            nombre = s.nombre.validar(Validators::nombreProducto),
            descripcion = s.descripcion.validar(Validators::descripcion),
            categoria = s.categoria.validar { Validators.seleccion(it, "una categoría") },
            precioOriginal = s.precioOriginal.validar { Validators.precio(it, "el precio original") },
            precioOferta = s.precioOferta.validar { Validators.precioOferta(it, s.precioOriginal.valor) },
            stock = s.stock.validar(Validators::stock),
            vigenciaHoras = s.vigenciaHoras.validar(Validators::vigenciaHoras),
            direccion = s.direccion.validar(Validators::direccion),
            comuna = s.comuna.validar(Validators::comunaRegion),
            errorImagen = if (s.imagen == null) "Agrega una foto del producto (cámara o galería)" else null
        )
        val campos = listOf(
            v.nombre, v.descripcion, v.categoria, v.precioOriginal, v.precioOferta,
            v.stock, v.vigenciaHoras, v.direccion, v.comuna
        )
        if (campos.any { it.error != null } || v.errorImagen != null) {
            _uiState.value = v.copy(intentosFallidos = s.intentosFallidos + 1, mensaje = "Revisa los campos marcados en rojo")
            return
        }
        _uiState.value = v.copy(publicando = true)
        viewModelScope.launch {
            // si no se usó el GPS ni el mapa, se usa el centro de la comuna como referencia
            val coordenada = v.ubicacionGps ?: Catalogos.comunas.getValue(v.comuna.valor)
            val resultado = productoRepository.publicar(
                NuevaPublicacion(
                    nombre = v.nombre.valor,
                    descripcion = v.descripcion.valor,
                    categoria = v.categoria.valor,
                    precioOriginal = v.precioOriginal.valor.toInt(),
                    precioOferta = v.precioOferta.valor.toInt(),
                    stock = v.stock.valor.toInt(),
                    vigenciaHoras = v.vigenciaHoras.valor.toInt(),
                    puntoRetiro = v.direccion.valor,
                    comuna = v.comuna.valor,
                    latitud = coordenada.latitud,
                    longitud = coordenada.longitud,
                    imagen = v.imagen!!
                )
            )
            resultado
                .onSuccess { _uiState.update { it.copy(publicando = false, publicado = true) } }
                .onFailure { e -> _uiState.update { it.copy(publicando = false, mensaje = e.message) } }
        }
    }
}

// ------------------------- Administrador -------------------------

data class AdminUiState(
    val cargando: Boolean = true,
    val publicaciones: List<Producto> = emptyList(),
    val proveedores: List<Usuario> = emptyList(),
    val preguntas: List<PreguntaPorModerar> = emptyList(),
    val mensaje: String? = null
)

/** El administrador valida proveedores, aprueba publicaciones y modera las preguntas. */
class AdminViewModel(
    private val productoRepository: ProductoRepository,
    private val tiendaRepository: TiendaRepository
) : ViewModel() {

    private val mensaje = MutableStateFlow<String?>(null)

    val uiState: StateFlow<AdminUiState> = combine(
        productoRepository.pendientes,
        tiendaRepository.proveedoresPendientes,
        productoRepository.preguntasPendientes,
        mensaje
    ) { publicaciones, proveedores, preguntas, m -> AdminUiState(false, publicaciones, proveedores, preguntas, m) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AdminUiState())

    init {
        // ofertas pendientes (ms-ofertas), y tiendas y preguntas pendientes (ms-usuarios)
        viewModelScope.launch {
            val resultados = listOf(
                productoRepository.sincronizar(),
                tiendaRepository.sincronizarPendientes(),
                productoRepository.sincronizarPreguntas()
            )
            mensaje.value = resultados.firstOrNull { it.isFailure }?.exceptionOrNull()?.message
        }
    }

    /** PATCH /api/preguntas/{id}/estado */
    fun aprobarPregunta(p: PreguntaPorModerar) = viewModelScope.launch {
        mensaje.value = productoRepository.moderarPregunta(p.pregunta.id, EstadoPublicacion.APROBADA)
            .fold({ "Pregunta publicada en \"${p.nombreProducto}\"" }, { it.message })
    }

    fun rechazarPregunta(p: PreguntaPorModerar) = viewModelScope.launch {
        mensaje.value = productoRepository.moderarPregunta(p.pregunta.id, EstadoPublicacion.RECHAZADA)
            .fold({ "Pregunta rechazada: no se mostrará en la publicación" }, { it.message })
    }

    /** PATCH /api/ofertas/{id}/estado */
    fun aprobarPublicacion(p: Producto) = viewModelScope.launch {
        mensaje.value = productoRepository.cambiarEstado(p.id, EstadoPublicacion.APROBADA)
            .fold({ "\"${p.nombre}\" ya está visible para los compradores" }, { it.message })
    }

    fun rechazarPublicacion(p: Producto) = viewModelScope.launch {
        mensaje.value = productoRepository.cambiarEstado(p.id, EstadoPublicacion.RECHAZADA)
            .fold({ "Publicación rechazada" }, { it.message })
    }

    /** PATCH /api/usuarios/{id}/aprobar */
    fun aprobarProveedor(u: Usuario) = viewModelScope.launch {
        mensaje.value = tiendaRepository.aprobarProveedor(u.id)
            .fold({ "${u.nombreComercial ?: u.nombre} puede publicar ofertas" }, { it.message })
    }

    /** DELETE /api/usuarios/{id} */
    fun rechazarProveedor(u: Usuario) = viewModelScope.launch {
        mensaje.value = tiendaRepository.rechazarProveedor(u.id)
            .fold({ "Solicitud de proveedor rechazada" }, { it.message })
    }

    fun mensajeMostrado() {
        mensaje.value = null
    }
}

/** Ayuda a la UI a mostrar la etiqueta de estado. */
fun Producto.etiquetaEstado(): String = when {
    estado != EstadoPublicacion.APROBADA -> estado.etiqueta
    !estaVigente() -> if (stock <= 0) "Agotado" else "Expirada"
    else -> "Activa"
}
