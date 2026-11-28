package cl.costostock.app.domain

import cl.costostock.app.domain.clima.Clima
import cl.costostock.app.domain.clima.InterpreteClima
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Traducción de los códigos WMO de Open-Meteo y consejo para el retiro. */
class InterpreteClimaTest {

    private fun clima(codigo: Int = 0, temperatura: Double = 18.0, viento: Double = 10.0) =
        Clima(temperatura, 60, 0.0, viento, codigo)

    @Test
    fun describe_los_codigos_wmo() {
        assertEquals("Despejado", InterpreteClima.descripcion(0))
        assertEquals("Parcialmente nublado", InterpreteClima.descripcion(2))
        assertEquals("Nublado", InterpreteClima.descripcion(3))
        assertEquals("Neblina", InterpreteClima.descripcion(45))
        assertEquals("Llovizna", InterpreteClima.descripcion(53))
        assertEquals("Lluvia", InterpreteClima.descripcion(63))
        assertEquals("Nieve", InterpreteClima.descripcion(73))
        assertEquals("Tormenta eléctrica", InterpreteClima.descripcion(95))
        assertEquals("Sin datos", InterpreteClima.descripcion(4))
    }

    @Test
    fun emoji_segun_el_clima() {
        listOf(0 to "☀️", 1 to "⛅", 3 to "☁️", 48 to "🌫️", 61 to "🌧️", 71 to "❄️", 99 to "⛈️", 4 to "🌡️")
            .forEach { (codigo, emoji) -> assertEquals(emoji, InterpreteClima.emoji(codigo)) }
        assertEquals("☀️", clima().emoji)
        assertEquals("Despejado", clima().descripcion)
    }

    @Test
    fun detecta_lluvia() {
        assertTrue(InterpreteClima.llueve(61))
        assertTrue(InterpreteClima.llueve(81))
        assertFalse(InterpreteClima.llueve(3))
    }

    @Test
    fun recomendacion_para_el_retiro() {
        assertTrue(InterpreteClima.recomendacion(clima(codigo = 63), "Tecnología").contains("lloviendo"))
        assertTrue(InterpreteClima.recomendacion(clima(temperatura = 30.0), "Alimentos").contains("bolso térmico"))
        assertTrue(InterpreteClima.recomendacion(clima(temperatura = 5.0), "Alimentos").contains("frío"))
        assertTrue(InterpreteClima.recomendacion(clima(viento = 50.0), "Hogar y Muebles").contains("viento"))
        assertEquals("Buen clima para ir a retirar tu compra.", InterpreteClima.recomendacion(clima(), "Alimentos"))
    }
}
