package cl.costostock.app.view.components

import android.content.Context
import android.view.MotionEvent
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import cl.costostock.app.R
import cl.costostock.app.domain.RegionValparaiso
import cl.costostock.app.model.Coordenada
import cl.costostock.app.model.formatoEstrellas
import cl.costostock.app.view.theme.PrimaryOrange
import cl.costostock.app.view.theme.TextSecondary
import cl.costostock.app.viewmodel.TiendaConDistancia
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker

private const val ZOOM_REGION = 10.5
private const val ZOOM_CERCA = 13.5

/**
 * Mapa interactivo (OpenStreetMap) con las tiendas de la Región de Valparaíso.
 * Se puede mover y hacer zoom con los dedos; al tocar una tienda se selecciona.
 * El desplazamiento está limitado a la V Región, que es el alcance del proyecto.
 */
@Composable
fun MapaTiendas(
    tiendas: List<TiendaConDistancia>,
    seleccionadaId: Long?,
    ubicacionUsuario: Coordenada?,
    radioKm: Double,
    onTiendaClick: (Long) -> Unit,
    onMiUbicacion: () -> Unit,
    onRadioKmChange: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val mapa = remember { crearMapa(context) }
    var mostrarSlider by remember { mutableStateOf(false) }
    val iconoTienda = remember { ContextCompat.getDrawable(context, R.drawable.ic_pin_tienda) }
    val iconoSeleccionada = remember { ContextCompat.getDrawable(context, R.drawable.ic_pin_tienda_seleccionada) }
    val iconoUsuario = remember { ContextCompat.getDrawable(context, R.drawable.ic_mi_ubicacion) }

    // El mapa sigue el ciclo de vida de la pantalla para pausar las descargas
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observador = LifecycleEventObserver { _, evento ->
            when (evento) {
                Lifecycle.Event.ON_RESUME -> mapa.onResume()
                Lifecycle.Event.ON_PAUSE -> mapa.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observador)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observador)
            mapa.onDetach()
        }
    }

    // Cuando llega la ubicación del usuario (dentro de la región) el mapa se acerca a él
    LaunchedEffect(ubicacionUsuario) {
        ubicacionUsuario?.takeIf(RegionValparaiso::contiene)?.let {
            mapa.controller.animateTo(GeoPoint(it.latitud, it.longitud), ZOOM_CERCA - 1, 900L)
        }
    }

    // Al seleccionar una tienda (en el mapa o en la lista) el mapa se centra en ella
    LaunchedEffect(seleccionadaId) {
        tiendas.firstOrNull { it.tienda.id == seleccionadaId }?.let {
            mapa.controller.animateTo(GeoPoint(it.tienda.ubicacion.latitud, it.tienda.ubicacion.longitud), ZOOM_CERCA, 700L)
        }
    }

    Box(modifier) {
        AndroidView(
            factory = { mapa },
            update = { vista ->
                vista.overlays.removeAll { it is Marker }
                tiendas.forEach { item ->
                    val t = item.tienda
                    val seleccionada = t.id == seleccionadaId
                    vista.overlays.add(Marker(vista).apply {
                        position = GeoPoint(t.ubicacion.latitud, t.ubicacion.longitud)
                        title = t.nombre
                        snippet = t.calificacion?.let { "★ ${it.formatoEstrellas()}" }
                        icon = if (seleccionada) iconoSeleccionada else iconoTienda
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        setOnMarkerClickListener { _, _ ->
                            onTiendaClick(t.id)
                            true // no mostrar la burbuja por defecto: usamos la tarjeta de Compose
                        }
                    })
                }
                ubicacionUsuario?.let {
                    vista.overlays.add(Marker(vista).apply {
                        position = GeoPoint(it.latitud, it.longitud)
                        title = "Estás aquí"
                        icon = iconoUsuario
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        setOnMarkerClickListener { _, _ -> true }
                    })
                }
                vista.invalidate()
            }
        )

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

        SmallFloatingActionButton(
            onClick = {
                val u = ubicacionUsuario
                if (u != null && RegionValparaiso.contiene(u)) {
                    mapa.controller.animateTo(GeoPoint(u.latitud, u.longitud), ZOOM_CERCA, 700L)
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

        SmallFloatingActionButton(
            onClick = {
                val centro = RegionValparaiso.CENTRO
                mapa.controller.animateTo(GeoPoint(centro.latitud, centro.longitud), ZOOM_REGION, 700L)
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

private fun crearMapa(context: Context): MapView =
    object : MapView(context) {
        // Evita que la lista que contiene al mapa robe el gesto al moverlo con el dedo
        override fun dispatchTouchEvent(evento: MotionEvent): Boolean {
            if (evento.actionMasked == MotionEvent.ACTION_DOWN) {
                parent?.requestDisallowInterceptTouchEvent(true)
            }
            return super.dispatchTouchEvent(evento)
        }
    }.apply {
        setTileSource(TileSourceFactory.MAPNIK)
        setMultiTouchControls(true)
        zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
        isTilesScaledToDpi = true
        minZoomLevel = 9.0
        maxZoomLevel = 19.0
        // Solo se puede recorrer la Región de Valparaíso
        setScrollableAreaLimitDouble(
            BoundingBox(
                RegionValparaiso.LAT_NORTE, RegionValparaiso.LON_ESTE,
                RegionValparaiso.LAT_SUR, RegionValparaiso.LON_OESTE
            )
        )
        controller.setZoom(ZOOM_REGION)
        controller.setCenter(GeoPoint(RegionValparaiso.CENTRO.latitud, RegionValparaiso.CENTRO.longitud))
        overlays.add(CopyrightOverlay(context)) // atribución obligatoria de OpenStreetMap
    }
