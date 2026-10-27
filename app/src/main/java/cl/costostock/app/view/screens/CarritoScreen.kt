package cl.costostock.app.view.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RemoveShoppingCart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.costostock.app.model.ItemCarrito
import cl.costostock.app.model.formatoKg
import cl.costostock.app.model.formatoPrecio
import cl.costostock.app.view.components.BotonPrincipal
import cl.costostock.app.view.components.Co2Chip
import cl.costostock.app.view.components.ContadorRegresivo
import cl.costostock.app.view.components.CostoTopBar
import cl.costostock.app.view.components.EstadoVacio
import cl.costostock.app.view.components.ImagenProducto
import cl.costostock.app.view.theme.BadgeRed
import cl.costostock.app.view.theme.EcoGreen
import cl.costostock.app.view.theme.PriceOrange
import cl.costostock.app.view.theme.PrimaryOrange
import cl.costostock.app.view.theme.TextSecondary
import cl.costostock.app.viewmodel.AppViewModelProvider
import cl.costostock.app.viewmodel.CarritoViewModel

@Composable
fun CarritoScreen(
    onProducto: (Long) -> Unit,
    onPagar: () -> Unit,
    onExplorar: () -> Unit,
    viewModel: CarritoViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    // Totales con animación de conteo al cambiar cantidades
    val totalAnimado by animateIntAsState(estado.total, label = "total")
    val co2Animado by animateFloatAsState(estado.co2Total.toFloat(), label = "co2")

    Scaffold(
        topBar = { CostoTopBar("Mi carrito") },
        bottomBar = {
            if (estado.items.isNotEmpty()) {
                Surface(shadowElevation = 8.dp, color = Color.White) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilaResumen("Ahorro vs. precio original", "-${estado.ahorro.formatoPrecio()}", EcoGreen)
                        FilaResumen("CO₂ evitado", co2Animado.toDouble().formatoKg(), EcoGreen)
                        HorizontalDivider()
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Total", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f))
                            Text(totalAnimado.formatoPrecio(), fontWeight = FontWeight.Bold, fontSize = 22.sp, color = PriceOrange)
                        }
                        if (estado.hayExpirados) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Warning, null, tint = BadgeRed, modifier = Modifier.size(16.dp))
                                Text(" Quita las ofertas expiradas para continuar", color = BadgeRed, fontSize = 12.sp)
                            }
                        }
                        BotonPrincipal(
                            texto = "Ir a pagar",
                            onClick = onPagar,
                            habilitado = !estado.hayExpirados,
                            icono = Icons.Filled.Payment
                        )
                    }
                }
            }
        }
    ) { padding ->
        when {
            estado.cargando -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PrimaryOrange)
            }
            estado.items.isEmpty() -> EstadoVacio(
                icono = Icons.Filled.RemoveShoppingCart,
                titulo = "Tu carrito está vacío",
                mensaje = "Explora ofertas de excedentes y ayuda a reducir el desperdicio.",
                textoAccion = "Ver ofertas",
                onAccion = onExplorar,
                modifier = Modifier.padding(padding)
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                items(estado.items, key = { it.id }) { item ->
                    ItemCarritoCard(
                        item = item,
                        onClick = { onProducto(item.producto.id) },
                        onSumar = { viewModel.cambiarCantidad(item, +1) },
                        onRestar = { viewModel.cambiarCantidad(item, -1) },
                        onQuitar = { viewModel.quitar(item) },
                        // anima la salida/reordenamiento al quitar productos
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}

@Composable
private fun FilaResumen(etiqueta: String, valor: String, color: Color) {
    Row {
        Text(etiqueta, color = TextSecondary, modifier = Modifier.weight(1f))
        Text(valor, color = color, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ItemCarritoCard(
    item: ItemCarrito,
    onClick: () -> Unit,
    onSumar: () -> Unit,
    onRestar: () -> Unit,
    onQuitar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vigente = item.producto.estaVigente()
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(Modifier.padding(10.dp).alpha(if (vigente) 1f else 0.5f), verticalAlignment = Alignment.CenterVertically) {
            ImagenProducto(
                imagen = item.producto.imagen,
                descripcion = item.producto.nombre,
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(item.producto.nombre, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(item.subtotal.formatoPrecio(), color = PriceOrange, fontWeight = FontWeight.Bold)
                ContadorRegresivo(item.producto.vigenciaHasta)
                Co2Chip(item.co2Kg)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = onQuitar) { Icon(Icons.Filled.Delete, "Quitar", tint = BadgeRed) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onRestar, modifier = Modifier.size(32.dp)) { Icon(Icons.Filled.Remove, "Restar") }
                    Text("${item.cantidad}", fontWeight = FontWeight.Bold)
                    IconButton(
                        onClick = onSumar,
                        enabled = item.cantidad < item.producto.stock,
                        modifier = Modifier.size(32.dp)
                    ) { Icon(Icons.Filled.Add, "Sumar") }
                }
                Spacer(Modifier.height(2.dp))
            }
        }
    }
}
