package cl.costostock.app.view.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.core.content.ContextCompat
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.costostock.app.model.Rol
import cl.costostock.app.model.Usuario
import cl.costostock.app.navigation.Rutas
import cl.costostock.app.view.FiltrosBar
import cl.costostock.app.view.ProductoCard
import cl.costostock.app.view.SeccionTiendasCercanas
import cl.costostock.app.view.TopBarCostoStock
import cl.costostock.app.view.WhatsAppFab
import cl.costostock.app.view.components.EstadoVacio
import cl.costostock.app.view.theme.BackgroundLight
import cl.costostock.app.view.theme.PrimaryOrange
import cl.costostock.app.view.theme.TextSecondary
import cl.costostock.app.viewmodel.AppViewModelProvider
import cl.costostock.app.viewmodel.HomeViewModel

@Suppress("UNUSED_PARAMETER")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    usuario: Usuario?,
    cantidadCarrito: Int,
    onProducto: (Long) -> Unit,
    onTienda: (Long) -> Unit,
    onNavegar: (String) -> Unit,
    onCerrarSesion: () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val esComprador = usuario?.rol == Rol.COMPRADOR

    // Permiso de notificaciones (Android 13+) para avisar vouchers y ofertas por vencer
    val permisoNotificaciones = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    fun pedirNotificaciones() {
        if (esComprador && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            permisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Permiso de ubicación (recurso nativo): se usa para mostrar primero las tiendas cercanas.
    val permisoUbicacion = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { resultado ->
        viewModel.onPermisoUbicacion(concedido = resultado.values.any { it })
        pedirNotificaciones()
    }
    val permisosUbicacion = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
    fun tienePermisoUbicacion() = permisosUbicacion.any {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }
    fun solicitarUbicacion() {
        if (tienePermisoUbicacion()) viewModel.onPermisoUbicacion(true) else permisoUbicacion.launch(permisosUbicacion)
    }

    // Al entrar se pide la ubicación automáticamente (una sola vez por sesión)
    LaunchedEffect(Unit) {
        if (viewModel.debeSolicitarUbicacion()) {
            if (tienePermisoUbicacion()) {
                viewModel.onPermisoUbicacion(true)
                pedirNotificaciones()
            } else {
                permisoUbicacion.launch(permisosUbicacion)
            }
        } else {
            pedirNotificaciones()
        }
    }

    LaunchedEffect(estado.mensaje) {
        estado.mensaje?.let {
            snackbar.showSnackbar(it)
            viewModel.mensajeMostrado()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopBarCostoStock(
                busqueda = estado.filtros.busqueda,
                onBusquedaChange = viewModel::onBusquedaChange,
                cantidadCarrito = cantidadCarrito,
                mostrarCarrito = esComprador,
                onCarritoClick = { onNavegar(Rutas.CARRITO) },
                onPerfilClick = { onNavegar(Rutas.PERFIL) },
                onBuscarClick = { focusManager.clearFocus() }
            )
        },
        floatingActionButton = { WhatsAppFab() },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { paddingValues ->
        // Deslizar hacia abajo vuelve a pedir las ofertas al microservicio ms-ofertas
        PullToRefreshBox(
            isRefreshing = estado.sincronizando,
            onRefresh = viewModel::sincronizar,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(BackgroundLight)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 165.dp),
                contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 88.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Mapa interactivo de tiendas cercanas (V Región)
                item(span = { GridItemSpan(maxLineSpan) }, key = "mapa") {
                    SeccionTiendasCercanas(
                        estado = estado,
                        onSeleccionar = viewModel::seleccionarTienda,
                        onVerTienda = onTienda,
                        onMiUbicacion = { solicitarUbicacion() },
                        onRadioKmChange = viewModel::onRadioKmChange
                    )
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    FiltrosBar(
                        filtros = estado.filtros,
                        cercaniaActiva = estado.ordenandoPorCercania,
                        categorias = estado.categorias,
                        ubicando = estado.ubicando,
                        onCategoriaChange = viewModel::onCategoriaChange,
                        onOrdenarCercania = {
                            if (estado.ubicacionEnRegion) viewModel.alternarCercania() else solicitarUbicacion()
                        },
                        onLimpiarFiltros = viewModel::limpiarFiltros
                    )
                }
                if (estado.sinConexion) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "sin_conexion") {
                        AvisoSinConexion(onReintentar = viewModel::sincronizar)
                    }
                }
                if (!estado.cargando && !estado.ubicacionEnRegion) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "sin_ubicacion") {
                        AvisoSinUbicacion(
                            fueraDeLaRegion = estado.ubicacion != null,
                            onActivar = { solicitarUbicacion() }
                        )
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        "${estado.productos.size} ofertas disponibles en la V Región",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                when {
                    estado.cargando -> item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.height(200.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = PrimaryOrange)
                        }
                    }
                    estado.productos.isEmpty() -> item(span = { GridItemSpan(maxLineSpan) }) {
                        if (estado.ubicacionEnRegion) {
                            EstadoVacio(
                                icono = Icons.Filled.SearchOff,
                                titulo = "Sin ofertas cercanas",
                                mensaje = "No encontramos ofertas a menos de ${estado.filtros.radioKm.toInt()} km de tu ubicación actual. Prueba ampliando el radio en el mapa.",
                                textoAccion = "Ampliar radio a 50 km",
                                onAccion = { viewModel.onRadioKmChange(50.0) },
                                modifier = Modifier.height(320.dp)
                            )
                        } else {
                            EstadoVacio(
                                icono = Icons.Filled.SearchOff,
                                titulo = "Sin ofertas",
                                mensaje = "No hay ofertas vigentes con esos filtros. Desliza hacia abajo para actualizar.",
                                modifier = Modifier.height(320.dp)
                            )
                        }
                    }
                    else -> items(items = estado.productos, key = { it.producto.id }) { item ->
                        ProductoCard(
                            producto = item.producto,
                            distanciaKm = item.distanciaKm,
                            onClick = { onProducto(item.producto.id) },
                            // anima el reordenamiento al filtrar u ordenar por cercanía
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }
}

/** Aviso cuando el microservicio no responde: la app sigue funcionando con los datos de Room. */
@Composable
private fun AvisoSinConexion(onReintentar: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(Icons.Filled.CloudOff, contentDescription = null, tint = PrimaryOrange)
            Spacer(Modifier.width(8.dp))
            Text(
                "Sin conexión con el servidor. Mostrando ofertas guardadas.",
                fontSize = 12.sp,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onReintentar) { Text("Reintentar", color = PrimaryOrange) }
        }
    }
}

/** Aviso que no bloquea: sin una ubicación en la región se muestran todas las ofertas. */
@Composable
private fun AvisoSinUbicacion(fueraDeLaRegion: Boolean, onActivar: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = PrimaryOrange)
            Spacer(Modifier.width(8.dp))
            Text(
                if (fueraDeLaRegion) "Estás fuera de la V Región. Mostrando todas las ofertas."
                else "Sin tu ubicación. Mostrando todas las ofertas de la V Región.",
                fontSize = 12.sp,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onActivar) {
                Text(if (fueraDeLaRegion) "Actualizar" else "Activar", color = PrimaryOrange)
            }
        }
    }
}
