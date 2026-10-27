package cl.costostock.app.view.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.costostock.app.model.EstadoPublicacion
import cl.costostock.app.model.Producto
import cl.costostock.app.model.formatoKg
import cl.costostock.app.model.formatoPrecio
import cl.costostock.app.view.components.ContadorRegresivo
import cl.costostock.app.view.components.CostoTopBar
import cl.costostock.app.view.components.EstadoVacio
import cl.costostock.app.view.components.ImagenProducto
import cl.costostock.app.view.components.IndicadorCard
import cl.costostock.app.view.theme.BadgeRed
import cl.costostock.app.view.theme.EcoGreen
import cl.costostock.app.view.theme.PriceOrange
import cl.costostock.app.view.theme.PrimaryOrange
import cl.costostock.app.view.theme.SuccessGreen
import cl.costostock.app.view.theme.WarningAmber
import cl.costostock.app.viewmodel.AppViewModelProvider
import cl.costostock.app.viewmodel.PanelProveedorViewModel
import cl.costostock.app.viewmodel.etiquetaEstado

@Composable
fun PanelProveedorScreen(
    onPublicar: () -> Unit,
    onProducto: (Long) -> Unit,
    viewModel: PanelProveedorViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    Scaffold(
        topBar = { CostoTopBar(estado.usuario?.nombreComercial ?: "Mi tienda") },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onPublicar,
                containerColor = PrimaryOrange,
                contentColor = Color.White,
                icon = { Icon(Icons.Filled.Add, null) },
                text = { Text("Publicar oferta") }
            )
        }
    ) { padding ->
        if (estado.cargando) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PrimaryOrange)
            }
            return@Scaffold
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (estado.usuario?.aprobado == false) {
                item {
                    Text(
                        "⏳ Tu cuenta está pendiente de validación. Podrás publicar cuando el administrador la apruebe.",
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(WarningAmber.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                            .padding(12.dp)
                    )
                }
            }
            item {
                Text("Métricas de ventas e impacto", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IndicadorCard("Unidades vendidas", "${estado.metricas.unidades}", Icons.Filled.ShoppingBag, PrimaryOrange, Modifier.weight(1f))
                    IndicadorCard("Ingresos", estado.metricas.ingresos.toInt().formatoPrecio(), Icons.Filled.AttachMoney, PrimaryOrange, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IndicadorCard("CO₂ evitado", estado.metricas.co2Kg.formatoKg(), Icons.Filled.Eco, EcoGreen, Modifier.weight(1f))
                    IndicadorCard("Ofertas activas", "${estado.activos}", Icons.Filled.Inventory, SuccessGreen, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IndicadorCard("Por aprobar", "${estado.pendientes}", Icons.Filled.HourglassTop, WarningAmber, Modifier.weight(1f))
                    IndicadorCard("Preguntas sin responder", "${estado.preguntasSinResponder}", Icons.Filled.QuestionAnswer, BadgeRed, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Text("Mis publicaciones", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            if (estado.productos.isEmpty()) {
                item {
                    EstadoVacio(
                        icono = Icons.Filled.Inventory,
                        titulo = "Sin publicaciones",
                        mensaje = "Publica tus excedentes y empieza a reducir pérdidas.",
                        modifier = Modifier.height(260.dp)
                    )
                }
            }
            items(estado.productos, key = { it.id }) { producto ->
                PublicacionItem(producto, onClick = { onProducto(producto.id) }, modifier = Modifier.animateItem())
            }
        }
    }
}

@Composable
private fun PublicacionItem(producto: Producto, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val etiqueta = producto.etiquetaEstado()
    val color = when (etiqueta) {
        "Activa" -> SuccessGreen
        "Pendiente" -> Color(0xFFB26A00)
        else -> BadgeRed
    }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = producto.estado == EstadoPublicacion.APROBADA, onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            ImagenProducto(
                producto.imagen, producto.nombre,
                Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(producto.nombre, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${producto.precioOferta.formatoPrecio()} · stock ${producto.stock}", color = PriceOrange, fontSize = 13.sp)
                ContadorRegresivo(producto.vigenciaHasta)
            }
            Text(
                etiqueta, color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .background(color.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}
