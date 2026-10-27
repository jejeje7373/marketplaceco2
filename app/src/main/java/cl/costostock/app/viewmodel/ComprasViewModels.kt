package cl.costostock.app.viewmodel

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
    val mensaje: String? = null
) {
    /** Tiendas involucradas en la compra, para calificarlas una por una. */
    val tiendasDeLaCompra: List<Long> get() = compra?.items?.map { it.proveedorId }?.distinct().orEmpty()
}

/** Muestra el voucher digital de retiro y permite calificar a cada tienda con estrellas. */
class VoucherViewModel(
    savedStateHandle: SavedStateHandle,
    compraRepository: CompraRepository,
    private val tiendaRepository: TiendaRepository,
    private val authRepository: AuthRepository
) : ViewModel() {
    private val compraId: Long = checkNotNull(savedStateHandle["compraId"])
    private val mensaje = MutableStateFlow<String?>(null)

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
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VoucherUiState())

    fun calificar(proveedorId: Long, estrellas: Int) {
        if (!Validators.calificacion(estrellas).esValido) return
        viewModelScope.launch {
            val usuario = authRepository.usuarioActual.first() ?: return@launch
            tiendaRepository.calificar(compraId, proveedorId, usuario.id, estrellas)
            mensaje.value = "¡Gracias! Tu calificación ayuda a otros compradores"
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
    compraRepository: CompraRepository,
    authRepository: AuthRepository
) : ViewModel() {
    val uiState: StateFlow<ComprasUiState> = authRepository.usuarioActual
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else compraRepository.compras(u.id) }
        .map { ComprasUiState(cargando = false, compras = it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ComprasUiState())
}
