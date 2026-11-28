package cl.costostock.app.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * Respuesta de la API externa Open-Meteo (GET /v1/forecast).
 * Ejemplo: {"current": {"temperature_2m": 17.3, "weather_code": 3, ...}}
 * @SerializedName conecta el nombre del JSON con un nombre en español.
 */
data class ClimaResponseDto(
    val current: ClimaActualDto?
)

data class ClimaActualDto(
    @SerializedName("temperature_2m") val temperatura: Double,
    @SerializedName("relative_humidity_2m") val humedad: Int,
    @SerializedName("precipitation") val precipitacion: Double,
    @SerializedName("weather_code") val codigo: Int,
    @SerializedName("wind_speed_10m") val viento: Double
)
