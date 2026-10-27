package cl.costostock.app.nativo

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import cl.costostock.app.model.Coordenada

/** Abre la app de mapas del dispositivo con indicaciones hasta el punto de retiro. */
fun abrirComoLlegar(context: Context, destino: Coordenada, etiqueta: String) {
    val lat = destino.latitud
    val lon = destino.longitud
    val uri = Uri.parse("geo:$lat,$lon?q=$lat,$lon(${Uri.encode(etiqueta)})")
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (e: ActivityNotFoundException) {
        // sin app de mapas: se abre en el navegador
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://maps.google.com/?q=$lat,$lon")))
        }
    }
}
