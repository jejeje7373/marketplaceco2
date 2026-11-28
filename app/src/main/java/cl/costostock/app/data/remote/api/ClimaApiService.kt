package cl.costostock.app.data.remote.api

import cl.costostock.app.data.remote.dto.ClimaResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Servicio Retrofit de la API externa Open-Meteo (https://open-meteo.com).
 * Es pública y gratuita, no requiere API key. Se usa para mostrar el clima en el punto de retiro.
 *
 * Ejemplo: GET https://api.open-meteo.com/v1/forecast?latitude=-33.01&longitude=-71.55
 *          &current=temperature_2m,relative_humidity_2m,precipitation,weather_code,wind_speed_10m
 *          &timezone=America/Santiago
 */
interface ClimaApiService {

    @GET("v1/forecast")
    suspend fun climaActual(
        @Query("latitude") latitud: Double,
        @Query("longitude") longitud: Double,
        @Query("current") variables: String = "temperature_2m,relative_humidity_2m,precipitation,weather_code,wind_speed_10m",
        @Query("timezone") zonaHoraria: String = "America/Santiago"
    ): ClimaResponseDto
}
