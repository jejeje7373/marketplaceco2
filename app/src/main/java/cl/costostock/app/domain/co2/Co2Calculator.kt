package cl.costostock.app.domain.co2

import kotlin.math.roundToInt

/**
 * Módulo simulado de cálculo de emisiones evitadas (dataset ficticio del caso).
 * Cada factor representa los kg de CO2e que se evitan al vender una unidad
 * de excedente en vez de desecharla y fabricar una nueva.
 */
object Co2Calculator {

    private val factoresPorCategoria = mapOf(
        "Alimentos" to 2.5,
        "Despensa" to 1.8,
        "Hogar y Muebles" to 25.0,
        "Juguetería y Bebés" to 4.0,
        "Limpieza" to 1.2,
        "Mascotas" to 3.0,
        "Moda y Calzado" to 8.0,
        "Tecnología" to 30.0,
        "Otros" to 2.0
    )

    private const val FACTOR_POR_DEFECTO = 2.0

    /** Un auto promedio emite ~0,12 kg de CO2 por km recorrido. */
    private const val KG_CO2_POR_KM_AUTO = 0.12

    /** Un árbol adulto absorbe ~21 kg de CO2 al año. */
    private const val KG_CO2_ARBOL_ANIO = 21.0

    fun factorPorUnidad(categoria: String): Double =
        factoresPorCategoria[categoria] ?: FACTOR_POR_DEFECTO

    fun co2Evitado(co2PorUnidadKg: Double, cantidad: Int): Double {
        require(cantidad >= 0) { "La cantidad no puede ser negativa" }
        return co2PorUnidadKg * cantidad
    }

    fun kmEnAutoEquivalentes(kgCo2: Double): Int = (kgCo2 / KG_CO2_POR_KM_AUTO).roundToInt()

    fun co2TransporteAuto(distanciaKm: Double): Double {
        require(distanciaKm >= 0) { "La distancia no puede ser negativa" }
        return distanciaKm * KG_CO2_POR_KM_AUTO
    }

    fun diasDeArbolEquivalentes(kgCo2: Double): Int =
        (kgCo2 / KG_CO2_ARBOL_ANIO * 365).roundToInt()
}
