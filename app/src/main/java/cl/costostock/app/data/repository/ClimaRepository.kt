package cl.costostock.app.data.repository

import cl.costostock.app.data.remote.ErrorRemoto
import cl.costostock.app.data.remote.api.ClimaApiService
import cl.costostock.app.data.remote.llamarApi
import cl.costostock.app.domain.clima.Clima

/**
 * API externa: consulta el clima en Open-Meteo. No guarda nada en Room ni toca los microservicios,
 * solo entrega el dato para mostrarlo en pantalla.
 */
class ClimaRepository(private val api: ClimaApiService) {

    suspend fun climaActual(latitud: Double, longitud: Double): Result<Clima> = llamarApi {
        val actual = api.climaActual(latitud, longitud).current
            ?: throw ErrorRemoto("El servicio de clima no envió datos")
        Clima(
            temperatura = actual.temperatura,
            humedad = actual.humedad,
            precipitacion = actual.precipitacion,
            viento = actual.viento,
            codigo = actual.codigo
        )
    }
}
