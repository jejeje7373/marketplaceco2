package cl.costostock.app.domain

import cl.costostock.app.model.Coordenada
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object Geo {
    private const val RADIO_TIERRA_KM = 6371.0

    /** Distancia en km entre dos coordenadas (fórmula de Haversine). */
    fun distanciaKm(a: Coordenada, b: Coordenada): Double {
        val dLat = Math.toRadians(b.latitud - a.latitud)
        val dLon = Math.toRadians(b.longitud - a.longitud)
        val h = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(a.latitud)) * cos(Math.toRadians(b.latitud)) * sin(dLon / 2).pow(2)
        return 2 * RADIO_TIERRA_KM * asin(sqrt(h))
    }
}
