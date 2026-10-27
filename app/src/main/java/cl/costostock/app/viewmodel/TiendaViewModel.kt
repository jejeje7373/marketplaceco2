package cl.costostock.app.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.costostock.app.data.repository.ProductoRepository
import cl.costostock.app.data.repository.TiendaRepository
import cl.costostock.app.domain.Geo
import cl.costostock.app.model.EstadoPublicacion
import cl.costostock.app.model.Producto
import cl.costostock.app.model.Tienda
import cl.costostock.app.nativo.UbicacionHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class TiendaUiState(
    val cargando: Boolean = true,
    val tienda: Tienda? = null,
    val productos: List<Producto> = emptyList(),
    val distribucion: Map<Int, Int> = emptyMap(),
    val distanciaKm: Double? = null,
    val categoria: String? = null      // null = todo el catálogo
) {
    val categorias: List<String> get() = productos.map { it.categoria }.distinct().sorted()

    /** Catálogo agrupado por categoría, como las secciones de un menú. */
    val secciones: Map<String, List<Producto>>
        get() = productos
            .filter { categoria == null || it.categoria == categoria }
            .groupBy { it.categoria }
            .toSortedMap()

    val mayorDescuento: Int get() = productos.maxOfOrNull { it.descuentoPorcentaje } ?: 0
}

/** Perfil público de una tienda: estrellas, ventas, CO2 evitado y catálogo con precios. */
class TiendaViewModel(
    savedStateHandle: SavedStateHandle,
    tiendaRepository: TiendaRepository,
    productoRepository: ProductoRepository,
    ubicacionHelper: UbicacionHelper
) : ViewModel() {

    private val proveedorId: Long = checkNotNull(savedStateHandle["proveedorId"])
    private val categoria = MutableStateFlow<String?>(null)

    val uiState: StateFlow<TiendaUiState> = combine(
        tiendaRepository.tienda(proveedorId),
        productoRepository.deProveedor(proveedorId),
        tiendaRepository.distribucionEstrellas(proveedorId),
        categoria
    ) { tienda, productos, distribucion, cat ->
        val ahora = System.currentTimeMillis()
        TiendaUiState(
            cargando = false,
            tienda = tienda,
            // el público solo ve ofertas aprobadas y vigentes
            productos = productos
                .filter { it.estado == EstadoPublicacion.APROBADA && it.estaVigente(ahora) }
                .sortedBy { it.vigenciaHasta },
            distribucion = distribucion,
            distanciaKm = tienda?.let { t -> ubicacionHelper.ultimaUbicacion?.let { Geo.distanciaKm(it, t.ubicacion) } },
            categoria = cat
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TiendaUiState())

    fun seleccionarCategoria(valor: String?) {
        categoria.value = if (categoria.value == valor) null else valor
    }
}
