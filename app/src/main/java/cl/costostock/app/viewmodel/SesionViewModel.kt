package cl.costostock.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.costostock.app.data.repository.AuthRepository
import cl.costostock.app.data.repository.CompraRepository
import cl.costostock.app.model.Usuario
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface EstadoSesion {
    data object Cargando : EstadoSesion
    data object SinSesion : EstadoSesion
    data class Activa(val usuario: Usuario) : EstadoSesion
}

/** Estado global: quién está conectado y cuántos productos tiene en el carrito. */
class SesionViewModel(
    private val authRepository: AuthRepository,
    compraRepository: CompraRepository
) : ViewModel() {

    val estado: StateFlow<EstadoSesion> = authRepository.usuarioActual
        .map { usuario -> if (usuario == null) EstadoSesion.SinSesion else EstadoSesion.Activa(usuario) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, EstadoSesion.Cargando)

    @OptIn(ExperimentalCoroutinesApi::class)
    val cantidadCarrito: StateFlow<Int> = authRepository.usuarioActual
        .flatMapLatest { usuario ->
            if (usuario == null) flowOf(0) else compraRepository.cantidadEnCarrito(usuario.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    init {
        // al abrir la app se renueva el token; si ya venció, se vuelve al login
        viewModelScope.launch { authRepository.renovarSesion() }
    }

    fun cerrarSesion() {
        viewModelScope.launch { authRepository.cerrarSesion() }
    }
}
