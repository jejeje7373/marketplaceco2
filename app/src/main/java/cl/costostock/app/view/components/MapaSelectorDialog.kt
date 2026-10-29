package cl.costostock.app.view.components

import android.location.Geocoder
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.costostock.app.domain.Geo
import cl.costostock.app.domain.RegionValparaiso
import cl.costostock.app.model.Catalogos
import cl.costostock.app.model.Coordenada
import cl.costostock.app.view.theme.PrimaryOrange
import cl.costostock.app.view.theme.TextSecondary
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import java.util.Locale

/** Diálogo interactivo con Google Maps para señalar/marcar una ubicación exacta en el registro y publicación con Geocoder. */
@Composable
fun MapaSelectorDialog(
    ubicacionInicial: Coordenada?,
    onUbicacionSeleccionada: (Coordenada, String, String) -> Unit, // Coordenada, direccion, comuna
    onCerrar: () -> Unit
) {
    val context = LocalContext.current
    val inicial = ubicacionInicial ?: RegionValparaiso.CENTRO
    var coordenadaSeleccionada by remember { mutableStateOf(inicial) }
    var direccionDetectada by remember { mutableStateOf("Ubicación en mapa") }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(inicial.latitud, inicial.longitud), 13f)
    }

    // Función de geocodificación inversa para convertir lat/lon en dirección real
    fun actualizarDireccion(coord: Coordenada) {
        try {
            val geocoder = Geocoder(context, Locale("es", "CL"))
            val addresses = geocoder.getFromLocation(coord.latitud, coord.longitud, 1)
            val address = addresses?.firstOrNull()
            if (address != null) {
                val calle = address.thoroughfare ?: address.featureName ?: "Calle sin nombre"
                val numero = address.subThoroughfare ?: ""
                direccionDetectada = if (numero.isNotEmpty()) "$calle $numero" else calle
            } else {
                direccionDetectada = "Ubicación (${coord.latitud.format(4)}, ${coord.longitud.format(4)})"
            }
        } catch (_: Exception) {
            direccionDetectada = "Ubicación (${coord.latitud.format(4)}, ${coord.longitud.format(4)})"
        }
    }

    androidx.compose.ui.window.Dialog(onDismissRequest = onCerrar) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .height(500.dp)
                .padding(8.dp)
        ) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) {
                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = cameraPositionState,
                        uiSettings = MapUiSettings(zoomControlsEnabled = true, myLocationButtonEnabled = false),
                        properties = MapProperties(isMyLocationEnabled = false),
                        onMapClick = { latLng ->
                            val nuevaCoord = Coordenada(latLng.latitude, latLng.longitude)
                            coordenadaSeleccionada = nuevaCoord
                            actualizarDireccion(nuevaCoord)
                        }
                    ) {
                        Marker(
                            state = MarkerState(position = LatLng(coordenadaSeleccionada.latitud, coordenadaSeleccionada.longitud)),
                            title = direccionDetectada,
                            snippet = "Ubicación elegida"
                        )
                    }
                }

                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    val comunaCercana = Catalogos.comunas.minByOrNull { (_, coord) ->
                        Geo.distanciaKm(coord, coordenadaSeleccionada)
                    }?.key ?: "Viña del Mar"

                    Text("📍 $direccionDetectada", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Comuna detectada: $comunaCercana", color = TextSecondary, fontSize = 12.sp)

                    Spacer(Modifier.height(10.dp))

                    Button(
                        onClick = {
                            onUbicacionSeleccionada(coordenadaSeleccionada, direccionDetectada, comunaCercana)
                            onCerrar()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Confirmar ubicación señalada")
                    }
                }
            }
        }
    }
}

private fun Double.format(digits: Int) = String.format(Locale.US, "%.${digits}f", this)
