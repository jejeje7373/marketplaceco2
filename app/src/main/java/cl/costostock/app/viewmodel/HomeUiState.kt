package cl.costostock.app.viewmodel

import cl.costostock.app.model.Categoria
import cl.costostock.app.model.Producto
import cl.costostock.app.model.ProductoDestacado

data class HomeUiState(
    val isLoading: Boolean = false,
    val productos: List<Producto> = emptyList(),
    val productosFiltrados: List<Producto> = emptyList(),
    val destacados: List<ProductoDestacado> = emptyList(),
    val categorias: List<Categoria> = emptyList(),
    val comunas: List<String> = emptyList(),
    val busqueda: String = "",
    val categoriaSeleccionada: String = "Todas las categorías",
    val comunaSeleccionada: String = "Todas las comunas",
    val filtroDistancia: String = "Sin filtro de distancia",
    val cantidadCarrito: Int = 0,
    val error: String? = null
)
