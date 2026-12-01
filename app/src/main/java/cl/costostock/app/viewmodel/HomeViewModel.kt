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
import kotlinx.coroutines.async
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
    val mensaje: String? = null,
    // estado de la conexión con el microservicio ms-ofertas
    val sincronizando: Boolean = false,
    val sinConexion: Boolean = false
) {
    val ordenandoPorCercania: Boolean get() = filtros.ordenarPorCercania && ubicacionEnRegion
    val ubicacionEnRegion: Boolean get() = ubicacion?.let(RegionValparaiso::contiene) == true
    val tiendaSeleccionada: TiendaConDistancia?
        get() = tiendas.firstOrNull { it.tienda.id == tiendaSeleccionadaId }
}

private data class EstadoUbicacion(
    val ubicacion: Coordenada? = null,
    val ubicando: Boolean = false,
    val mensaje: String? = null
)

/** Resultado de la última sincronización con los microservicios. */
private data class EstadoSincronizacion(
    val cargando: Boolean = false,
    val sinConexion: Boolean = false,
    val mensaje: String? = null
)

/**
 * Inicio del comprador: mapa de tiendas y ofertas, solo de la Región de Valparaíso.
 * Si el usuario comparte su ubicación, las tiendas y ofertas más cercanas aparecen primero.
 */
class HomeViewModel(
    private val productoRepository: ProductoRepository,
    private val tiendaRepository: TiendaRepository,
    private val ubicacionHelper: UbicacionHelper
) : ViewModel() {

    private val filtros = MutableStateFlow(FiltrosHome())
    private val ubicacion = MutableStateFlow(EstadoUbicacion(ubicacion = ubicacionHelper.ultimaUbicacion))
    private val tiendaSeleccionada = MutableStateFlow<Long?>(null)
    private var ubicacionSolicitada = false
    private val sincronizacion = MutableStateFlow(EstadoSincronizacion())

    init {
        sincronizar()
    }

    /**
     * Descarga las ofertas (ms-ofertas) y las tiendas con sus calificaciones (ms-usuarios) a la vez.
     * Si algo falla, se sigue mostrando lo que está guardado en Room.
     */
    fun sincronizar() {
        if (sincronizacion.value.cargando) return
        sincronizacion.update { it.copy(cargando = true) }
        viewModelScope.launch {
            val tiendas = async { tiendaRepository.sincronizar() }
            val ofertas = productoRepository.sincronizar()
            val tiendasActualizadas = tiendas.await().isSuccess
            sincronizacion.value = ofertas.fold(
                onSuccess = {
                    EstadoSincronizacion(
                        mensaje = if (tiendasActualizadas) null
                        else "No se pudieron actualizar las tiendas: se muestran las guardadas en el teléfono"
                    )
                },
                onFailure = {
                    EstadoSincronizacion(
                        sinConexion = true,
                        mensaje = "Sin conexión con el servidor: se muestran las ofertas guardadas en el teléfono"
                    )
                }
            )
        }
    }

    private val baseData = combine(
        productoRepository.aprobados,
        tiendaRepository.tiendas,
        filtros,
        ubicacion
    ) { productos, tiendas, f, u ->
        val ahora = System.currentTimeMillis()
        // Sin GPS, o con el GPS fuera de la región, no se calculan distancias ni se filtra por radio
        val ubicacionUtil = u.ubicacion?.takeIf(RegionValparaiso::contiene)
        fun distancia(c: Coordenada) = ubicacionUtil?.let { Geo.distanciaKm(it, c) }

        // Alcance del proyecto: solo ofertas vigentes dentro de la V Región
        val vigentes = productos.filter {
            it.estaVigente(ahora) && Catalogos.esComunaDeLaRegion(it.comuna) &&
                RegionValparaiso.contiene(Coordenada(it.latitud, it.longitud))
        }
        val porCercania = f.ordenarPorCercania && ubicacionUtil != null

        val conDistancia = vigentes
            .filter { f.busqueda.isBlank() || it.nombre.contains(f.busqueda.trim(), ignoreCase = true) }
            .filter { f.categoria == Catalogos.TODAS_CATEGORIAS || it.categoria == f.categoria }
            .map { ProductoConDistancia(it, distancia(Coordenada(it.latitud, it.longitud))) }

        // Con ubicación en la región se aplica el radio elegido (0-50 km); si no, se muestran todas
        val filtradosCercanos = if (ubicacionUtil != null) {
            conDistancia.filter { it.distanciaKm != null && it.distanciaKm <= f.radioKm }
        } else {
            conDistancia
        }

        val filtrados = if (porCercania) filtradosCercanos.sortedBy { it.distanciaKm } else filtradosCercanos

        val tiendasRegion = tiendas
            .filter { RegionValparaiso.contiene(it.ubicacion) }
            .map { t -> TiendaConDistancia(t, distancia(t.ubicacion), vigentes.count { it.proveedorId == t.id }) }
            .let { lista ->
                if (porCercania) lista.sortedBy { it.distanciaKm }
                else lista.sortedByDescending { it.tienda.calificacion ?: 0.0 }
            }

        HomeUiState(
            cargando = false,
            productos = filtrados,
            tiendas = tiendasRegion,
            tiendaSeleccionadaId = null,
            filtros = f,
            ubicacion = u.ubicacion,
            ubicando = u.ubicando,
            mensaje = u.mensaje
        )
    }

    val uiState: StateFlow<HomeUiState> = combine(
        baseData,
        tiendaSeleccionada,
        sincronizacion
    ) { base, seleccion, sync ->
        base.copy(
            tiendaSeleccionadaId = seleccion,
            sincronizando = sync.cargando,
            sinConexion = sync.sinConexion,
            mensaje = base.mensaje ?: sync.mensaje
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun onBusquedaChange(v: String) = filtros.update { it.copy(busqueda = v) }
    fun onCategoriaChange(v: String) = filtros.update { it.copy(categoria = v) }
    fun onRadioKmChange(km: Double) = filtros.update { it.copy(radioKm = km) }
    fun limpiarFiltros() = filtros.update { FiltrosHome(ordenarPorCercania = it.ordenarPorCercania, radioKm = it.radioKm) }
    fun mensajeMostrado() {
        ubicacion.update { it.copy(mensaje = null) }
        sincronizacion.update { it.copy(mensaje = null) }
    }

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
