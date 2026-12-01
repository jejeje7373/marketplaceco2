package cl.costostock.app.view.components

import cl.costostock.app.domain.RegionValparaiso
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.MapProperties

private const val ZOOM_MINIMO = 7.5f

/** Limita los mapas de Google a la Región de Valparaíso: no se pueden mover ni alejar más allá. */
val propiedadesMapaRegion = MapProperties(
    isMyLocationEnabled = false,
    minZoomPreference = ZOOM_MINIMO,
    latLngBoundsForCameraTarget = LatLngBounds(
        LatLng(RegionValparaiso.LAT_SUR, RegionValparaiso.LON_OESTE),
        LatLng(RegionValparaiso.LAT_NORTE, RegionValparaiso.LON_ESTE)
    )
)
