package cl.costostock.app.nativo

import android.content.Context
import android.location.Geocoder
import cl.costostock.app.model.Coordenada
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Recurso nativo Geocoder: convierte un punto del mapa en una dirección (null si no la encuentra).
 * Puede usar internet y demorar, por eso se ejecuta en Dispatchers.IO y no congela la pantalla.
 */
suspend fun buscarDireccion(context: Context, punto: Coordenada): String? = withContext(Dispatchers.IO) {
    runCatching {
        @Suppress("DEPRECATION") // la versión nueva existe solo desde Android 13 y la app admite Android 8
        val resultado = Geocoder(context, Locale("es", "CL"))
            .getFromLocation(punto.latitud, punto.longitud, 1)
            ?.firstOrNull()
        resultado?.let {
            val calle = it.thoroughfare ?: it.featureName ?: "Calle sin nombre"
            listOfNotNull(calle, it.subThoroughfare).joinToString(" ")
        }
    }.getOrNull()
}
