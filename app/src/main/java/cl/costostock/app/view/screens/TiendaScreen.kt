package cl.costostock.app.view.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.costostock.app.model.Producto
import cl.costostock.app.model.Tienda
import cl.costostock.app.model.formatoDistancia
import cl.costostock.app.model.formatoEstrellas
import cl.costostock.app.model.formatoKg
import cl.costostock.app.nativo.abrirComoLlegar
import cl.costostock.app.view.components.AvatarTienda
import cl.costostock.app.view.components.ColorEstrella
import cl.costostock.app.view.components.ContadorRegresivo
import cl.costostock.app.view.components.EstadoVacio
import cl.costostock.app.view.components.EstrellasCalificacion
import cl.costostock.app.view.components.ImagenProducto
import cl.costostock.app.view.components.IndicadorCard
import cl.costostock.app.view.components.PrecioConDescuento
import cl.costostock.app.view.theme.AccentOrange
import cl.costostock.app.view.theme.BackgroundLight
import cl.costostock.app.view.theme.BadgeRed
import cl.costostock.app.view.theme.BorderGray
import cl.costostock.app.view.theme.EcoGreen
import cl.costostock.app.view.theme.PrimaryOrange
import cl.costostock.app.view.theme.PrimaryOrangeDark
import cl.costostock.app.view.theme.TextSecondary
import cl.costostock.app.viewmodel.AppViewModelProvider
import cl.costostock.app.viewmodel.TiendaUiState
import cl.costostock.app.viewmodel.TiendaViewModel

/** Perfil público de la tienda: estrellas, ventas, impacto y catálogo con precios. */
@Composable
fun TiendaScreen(
    onVolver: () -> Unit,
    onProducto: (Long) -> Unit,
    viewModel: TiendaViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val tienda = estado.tienda

    when {
        estado.cargando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = PrimaryOrange)
        }
        tienda == null -> Column(Modifier.fillMaxSize().statusBarsPadding()) {
            BotonVolver(onVolver, Modifier.padding(8.dp))
            EstadoVacio(Icons.Filled.Store, "Tienda no disponible", "Esta tienda aún no ha sido validada o ya no existe.")
        }
        else -> LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundLight),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item { Portada(tienda, onVolver) }
            item { InfoTienda(tienda, estado) }
            item { Estadisticas(tienda) }
            item { DistribucionEstrellas(tienda, estado.distribucion) }
            item {
                Text(
                    "Catálogo disponible",
                    fontSize = 20.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 16.dp, top = 20.dp, bottom = 8.dp)
                )
            }
            if (estado.productos.isEmpty()) {
                item {
                    EstadoVacio(
                        Icons.Filled.Inventory2, "Sin ofertas activas",
                        "Esta tienda no tiene ofertas vigentes en este momento.",
                        modifier = Modifier.height(260.dp)
                    )
                }
            } else {
                item { ChipsCategorias(estado, viewModel::seleccionarCategoria) }
                estado.secciones.forEach { (categoria, productos) ->
                    item(key = "cat-$categoria") {
                        Text(
                            categoria, fontWeight = FontWeight.Bold, fontSize = 17.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White)
                                .padding(start = 16.dp, top = 14.dp, bottom = 4.dp)
                        )
                    }
                    items(productos, key = { it.id }) { producto ->
                        ItemCatalogo(producto, onClick = { onProducto(producto.id) }, modifier = Modifier.animateItem())
                    }
                }
            }
        }
    }
}

@Composable
private fun BotonVolver(onVolver: () -> Unit, modifier: Modifier = Modifier) {
    FilledIconButton(
        onClick = onVolver,
        colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color.White, contentColor = Color.Black),
        modifier = modifier
    ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") }
}

/** Portada con degradado, botón volver y el avatar de la tienda superpuesto. */
@Composable
private fun Portada(tienda: Tienda, onVolver: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(190.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(150.dp)
                .background(Brush.linearGradient(listOf(PrimaryOrangeDark, AccentOrange)))
        ) {
            Icon(
                Icons.Filled.Store, null, tint = Color.White.copy(alpha = 0.18f),
                modifier = Modifier
                    .size(150.dp)
                    .align(Alignment.CenterEnd)
                    .offset(x = 24.dp)
            )
            BotonVolver(onVolver, Modifier.statusBarsPadding().padding(8.dp))
        }
        AvatarTienda(
            tienda.nombre, 84.dp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp)
                .border(4.dp, Color.White, CircleShape)
        )
    }
}

@Composable
private fun InfoTienda(tienda: Tienda, estado: TiendaUiState) {
    val context = LocalContext.current
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(tienda.nombre, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Star, null, tint = ColorEstrella, modifier = Modifier.size(18.dp))
            Text(
                tienda.calificacion?.let { " ${it.formatoEstrellas()} (${tienda.numResenas} reseñas)" } ?: " Tienda nueva",
                fontWeight = FontWeight.SemiBold
            )
            Text("  ·  ${tienda.ventas} ventas", color = TextSecondary)
            estado.distanciaKm?.let { Text("  ·  ${it.formatoDistancia()}", color = TextSecondary) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.LocationOn, null, tint = PrimaryOrange, modifier = Modifier.size(16.dp))
            Text(" ${tienda.direccion}, ${tienda.comuna}", fontSize = 14.sp, color = TextSecondary)
        }
        if (estado.mayorDescuento > 0) {
            Text(
                "Hasta ${estado.mayorDescuento}% de descuento en ${estado.productos.size} ofertas",
                color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .background(BadgeRed, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        OutlinedButton(onClick = { abrirComoLlegar(context, tienda.ubicacion, tienda.nombre) }) {
            Icon(Icons.Filled.Directions, null, tint = PrimaryOrange)
            Text(" Cómo llegar", color = PrimaryOrange)
        }
    }
}

@Composable
private fun Estadisticas(tienda: Tienda) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        IndicadorCard(
            "Calificación", tienda.calificacion?.formatoEstrellas() ?: "—",
            Icons.Filled.Star, ColorEstrella, Modifier.weight(1f)
        )
        IndicadorCard("Ventas", "${tienda.ventas}", Icons.Filled.ShoppingBag, PrimaryOrange, Modifier.weight(1f))
        IndicadorCard("CO₂ evitado", tienda.co2EvitadoKg.formatoKg(), Icons.Filled.Eco, EcoGreen, Modifier.weight(1f))
    }
}

/** Resumen de reseñas: promedio grande y barras animadas por número de estrellas. */
@Composable
private fun DistribucionEstrellas(tienda: Tienda, distribucion: Map<Int, Int>) {
    if (tienda.numResenas == 0) return
    var mostrar by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { mostrar = true }
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(96.dp)) {
                Text(tienda.calificacion?.formatoEstrellas() ?: "—", fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
                EstrellasCalificacion(tienda.calificacion ?: 0.0, tamano = 14.dp)
                Text("${tienda.numResenas} reseñas", fontSize = 12.sp, color = TextSecondary)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (estrellas in 5 downTo 1) {
                    val cantidad = distribucion[estrellas] ?: 0
                    val progreso by animateFloatAsState(
                        targetValue = if (mostrar) cantidad / tienda.numResenas.toFloat() else 0f,
                        animationSpec = tween(900, delayMillis = (5 - estrellas) * 80),
                        label = "barra$estrellas"
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("$estrellas", fontSize = 12.sp, modifier = Modifier.width(12.dp))
                        Icon(Icons.Filled.Star, null, tint = ColorEstrella, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(6.dp))
                        Box(
                            Modifier
                                .weight(1f)
                                .height(8.dp)
                                .background(BorderGray, RoundedCornerShape(4.dp))
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth(progreso)
                                    .height(8.dp)
                                    .background(ColorEstrella, RoundedCornerShape(4.dp))
                            )
                        }
                        Text("$cantidad", fontSize = 12.sp, color = TextSecondary, modifier = Modifier.padding(start = 6.dp).width(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ChipsCategorias(estado: TiendaUiState, onSeleccion: (String?) -> Unit) {
    val colores = FilterChipDefaults.filterChipColors(
        selectedContainerColor = PrimaryOrange,
        selectedLabelColor = Color.White
    )
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        item {
            FilterChip(selected = estado.categoria == null, onClick = { onSeleccion(null) }, label = { Text("Todo") }, colors = colores)
        }
        items(estado.categorias) { categoria ->
            FilterChip(
                selected = estado.categoria == categoria,
                onClick = { onSeleccion(categoria) },
                label = { Text(categoria) },
                colors = colores
            )
        }
    }
}

/** Fila del catálogo al estilo de las apps de delivery: texto a la izquierda, foto a la derecha. */
@Composable
private fun ItemCatalogo(producto: Producto, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.background(Color.White)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(producto.nombre, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(producto.descripcion, color = TextSecondary, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                PrecioConDescuento(producto.precioOriginal, producto.precioOferta, producto.descuentoPorcentaje)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ContadorRegresivo(producto.vigenciaHasta)
                    Text(
                        "  Quedan ${producto.stock}",
                        fontSize = 12.sp,
                        color = if (producto.stock <= 5) BadgeRed else TextSecondary
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            ImagenProducto(
                producto.imagen, producto.nombre,
                Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
        }
        HorizontalDivider(color = BorderGray, modifier = Modifier.padding(horizontal = 16.dp))
    }
}
