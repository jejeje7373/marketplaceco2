package cl.costostock.app.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.costostock.app.view.theme.BackgroundLight
import cl.costostock.app.view.theme.TextSecondary
import cl.costostock.app.viewmodel.HomeViewModel
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    viewModel: HomeViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            SidebarMenu(
                categorias = uiState.categorias,
                categoriaSeleccionada = uiState.categoriaSeleccionada,
                onCategoriaClick = { categoria ->
                    viewModel.onCategoriaChange(categoria)
                    viewModel.onFiltrar()
                },
                onCloseDrawer = {
                    coroutineScope.launch { drawerState.close() }
                }
            )
        }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopBarCostoStock(
                    busqueda = uiState.busqueda,
                    onBusquedaChange = viewModel::onBusquedaChange,
                    onMenuClick = {
                        coroutineScope.launch { drawerState.open() }
                    },
                    cantidadCarrito = uiState.cantidadCarrito,
                    onCarritoClick = { },
                    onBuscarClick = viewModel::onFiltrar
                )
            },
            floatingActionButton = {
                WhatsAppFab()
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(BackgroundLight)
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(
                        start = 8.dp,
                        end = 8.dp,
                        top = 8.dp,
                        bottom = 88.dp // Space for WhatsApp FAB
                    ),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Item 1: Banner Destacado (full width)
                    item(span = { GridItemSpan(2) }) {
                        BannerDestacado(
                            destacados = uiState.destacados,
                            onVerProducto = { }
                        )
                    }

                    // Item 2: Filtros Bar (full width)
                    item(span = { GridItemSpan(2) }) {
                        FiltrosBar(
                            busquedaFiltro = uiState.busqueda,
                            onBusquedaFiltroChange = viewModel::onBusquedaChange,
                            categorias = uiState.categorias,
                            categoriaSeleccionada = uiState.categoriaSeleccionada,
                            onCategoriaChange = viewModel::onCategoriaChange,
                            comunas = uiState.comunas,
                            comunaSeleccionada = uiState.comunaSeleccionada,
                            onComunaChange = viewModel::onComunaChange,
                            onFiltrar = viewModel::onFiltrar,
                            onLimpiarFiltros = viewModel::onLimpiarFiltros
                        )
                    }

                    // Empty state if no products match filter
                    if (uiState.productosFiltrados.isEmpty()) {
                        item(span = { GridItemSpan(2) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No se encontraron productos con los filtros seleccionados.",
                                    color = TextSecondary,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    } else {
                        // Product cards grid
                        items(
                            items = uiState.productosFiltrados,
                            key = { it.id }
                        ) { producto ->
                            ProductoCard(
                                producto = producto,
                                onClick = { viewModel.agregarAlCarrito() }
                            )
                        }
                    }
                }
            }
        }
    }
}
