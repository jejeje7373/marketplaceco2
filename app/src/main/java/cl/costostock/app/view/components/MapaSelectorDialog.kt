package cl.costostock.app.view.components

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
import androidx.compose.runtime.LaunchedEffect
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
import cl.costostock.app.nativo.buscarDireccion
import cl.costostock.app.view.theme.BadgeRed
import cl.costostock.app.view.theme.PrimaryOrange
import cl.costostock.app.view.theme.TextSecondary
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import java.util.Locale

/**
 * Diálogo con Google Maps para elegir un punto exacto al registrar una tienda o publicar una oferta.
 * Solo se puede confirmar un punto dentro de la Región de Valparaíso.
 */
@Composable
fun MapaSelectorDialog(
    ubicacionInicial: Coordenada?,
    onUbicacionSeleccionada: (Coordenada, String, String) -> Unit, // Coordenada, direccion, comuna
    onCerrar: () -> Unit
) {
    val context = LocalContext.current
    val inicial = ubicacionInicial ?: RegionValparaiso.CENTRO
    var coordenadaSeleccionada by remember { mutableStateOf(inicial) }
    var direccionDetectada by remember { mutableStateOf(inicial.comoTexto()) }
    val dentroDeLaRegion = RegionValparaiso.contiene(coordenadaSeleccionada)

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(inicial.latitud, inicial.longitud), 13f)
    }

    // Busca la dirección en segundo plano. Si se toca otro punto, se descarta la búsqueda anterior.
    LaunchedEffect(coordenadaSeleccionada) {
        direccionDetectada = coordenadaSeleccionada.comoTexto()
        buscarDireccion(context, coordenadaSeleccionada)?.let { direccionDetectada = it }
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
                        properties = propiedadesMapaRegion,
                        onMapClick = { latLng ->
                            coordenadaSeleccionada = Coordenada(latLng.latitude, latLng.longitude)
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
                    if (dentroDeLaRegion) {
                        Text("Comuna más cercana: $comunaCercana", color = TextSecondary, fontSize = 12.sp)
                    } else {
                        Text(
                            "Este punto está fuera de la ${RegionValparaiso.NOMBRE}. Elige otro.",
                            color = BadgeRed, fontSize = 12.sp
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Button(
                        onClick = {
                            onUbicacionSeleccionada(coordenadaSeleccionada, direccionDetectada, comunaCercana)
                            onCerrar()
                        },
                        enabled = dentroDeLaRegion,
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

/** Se muestra mientras se busca la dirección, o si no se encuentra. */
private fun Coordenada.comoTexto() = String.format(Locale.US, "Ubicación (%.4f, %.4f)", latitud, longitud)
