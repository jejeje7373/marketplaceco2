package cl.costostock.app.domain

import cl.costostock.app.domain.co2.Co2Calculator
import cl.costostock.app.model.Coordenada
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Co2CalculatorTest {

    @Test
    fun factor_por_categoria_y_por_defecto() {
        assertEquals(30.0, Co2Calculator.factorPorUnidad("Tecnología"), 0.001)
        assertEquals(2.0, Co2Calculator.factorPorUnidad("Categoría inexistente"), 0.001)
    }

    @Test
    fun co2_evitado_multiplica_por_cantidad() {
        assertEquals(7.5, Co2Calculator.co2Evitado(2.5, 3), 0.001)
        assertEquals(0.0, Co2Calculator.co2Evitado(2.5, 0), 0.001)
    }

    @Test(expected = IllegalArgumentException::class)
    fun cantidad_negativa_no_permitida() {
        Co2Calculator.co2Evitado(2.5, -1)
    }

    @Test
    fun equivalencias() {
        assertEquals(100, Co2Calculator.kmEnAutoEquivalentes(12.0))
        assertEquals(365, Co2Calculator.diasDeArbolEquivalentes(21.0))
    }

    @Test
    fun distancia_entre_vina_y_valparaiso_es_cercana() {
        val vina = Coordenada(-33.0245, -71.5518)
        val valpo = Coordenada(-33.0472, -71.6127)
        val km = Geo.distanciaKm(vina, valpo)
        assertTrue("distancia: $km", km in 5.0..7.0)
        assertEquals(0.0, Geo.distanciaKm(vina, vina), 0.0001)
    }

    @Test
    fun transporte_en_auto_proporcional_y_no_negativo() {
        assertEquals(0.24, Co2Calculator.co2TransporteAuto(2.0), 0.0001)
        assertEquals(0.0, Co2Calculator.co2TransporteAuto(0.0), 0.0001)
        assertTrue(runCatching { Co2Calculator.co2TransporteAuto(-1.0) }.exceptionOrNull() is IllegalArgumentException)
    }
}
