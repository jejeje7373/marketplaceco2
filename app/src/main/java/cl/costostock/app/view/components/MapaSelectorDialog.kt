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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import cl.costostock.app.R
import cl.costostock.app.domain.Geo
import cl.costostock.app.domain.RegionValparaiso
import cl.costostock.app.model.Catalogos
import cl.costostock.app.model.Coordenada
import cl.costostock.app.view.theme.PrimaryOrange
import cl.costostock.app.view.theme.TextSecondary
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import java.util.Locale

/** Diálogo interactivo con mapa para señalar/marcar una ubicación exacta sin tener que escribir. */
@Composable
fun MapaSelectorDialog(
    ubicacionInicial: Coordenada?,
    onUbicacionSeleccionada: (Coordenada, String, String) -> Unit, // Coordenada, direccion, comuna
    onCerrar: () -> Unit
) {
    val context = LocalContext.current
    var coordenadaSeleccionada by remember { mutableStateOf(ubicacionInicial ?: RegionValparaiso.CENTRO) }
    val iconoPin = remember { ContextCompat.getDrawable(context, R.drawable.ic_pin_tienda_seleccionada) }

    val mapa = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            isTilesScaledToDpi = true
            minZoomLevel = 9.0
            maxZoomLevel = 19.0
            setScrollableAreaLimitDouble(
                BoundingBox(
                    RegionValparaiso.LAT_NORTE, RegionValparaiso.LON_ESTE,
                    RegionValparaiso.LAT_SUR, RegionValparaiso.LON_OESTE
                )
            )
            controller.setZoom(13.0)
            controller.setCenter(GeoPoint(coordenadaSeleccionada.latitud, coordenadaSeleccionada.longitud))
            overlays.add(CopyrightOverlay(context))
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
                    AndroidView(
                        factory = {
                            mapa.apply {
                                val receiver = object : MapEventsReceiver {
                                    override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                                        p?.let {
                                            coordenadaSeleccionada = Coordenada(it.latitude, it.longitude)
                                        }
                                        return true
                                    }
                                    override fun longPressHelper(p: GeoPoint?): Boolean = false
                                }
                                overlays.add(MapEventsOverlay(receiver))
                            }
                        },
                        update = { vista ->
                            vista.overlays.removeAll { it is Marker }
                            vista.overlays.add(Marker(vista).apply {
                                position = GeoPoint(coordenadaSeleccionada.latitud, coordenadaSeleccionada.longitud)
                                title = "Punto seleccionado"
                                icon = iconoPin
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                            })
                            vista.invalidate()
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    val comunaCercana = Catalogos.comunas.minByOrNull { (_, coord) ->
                        Geo.distanciaKm(coord, coordenadaSeleccionada)
                    }?.key ?: "Viña del Mar"

                    Text("📍 Toca el mapa para señalar la ubicación", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Comuna detectada: $comunaCercana", color = TextSecondary, fontSize = 12.sp)

                    Spacer(Modifier.height(10.dp))

                    Button(
                        onClick = {
                            val direccion = "Ubicación en mapa (${coordenadaSeleccionada.latitud.format(4)}, ${coordenadaSeleccionada.longitud.format(4)})"
                            onUbicacionSeleccionada(coordenadaSeleccionada, direccion, comunaCercana)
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
