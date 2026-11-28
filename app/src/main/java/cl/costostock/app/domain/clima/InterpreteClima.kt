package cl.costostock.app.domain.clima

/** Clima actual en el punto de retiro, ya traducido para mostrarlo en la app. */
data class Clima(
    val temperatura: Double,
    val humedad: Int,
    val precipitacion: Double,
    val viento: Double,
    val codigo: Int
) {
    val descripcion: String get() = InterpreteClima.descripcion(codigo)
    val emoji: String get() = InterpreteClima.emoji(codigo)
}

/**
 * Traduce los códigos WMO que entrega Open-Meteo y genera un consejo para el retiro.
 * Es lógica pura (sin Android ni red), por eso se prueba fácilmente con pruebas unitarias.
 */
object InterpreteClima {

    fun descripcion(codigo: Int): String = when (codigo) {
        0 -> "Despejado"
        1, 2 -> "Parcialmente nublado"
        3 -> "Nublado"
        45, 48 -> "Neblina"
        51, 53, 55, 56, 57 -> "Llovizna"
        61, 63, 65, 66, 67, 80, 81, 82 -> "Lluvia"
        71, 73, 75, 77, 85, 86 -> "Nieve"
        95, 96, 99 -> "Tormenta eléctrica"
        else -> "Sin datos"
    }

    fun emoji(codigo: Int): String = when (codigo) {
        0 -> "☀️"
        1, 2 -> "⛅"
        3 -> "☁️"
        45, 48 -> "🌫️"
        in 51..67, in 80..82 -> "🌧️"
        in 71..77, 85, 86 -> "❄️"
        95, 96, 99 -> "⛈️"
        else -> "🌡️"
    }

    fun llueve(codigo: Int): Boolean = codigo in 51..67 || codigo in 80..82 || codigo in 95..99

    /** Consejo según el clima y el tipo de producto que se va a retirar. */
    fun recomendacion(clima: Clima, categoria: String): String = when {
        llueve(clima.codigo) -> "Está lloviendo: lleva una bolsa impermeable para tu retiro."
        clima.temperatura >= 27 && categoria == "Alimentos" ->
            "Hace calor: retira pronto y lleva un bolso térmico para los alimentos."
        clima.temperatura <= 8 -> "Hace frío: abrígate para ir a retirar."
        clima.viento >= 40 -> "Hay mucho viento: ten cuidado con productos grandes."
        else -> "Buen clima para ir a retirar tu compra."
    }
}
