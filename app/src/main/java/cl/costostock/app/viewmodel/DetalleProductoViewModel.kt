package cl.costostock.app.viewmodel

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filterNotNull
import cl.costostock.app.domain.clima.InterpreteClima
import cl.costostock.app.domain.clima.Clima
import cl.costostock.app.data.repository.ClimaRepository
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.costostock.app.data.repository.AuthRepository
import cl.costostock.app.data.repository.CompraRepository
import cl.costostock.app.data.repository.ProductoRepository
import cl.costostock.app.data.repository.TiendaRepository
import cl.costostock.app.domain.co2.Co2Calculator
import cl.costostock.app.domain.validation.CampoForm
import cl.costostock.app.domain.validation.Validators
import cl.costostock.app.model.EstadoPublicacion
import cl.costostock.app.model.Pregunta
import cl.costostock.app.model.Producto
import cl.costostock.app.model.Rol
import cl.costostock.app.model.Tienda
import cl.costostock.app.model.Usuario
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FormDetalle(
    val cantidad: Int = 1,
    val errorCantidad: String? = null,
    val pregunta: CampoForm = CampoForm(),
    val respondiendoId: Long? = null,
    val respuesta: CampoForm = CampoForm(),
    val enviando: Boolean = false,
    val agregados: Int = 0,             // dispara la animación de "agregado al carrito"
    val intentosFallidos: Int = 0,
    val mensaje: String? = null
)

data class DetalleUiState(
    val cargando: Boolean = true,
    val producto: Producto? = null,
    val tienda: Tienda? = null,
    val usuario: Usuario? = null,
    val preguntas: List<Pregunta> = emptyList(),
    val form: FormDetalle = FormDetalle(),
    val clima: EstadoClima = EstadoClima.Cargando
) {
    val esComprador: Boolean get() = usuario?.rol == Rol.COMPRADOR
    val esDueno: Boolean get() = usuario != null && producto?.proveedorId == usuario.id
    val preguntasRealizadas: Int
        get() = preguntas.count { it.usuarioId == usuario?.id && it.estado != EstadoPublicacion.RECHAZADA }
    val preguntasDisponibles: Int get() = (Validators.MAX_PREGUNTAS_POR_PRODUCTO - preguntasRealizadas).coerceAtLeast(0)
    val co2Seleccion: Double
        get() = producto?.let { Co2Calculator.co2Evitado(it.co2PorUnidadKg, form.cantidad) } ?: 0.0
    val kmAutoEquivalentes: Int get() = Co2Calculator.kmEnAutoEquivalentes(co2Seleccion)
}

/** Clima del punto de retiro (API externa Open-Meteo). */
sealed interface EstadoClima {
    data object Cargando : EstadoClima
    data class Listo(val clima: Clima, val recomendacion: String) : EstadoClima
    data class Error(val mensaje: String) : EstadoClima
}

@OptIn(ExperimentalCoroutinesApi::class)
class DetalleProductoViewModel(
    savedStateHandle: SavedStateHandle,
    private val productoRepository: ProductoRepository,
    private val compraRepository: CompraRepository,
    private val authRepository: AuthRepository,
    private val tiendaRepository: TiendaRepository,
    private val climaRepository: ClimaRepository
) : ViewModel() {

    private val productoId: Long = checkNotNull(savedStateHandle["productoId"])
    private val form = MutableStateFlow(FormDetalle())
    private val clima = MutableStateFlow<EstadoClima>(EstadoClima.Cargando)

    private val producto = productoRepository.producto(productoId)

    /** Datos públicos de la tienda que vende el producto (estrellas y ventas). */
    private val tienda: Flow<Tienda?> = producto
        .map { it?.proveedorId }
        .distinctUntilChanged()
        .flatMapLatest { id -> if (id == null) flowOf(null) else tiendaRepository.tienda(id) }

    /** Se ven las preguntas aprobadas y las propias que siguen en revisión. */
    private val preguntas: Flow<List<Pregunta>> = authRepository.usuarioActual
        .flatMapLatest { u -> productoRepository.preguntas(productoId, u?.id ?: -1) }

    val uiState: StateFlow<DetalleUiState> = combine(
        producto, tienda, preguntas, authRepository.usuarioActual, form
    ) { producto, tienda, preguntas, usuario, f ->
        DetalleUiState(
            cargando = false, producto = producto, tienda = tienda,
            usuario = usuario, preguntas = preguntas, form = f
        )
    }.combine(clima) { estado, c -> estado.copy(clima = c) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetalleUiState())

    init {
        // el clima se consulta una vez, cuando se conoce la ubicación del producto
        viewModelScope.launch {
            val p = producto.filterNotNull().first()
            cargarClima(p)
        }
        // trae de ms-usuarios las preguntas y respuestas nuevas
        viewModelScope.launch { productoRepository.sincronizarPreguntas() }
    }

    /** Consulta la API externa con las coordenadas del punto de retiro. */
    fun cargarClima(p: Producto) {
        clima.value = EstadoClima.Cargando
        viewModelScope.launch {
            clima.value = climaRepository.climaActual(p.latitud, p.longitud).fold(
                onSuccess = { EstadoClima.Listo(it, InterpreteClima.recomendacion(it, p.categoria)) },
                onFailure = { EstadoClima.Error("No se pudo obtener el clima del punto de retiro") }
            )
        }
    }

    fun cambiarCantidad(delta: Int) {
        val stock = uiState.value.producto?.stock ?: return
        form.update {
            val nueva = (it.cantidad + delta).coerceIn(1, stock.coerceAtLeast(1))
            it.copy(cantidad = nueva, errorCantidad = Validators.cantidad(nueva, stock).error)
        }
    }

    fun agregarAlCarrito() {
        val estado = uiState.value
        val producto = estado.producto ?: return
        val usuario = estado.usuario ?: return
        val validacion = Validators.cantidad(estado.form.cantidad, producto.stock)
        when {
            !producto.estaVigente() -> form.update { it.copy(mensaje = "Esta oferta ya no está disponible") }
            !validacion.esValido -> form.update {
                it.copy(errorCantidad = validacion.error, intentosFallidos = it.intentosFallidos + 1)
            }
            else -> viewModelScope.launch {
                compraRepository.agregarAlCarrito(usuario.id, producto.id, estado.form.cantidad)
                    .onSuccess {
                        form.update {
                            it.copy(
                                agregados = it.agregados + 1,
                                cantidad = 1,
                                mensaje = "Agregado al carrito 🛒"
                            )
                        }
                    }
                    .onFailure { e -> form.update { it.copy(mensaje = e.message) } }
            }
        }
    }

    fun onPreguntaChange(v: String) {
        val realizadas = uiState.value.preguntasRealizadas
        form.update { it.copy(pregunta = it.pregunta.conValor(v) { t -> Validators.pregunta(t, realizadas) }) }
    }

    fun enviarPregunta() {
        val estado = uiState.value
        val usuario = estado.usuario ?: return
        viewModelScope.launch {
            // se consulta la base de datos para aplicar la regla aunque la UI esté desactualizada
            val realizadas = productoRepository.preguntasDeUsuario(productoId, usuario.id)
            val pregunta = form.value.pregunta.validar { Validators.pregunta(it, realizadas) }
            if (pregunta.error != null) {
                form.update { it.copy(pregunta = pregunta, intentosFallidos = it.intentosFallidos + 1) }
                return@launch
            }
            form.update { it.copy(enviando = true) }
            productoRepository.preguntar(productoId, pregunta.valor)
                .onSuccess {
                    form.update {
                        it.copy(
                            enviando = false, pregunta = CampoForm(),
                            mensaje = "Pregunta enviada. Se publicará cuando un administrador la apruebe"
                        )
                    }
                }
                // si falla, se conserva el texto para volver a intentarlo
                .onFailure { e -> form.update { it.copy(enviando = false, mensaje = e.message) } }
        }
    }

    fun empezarRespuesta(preguntaId: Long) =
        form.update { it.copy(respondiendoId = preguntaId, respuesta = CampoForm()) }

    fun onRespuestaChange(v: String) =
        form.update { it.copy(respuesta = it.respuesta.conValor(v, Validators::respuesta)) }

    fun enviarRespuesta() {
        val id = form.value.respondiendoId ?: return
        val respuesta = form.value.respuesta.validar(Validators::respuesta)
        if (respuesta.error != null) {
            form.update { it.copy(respuesta = respuesta, intentosFallidos = it.intentosFallidos + 1) }
            return
        }
        viewModelScope.launch {
            productoRepository.responder(id, respuesta.valor)
                .onSuccess {
                    form.update {
                        it.copy(respondiendoId = null, respuesta = CampoForm(), mensaje = "Respuesta publicada")
                    }
                }
                .onFailure { e -> form.update { it.copy(mensaje = e.message) } }
        }
    }

    fun mensajeMostrado() = form.update { it.copy(mensaje = null) }
}
