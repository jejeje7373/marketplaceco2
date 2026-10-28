package cl.costostock.app.view

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.costostock.app.domain.RegionValparaiso
import cl.costostock.app.model.formatoDistancia
import cl.costostock.app.model.formatoEstrellas
import cl.costostock.app.view.components.AvatarTienda
import cl.costostock.app.view.components.ColorEstrella
import cl.costostock.app.view.components.MapaTiendasGoogle
import cl.costostock.app.view.theme.EcoGreen
import cl.costostock.app.view.theme.PrimaryOrange
import cl.costostock.app.view.theme.TextPrimary
import cl.costostock.app.view.theme.TextSecondary
import cl.costostock.app.viewmodel.HomeUiState
import cl.costostock.app.viewmodel.TiendaConDistancia

/**
 * Sección principal del inicio: mapa interactivo de tiendas de la V Región y
 * lista horizontal ordenada de la más cercana a la más lejana.
 */
@Composable
fun SeccionTiendasCercanas(
    estado: HomeUiState,
    onSeleccionar: (Long?) -> Unit,
    onVerTienda: (Long) -> Unit,
    onMiUbicacion: () -> Unit,
    onRadioKmChange: (Double) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
            Icon(Icons.Filled.Map, null, tint = PrimaryOrange)
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Text("Tiendas cerca de ti", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextPrimary)
                Text(
                    "📍 ${RegionValparaiso.NOMBRE} · ${estado.tiendas.size} tiendas (radio: ${estado.filtros.radioKm.toInt()} km)",
                    fontSize = 12.sp, color = TextSecondary
                )
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(3.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            MapaTiendasGoogle(
                tiendas = estado.tiendas,
                seleccionadaId = estado.tiendaSeleccionadaId,
                ubicacionUsuario = estado.ubicacion,
                radioKm = estado.filtros.radioKm,
                onTiendaClick = { onSeleccionar(it) },
                onMiUbicacion = onMiUbicacion,
                onRadioKmChange = onRadioKmChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
            )
        }

        // Tarjeta de la tienda tocada en el mapa, con transición animada
        AnimatedContent(
            targetState = estado.tiendaSeleccionada,
            transitionSpec = { (fadeIn() + slideInVertically { it / 2 }) togetherWith fadeOut() },
            contentKey = { it?.tienda?.id },
            label = "tiendaSeleccionada"
        ) { seleccion ->
            if (seleccion != null) {
                TarjetaTiendaSeleccionada(
                    item = seleccion,
                    onVer = { onVerTienda(seleccion.tienda.id) },
                    onCerrar = { onSeleccionar(null) }
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                    Icon(Icons.Filled.TouchApp, null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                    Text(
                        " Mueve el mapa y toca una tienda para ver su catálogo",
                        fontSize = 12.sp, color = TextSecondary
                    )
                }
            }
        }

        if (estado.tiendas.isNotEmpty()) {
            // Al reordenar (por ejemplo, cuando llega la ubicación) la lista vuelve a la más cercana
            val listaTiendas = rememberLazyListState()
            val primera = estado.tiendas.first().tienda.id
            LaunchedEffect(primera) { listaTiendas.animateScrollToItem(0) }
            Text(
                if (estado.ordenandoPorCercania) "Más cercanas primero" else "Mejor evaluadas",
                fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 4.dp)
            )
            LazyRow(
                state = listaTiendas,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                itemsIndexed(estado.tiendas, key = { _, it -> it.tienda.id }) { i, item ->
                    TarjetaTiendaMini(
                        item = item,
                        destacada = i == 0 && estado.ordenandoPorCercania,
                        seleccionada = item.tienda.id == estado.tiendaSeleccionadaId,
                        onClick = { onVerTienda(item.tienda.id) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaTiendaSeleccionada(item: TiendaConDistancia, onVer: () -> Unit, onCerrar: () -> Unit) {
    val t = item.tienda
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp),
        border = BorderStroke(1.5.dp, EcoGreen),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            AvatarTienda(t.nombre, 52.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(t.nombre, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                LineaCalificacion(item)
                Text("${t.direccion}, ${t.comuna}", fontSize = 12.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Button(
                    onClick = onVer,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text("Ver catálogo (${item.ofertasActivas})", fontSize = 13.sp)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, modifier = Modifier.size(16.dp))
                }
            }
            IconButton(onClick = onCerrar, modifier = Modifier.align(Alignment.Top)) {
                Icon(Icons.Filled.Close, contentDescription = "Cerrar", tint = TextSecondary)
            }
        }
    }
}

@Composable
private fun TarjetaTiendaMini(
    item: TiendaConDistancia,
    destacada: Boolean,
    seleccionada: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = item.tienda
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp),
        border = if (seleccionada) BorderStroke(1.5.dp, EcoGreen) else null,
        modifier = modifier
            .width(200.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarTienda(t.nombre, 40.dp)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(t.nombre, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(t.comuna, fontSize = 12.sp, color = TextSecondary, maxLines = 1)
                }
            }
            LineaCalificacion(item)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${item.ofertasActivas} ofertas activas",
                    fontSize = 12.sp, color = PrimaryOrange, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (destacada) {
                    Text(
                        "Más cercana", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .background(EcoGreen, RoundedCornerShape(8.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

/** "★ 4,7 (23) · 1,2 km": estrellas, número de reseñas y distancia al usuario. */
@Composable
private fun LineaCalificacion(item: TiendaConDistancia) {
    val t = item.tienda
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Star, null, tint = ColorEstrella, modifier = Modifier.size(15.dp))
        Text(
            t.calificacion?.let { " ${it.formatoEstrellas()} (${t.numResenas})" } ?: " Nueva",
            fontSize = 13.sp, fontWeight = FontWeight.SemiBold
        )
        item.distanciaKm?.let {
            Text("  ·  ", fontSize = 13.sp, color = TextSecondary)
            Icon(Icons.Filled.LocationOn, null, tint = TextSecondary, modifier = Modifier.size(13.dp))
            Text(it.formatoDistancia(), fontSize = 13.sp, color = TextSecondary)
        }
    }
}
