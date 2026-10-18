package cl.costostock.app.viewmodel

import androidx.lifecycle.ViewModel
import cl.costostock.app.model.MockData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class HomeViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        val productos = MockData.productos
        val categorias = MockData.categorias
        val comunas = MockData.comunas
        val destacados = MockData.destacados

        _uiState.update { currentState ->
            currentState.copy(
                productos = productos,
                productosFiltrados = productos,
                destacados = destacados,
                categorias = categorias,
                comunas = comunas
            )
        }
    }

    fun onBusquedaChange(query: String) {
        _uiState.update { it.copy(busqueda = query) }
    }

    fun onCategoriaChange(categoria: String) {
        _uiState.update { it.copy(categoriaSeleccionada = categoria) }
    }

    fun onComunaChange(comuna: String) {
        _uiState.update { it.copy(comunaSeleccionada = comuna) }
    }

    fun onFiltrar() {
        _uiState.update { state ->
            var filtrados = state.productos

            if (state.busqueda.isNotBlank()) {
                filtrados = filtrados.filter { producto ->
                    producto.nombre.contains(state.busqueda, ignoreCase = true)
                }
            }

            if (state.categoriaSeleccionada != "Todas las categorías") {
                filtrados = filtrados.filter { producto ->
                    producto.categoria == state.categoriaSeleccionada
                }
            }

            if (state.comunaSeleccionada != "Todas las comunas") {
                filtrados = filtrados.filter { producto ->
                    producto.comuna == state.comunaSeleccionada
                }
            }

            state.copy(productosFiltrados = filtrados)
        }
    }

    fun onLimpiarFiltros() {
        _uiState.update { state ->
            state.copy(
                busqueda = "",
                categoriaSeleccionada = "Todas las categorías",
                comunaSeleccionada = "Todas las comunas",
                productosFiltrados = state.productos
            )
        }
    }

    fun agregarAlCarrito() {
        _uiState.update { it.copy(cantidadCarrito = it.cantidadCarrito + 1) }
    }
}
