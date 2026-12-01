package cl.costostock.app.viewmodel

import cl.costostock.app.model.EstadoVoucher
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.costostock.app.data.repository.AuthRepository
import cl.costostock.app.data.repository.CompraRepository
import cl.costostock.app.data.repository.TiendaRepository
import cl.costostock.app.domain.validation.Validators
import cl.costostock.app.model.Compra
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class VoucherUiState(
    val cargando: Boolean = true,
    val compra: Compra? = null,
    val nombresTiendas: Map<Long, String> = emptyMap(),
    val calificaciones: Map<Long, Int> = emptyMap(),
    val mensaje: String? = null,
    val procesando: Boolean = false,
    val anulado: Boolean = false
) {
    val puedeModificarse: Boolean get() = compra?.estado == EstadoVoucher.EMITIDO

    /** Tiendas involucradas en la compra, para calificarlas una por una. */
    val tiendasDeLaCompra: List<Long> get() = compra?.items?.map { it.proveedorId }?.distinct().orEmpty()
}

/** Muestra el voucher digital de retiro y permite calificar a cada tienda con estrellas. */
class VoucherViewModel(
    savedStateHandle: SavedStateHandle,
    private val compraRepository: CompraRepository,
    private val tiendaRepository: TiendaRepository
) : ViewModel() {
    private val compraId: Long = checkNotNull(savedStateHandle["compraId"])
    private val mensaje = MutableStateFlow<String?>(null)
    private val procesando = MutableStateFlow(false)
    private val anulado = MutableStateFlow(false)

    val uiState: StateFlow<VoucherUiState> = combine(
        compraRepository.compra(compraId),
        tiendaRepository.tiendas,
        tiendaRepository.calificacionesDeCompra(compraId),
        mensaje
    ) { compra, tiendas, calificaciones, m ->
        VoucherUiState(
            cargando = false,
            compra = compra,
            nombresTiendas = tiendas.associate { it.id to it.nombre },
            calificaciones = calificaciones,
            mensaje = m
        )
    }.combine(procesando) { s, p -> s.copy(procesando = p) }
        .combine(anulado) { s, a -> s.copy(anulado = a) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VoucherUiState())

    /** PATCH /api/vouchers/{codigo}/estado: pasa a RETIRADO. */
    fun marcarRetirado() {
        val codigo = uiState.value.compra?.codigoVoucher ?: return
        procesando.value = true
        viewModelScope.launch {
            mensaje.value = compraRepository.marcarRetirado(codigo)
                .fold({ "Retiro confirmado. ¡Gracias por evitar desperdicio! 🌱" }, { it.message })
            procesando.value = false
        }
    }

    /** DELETE /api/vouchers/{codigo}: anula la compra y el stock vuelve a la oferta. */
    fun anular() {
        val codigo = uiState.value.compra?.codigoVoucher ?: return
        procesando.value = true
        viewModelScope.launch {
            compraRepository.anular(codigo)
                .onSuccess { anulado.value = true }
                .onFailure { mensaje.value = it.message }
            procesando.value = false
        }
    }

    /** POST /api/resenas: ms-usuarios comprueba con ms-vouchers que la compra sea tuya y esté retirada. */
    fun calificar(proveedorId: Long, estrellas: Int) {
        val codigo = uiState.value.compra?.codigoVoucher ?: return
        if (!Validators.calificacion(estrellas).esValido) return
        viewModelScope.launch {
            mensaje.value = tiendaRepository.calificar(codigo, proveedorId, estrellas)
                .fold({ "¡Gracias! Tu calificación ayuda a otros compradores" }, { it.message })
        }
    }

    fun mensajeMostrado() {
        mensaje.value = null
    }
}

data class ComprasUiState(
    val cargando: Boolean = true,
    val compras: List<Compra> = emptyList()
) {
    val co2Total: Double get() = compras.sumOf { it.co2TotalKg }
    val totalGastado: Int get() = compras.sumOf { it.total }
    val unidades: Int get() = compras.sumOf { c -> c.items.sumOf { it.cantidad } }
}

/** Historial de compras e impacto ambiental acumulado del comprador. */
@OptIn(ExperimentalCoroutinesApi::class)
class ComprasViewModel(
    private val compraRepository: CompraRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    init {
        // GET /api/vouchers: actualiza los vouchers guardados en Room
        viewModelScope.launch {
            authRepository.usuarioActual.first()?.let { compraRepository.sincronizarVouchers(it.id) }
        }
    }

    val uiState: StateFlow<ComprasUiState> = authRepository.usuarioActual
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else compraRepository.compras(u.id) }
        .map { ComprasUiState(cargando = false, compras = it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ComprasUiState())
}
