package cl.costostock.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.costostock.app.data.repository.ProductoRepository
import cl.costostock.app.data.repository.TiendaRepository
import cl.costostock.app.domain.Geo
import cl.costostock.app.domain.RegionValparaiso
import cl.costostock.app.model.Catalogos
import cl.costostock.app.model.Coordenada
import cl.costostock.app.model.Producto
import cl.costostock.app.model.Tienda
import cl.costostock.app.nativo.UbicacionHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FiltrosHome(
    val busqueda: String = "",
    val categoria: String = Catalogos.TODAS_CATEGORIAS,
    // con ubicación disponible, lo más cercano aparece primero
    val ordenarPorCercania: Boolean = true,
    val radioKm: Double = 20.0 // rango de zona de búsqueda (0-50 km)
) {
    val activos: Boolean
        get() = busqueda.isNotBlank() || categoria != Catalogos.TODAS_CATEGORIAS || radioKm != 20.0
}

data class ProductoConDistancia(val producto: Producto, val distanciaKm: Double?)

data class TiendaConDistancia(val tienda: Tienda, val distanciaKm: Double?, val ofertasActivas: Int)

data class HomeUiState(
    val cargando: Boolean = true,
    val productos: List<ProductoConDistancia> = emptyList(),
    val tiendas: List<TiendaConDistancia> = emptyList(),
    val tiendaSeleccionadaId: Long? = null,
    val filtros: FiltrosHome = FiltrosHome(),
    val categorias: List<String> = listOf(Catalogos.TODAS_CATEGORIAS) + Catalogos.categorias,
    val ubicacion: Coordenada? = null,
    val ubicando: Boolean = false,
    val mensaje: String? = null
) {
    val ordenandoPorCercania: Boolean get() = filtros.ordenarPorCercania && ubicacion != null
    val ubicacionEnRegion: Boolean get() = ubicacion?.let(RegionValparaiso::contiene) == true
    val tiendaSeleccionada: TiendaConDistancia?
        get() = tiendas.firstOrNull { it.tienda.id == tiendaSeleccionadaId }
}

private data class EstadoUbicacion(
    val ubicacion: Coordenada? = null,
    val ubicando: Boolean = false,
    val mensaje: String? = null
)

/**
 * Inicio del comprador: mapa de tiendas y ofertas, solo de la Región de Valparaíso.
 * Si el usuario comparte su ubicación, las tiendas y ofertas más cercanas aparecen primero.
 */
class HomeViewModel(
    productoRepository: ProductoRepository,
    tiendaRepository: TiendaRepository,
    private val ubicacionHelper: UbicacionHelper
) : ViewModel() {

    private val filtros = MutableStateFlow(FiltrosHome())
    private val ubicacion = MutableStateFlow(EstadoUbicacion(ubicacion = ubicacionHelper.ultimaUbicacion))
    private val tiendaSeleccionada = MutableStateFlow<Long?>(null)
    private var ubicacionSolicitada = false

    val uiState: StateFlow<HomeUiState> = combine(
        productoRepository.aprobados,
        tiendaRepository.tiendas,
        filtros,
        ubicacion,
        tiendaSeleccionada
    ) { productos, tiendas, f, u, seleccion ->
        val ahora = System.currentTimeMillis()
        fun distancia(c: Coordenada) = u.ubicacion?.let { Geo.distanciaKm(it, c) }

        // Alcance del proyecto: solo ofertas vigentes dentro de la V Región
        val vigentes = productos.filter {
            it.estaVigente(ahora) && Catalogos.esComunaDeLaRegion(it.comuna) &&
                RegionValparaiso.contiene(Coordenada(it.latitud, it.longitud))
        }
        val porCercania = f.ordenarPorCercania && u.ubicacion != null

        val conDistancia = vigentes
            .filter { f.busqueda.isBlank() || it.nombre.contains(f.busqueda.trim(), ignoreCase = true) }
            .filter { f.categoria == Catalogos.TODAS_CATEGORIAS || it.categoria == f.categoria }
            .map { ProductoConDistancia(it, distancia(Coordenada(it.latitud, it.longitud))) }

        // Las ofertas solo aparecen en donde esté cerca la persona (según el radio de 0-50 km definido por el usuario)
        val filtradosCercanos = if (u.ubicacion != null) {
            conDistancia.filter { it.distanciaKm != null && it.distanciaKm <= f.radioKm }
        } else {
            emptyList()
        }

        val filtrados = if (porCercania) filtradosCercanos.sortedBy { it.distanciaKm } else filtradosCercanos

        val tiendasRegion = tiendas
            .filter { RegionValparaiso.contiene(it.ubicacion) }
            .map { t -> TiendaConDistancia(t, distancia(t.ubicacion), vigentes.count { it.proveedorId == t.id }) }
            .let { lista ->
                if (u.ubicacion != null) {
                    lista.filter { it.distanciaKm == null || it.distanciaKm <= f.radioKm }
                } else {
                    lista
                }
            }
            .let { lista ->
                if (porCercania) lista.sortedBy { it.distanciaKm }
                else lista.sortedByDescending { it.tienda.calificacion ?: 0.0 }
            }

        HomeUiState(
            cargando = false,
            productos = filtrados,
            tiendas = tiendasRegion,
            tiendaSeleccionadaId = seleccion,
            filtros = f,
            ubicacion = u.ubicacion,
            ubicando = u.ubicando,
            mensaje = u.mensaje
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun onBusquedaChange(v: String) = filtros.update { it.copy(busqueda = v) }
    fun onCategoriaChange(v: String) = filtros.update { it.copy(categoria = v) }
    fun onRadioKmChange(km: Double) = filtros.update { it.copy(radioKm = km) }
    fun limpiarFiltros() = filtros.update { FiltrosHome(ordenarPorCercania = it.ordenarPorCercania, radioKm = it.radioKm) }
    fun mensajeMostrado() = ubicacion.update { it.copy(mensaje = null) }

    fun seleccionarTienda(id: Long?) {
        tiendaSeleccionada.value = id
    }

    /** La ubicación se pide automáticamente una sola vez al entrar al inicio. */
    fun debeSolicitarUbicacion(): Boolean {
        if (ubicacionSolicitada || ubicacion.value.ubicacion != null) return false
        ubicacionSolicitada = true
        return true
    }

    /** Con ubicación disponible activa o desactiva el orden por cercanía. */
    fun alternarCercania() = filtros.update { it.copy(ordenarPorCercania = !it.ordenarPorCercania) }

    /** Se llama después de que el usuario responde al diálogo de permiso de ubicación. */
    fun onPermisoUbicacion(concedido: Boolean) {
        if (!concedido) {
            ubicacion.update {
                it.copy(mensaje = "Activa la ubicación para ver primero las tiendas más cercanas")
            }
            return
        }
        ubicacion.update { it.copy(ubicando = true) }
        viewModelScope.launch {
            val coordenada = ubicacionHelper.obtenerUbicacion()
            ubicacion.update {
                when {
                    coordenada == null -> it.copy(
                        ubicando = false,
                        mensaje = "No pudimos obtener tu ubicación. Revisa que el GPS esté activado."
                    )
                    !RegionValparaiso.contiene(coordenada) -> EstadoUbicacion(
                        ubicacion = coordenada,
                        mensaje = "Estás fuera de la ${RegionValparaiso.NOMBRE}. Costo Stock opera solo en la V Región."
                    )
                    else -> EstadoUbicacion(
                        ubicacion = coordenada,
                        mensaje = "Mostrando primero las tiendas más cercanas a ti"
                    )
                }
            }
            if (coordenada != null) filtros.update { it.copy(ordenarPorCercania = true) }
        }
    }
}
