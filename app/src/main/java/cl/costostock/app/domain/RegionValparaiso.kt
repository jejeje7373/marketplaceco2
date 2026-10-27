package cl.costostock.app.domain

import cl.costostock.app.model.Coordenada

/**
 * Alcance geográfico del proyecto: la V Región de Valparaíso (zona continental).
 * Se usa para limitar el mapa, validar puntos de retiro y filtrar ofertas.
 */
object RegionValparaiso {
    const val NOMBRE = "Región de Valparaíso"

    // Rectángulo que encierra la región: limita hasta dónde se puede mover el mapa
    const val LAT_NORTE = -32.02
    const val LAT_SUR = -33.97
    const val LON_OESTE = -71.90
    const val LON_ESTE = -69.95

    /** Centro de referencia (Viña del Mar) cuando el usuario está fuera de la región. */
    val CENTRO = Coordenada(-33.0245, -71.5518)

    /**
     * Contorno aproximado de la región continental. Un rectángulo no sirve porque
     * incluiría Santiago, que está al este de Casablanca y al sur de Los Andes.
     */
    private val CONTORNO = listOf(
        Coordenada(-32.02, -71.85), // costa norte (límite con Coquimbo)
        Coordenada(-32.10, -70.95),
        Coordenada(-32.30, -70.35),
        Coordenada(-32.85, -69.98), // cordillera (límite con Argentina)
        Coordenada(-33.00, -70.40),
        Coordenada(-33.00, -70.80), // límite con la Región Metropolitana
        Coordenada(-33.05, -71.05),
        Coordenada(-33.25, -71.15),
        Coordenada(-33.55, -71.30),
        Coordenada(-33.95, -71.45), // límite con O'Higgins
        Coordenada(-33.95, -71.85)  // costa sur
    )

    /** Indica si la coordenada está dentro de la región (algoritmo de ray casting). */
    fun contiene(c: Coordenada): Boolean {
        if (c.latitud !in LAT_SUR..LAT_NORTE || c.longitud !in LON_OESTE..LON_ESTE) return false
        var dentro = false
        var j = CONTORNO.lastIndex
        for (i in CONTORNO.indices) {
            val a = CONTORNO[i]
            val b = CONTORNO[j]
            val cruza = (a.latitud > c.latitud) != (b.latitud > c.latitud) &&
                c.longitud < (b.longitud - a.longitud) * (c.latitud - a.latitud) / (b.latitud - a.latitud) + a.longitud
            if (cruza) dentro = !dentro
            j = i
        }
        return dentro
    }
}
