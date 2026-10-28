package cl.costostock.app.view.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.costostock.app.domain.RegionValparaiso
import cl.costostock.app.model.Coordenada
import cl.costostock.app.view.theme.PrimaryOrange
import cl.costostock.app.view.theme.TextSecondary
import cl.costostock.app.viewmodel.TiendaConDistancia
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState

/** Mapa interactivo oficial de Google Maps con marcadores para mostrar la ubicación de los proveedores en tu zona. */
@Composable
fun MapaTiendasGoogle(
    tiendas: List<TiendaConDistancia>,
    seleccionadaId: Long?,
    ubicacionUsuario: Coordenada?,
    radioKm: Double,
    onTiendaClick: (Long) -> Unit,
    onMiUbicacion: () -> Unit,
    onRadioKmChange: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val centroRegion = LatLng(RegionValparaiso.CENTRO.latitud, RegionValparaiso.CENTRO.longitud)
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(centroRegion, 10f)
    }
    var mostrarSlider by remember { mutableStateOf(false) }

    // Centrar en el usuario cuando llegue su ubicación
    LaunchedEffect(ubicacionUsuario) {
        ubicacionUsuario?.let {
            if (RegionValparaiso.contiene(it)) {
                cameraPositionState.animate(
                    update = CameraUpdateFactory.newLatLngZoom(LatLng(it.latitud, it.longitud), 13f),
                    durationMs = 700
                )
            }
        }
    }

    // Centrar al seleccionar tienda
    LaunchedEffect(seleccionadaId) {
        tiendas.firstOrNull { it.tienda.id == seleccionadaId }?.let {
            val t = it.tienda
            cameraPositionState.animate(
                update = CameraUpdateFactory.newLatLngZoom(LatLng(t.ubicacion.latitud, t.ubicacion.longitud), 14f),
                durationMs = 700
            )
        }
    }

    Box(modifier) {
        GoogleMap(
            modifier = Modifier.matchParentSize(),
            cameraPositionState = cameraPositionState,
            uiSettings = MapUiSettings(zoomControlsEnabled = false, myLocationButtonEnabled = false),
            properties = MapProperties(isMyLocationEnabled = false)
        ) {
            // Marcadores de tiendas/proveedores en tu zona
            tiendas.forEach { item ->
                val t = item.tienda
                val latLng = LatLng(t.ubicacion.latitud, t.ubicacion.longitud)
                Marker(
                    state = MarkerState(position = latLng),
                    title = t.nombre,
                    snippet = "${t.comuna} · ${item.ofertasActivas} ofertas",
                    onClick = {
                        onTiendaClick(t.id)
                        true
                    }
                )
            }

            // Marcador de la ubicación del usuario
            ubicacionUsuario?.let {
                val userLatLng = LatLng(it.latitud, it.longitud)
                Marker(
                    state = MarkerState(position = userLatLng),
                    title = "Estás aquí",
                    snippet = "Tu ubicación actual"
                )
            }
        }

        // Botón del circulito para definir el rango de zona de búsqueda (0-50 km)
        SmallFloatingActionButton(
            onClick = { mostrarSlider = !mostrarSlider },
            containerColor = Color.White,
            contentColor = PrimaryOrange,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
        ) {
            Icon(Icons.Filled.RadioButtonUnchecked, contentDescription = "Definir radio de búsqueda")
        }

        if (mostrarSlider) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(4.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(12.dp)
                    .fillMaxWidth(0.9f)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.RadioButtonUnchecked, null, tint = PrimaryOrange, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Radio de búsqueda: ${radioKm.toInt()} km", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { mostrarSlider = false }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Filled.Close, null, modifier = Modifier.size(16.dp))
                        }
                    }
                    Slider(
                        value = radioKm.toFloat(),
                        onValueChange = { onRadioKmChange(it.toDouble()) },
                        valueRange = 0f..50f,
                        colors = SliderDefaults.colors(thumbColor = PrimaryOrange, activeTrackColor = PrimaryOrange)
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("0 km", fontSize = 10.sp, color = TextSecondary)
                        Text("25 km", fontSize = 10.sp, color = TextSecondary)
                        Text("50 km", fontSize = 10.sp, color = TextSecondary)
                    }
                }
            }
        }

        // Botón centrar en mi ubicación
        SmallFloatingActionButton(
            onClick = {
                val u = ubicacionUsuario
                if (u != null && RegionValparaiso.contiene(u)) {
                    cameraPositionState.move(CameraUpdateFactory.newLatLngZoom(LatLng(u.latitud, u.longitud), 13f))
                } else {
                    onMiUbicacion()
                }
            },
            containerColor = Color.White,
            contentColor = PrimaryOrange,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
        ) { Icon(Icons.Filled.MyLocation, contentDescription = "Centrar en mi ubicación") }

        // Botón ver toda la región
        SmallFloatingActionButton(
            onClick = {
                cameraPositionState.move(CameraUpdateFactory.newLatLngZoom(centroRegion, 10.5f))
            },
            containerColor = Color.White,
            contentColor = PrimaryOrange,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .size(36.dp)
        ) { Icon(Icons.Filled.ZoomOutMap, contentDescription = "Ver toda la región", modifier = Modifier.size(18.dp)) }
    }
}
