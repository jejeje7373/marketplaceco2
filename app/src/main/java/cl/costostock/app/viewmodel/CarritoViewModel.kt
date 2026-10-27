package cl.costostock.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.costostock.app.data.repository.AuthRepository
import cl.costostock.app.data.repository.CompraRepository
import cl.costostock.app.model.ItemCarrito
import cl.costostock.app.nativo.NotificacionHelper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CarritoUiState(
    val cargando: Boolean = true,
    val items: List<ItemCarrito> = emptyList()
) {
    val total: Int get() = items.sumOf { it.subtotal }
    val ahorro: Int get() = items.sumOf { (it.producto.precioOriginal - it.producto.precioOferta) * it.cantidad }
    val co2Total: Double get() = items.sumOf { it.co2Kg }
    val hayExpirados: Boolean get() = items.any { !it.producto.estaVigente() }
}

@OptIn(ExperimentalCoroutinesApi::class)
class CarritoViewModel(
    private val compraRepository: CompraRepository,
    authRepository: AuthRepository,
    private val notificaciones: NotificacionHelper
) : ViewModel() {

    val uiState: StateFlow<CarritoUiState> = authRepository.usuarioActual
        .flatMapLatest { usuario ->
            if (usuario == null) flowOf(emptyList()) else compraRepository.carrito(usuario.id)
        }
        .map { CarritoUiState(cargando = false, items = it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CarritoUiState())

    init {
        // Alerta de vencimiento: avisa si alguna oferta del carrito vence en menos de 1 hora
        viewModelScope.launch {
            val items = uiState.first { !it.cargando }.items
            val ahora = System.currentTimeMillis()
            items.filter { it.producto.vigenciaHasta - ahora in 1..3_600_000 }.forEach {
                val minutos = (it.producto.vigenciaHasta - ahora) / 60_000
                notificaciones.notificarOfertaPorVencer(it.producto.id, it.producto.nombre, minutos)
            }
        }
    }

    fun cambiarCantidad(item: ItemCarrito, delta: Int) {
        val nueva = (item.cantidad + delta).coerceAtMost(item.producto.stock)
        viewModelScope.launch { compraRepository.cambiarCantidad(item.id, nueva) }
    }

    fun quitar(item: ItemCarrito) {
        viewModelScope.launch { compraRepository.quitar(item.id) }
    }
}
