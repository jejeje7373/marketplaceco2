package cl.costostock.app.data.remote

import cl.costostock.app.BuildConfig
import cl.costostock.app.data.remote.api.ClimaApiService
import cl.costostock.app.data.remote.api.OfertasApiService
import cl.costostock.app.data.remote.api.VouchersApiService
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Crea una instancia de Retrofit por cada servidor (cada uno tiene su propia URL base).
 * Las URLs vienen de BuildConfig (definidas en app/build.gradle.kts).
 */
object RetrofitClient {

    /** Cliente HTTP compartido: tiempos cortos para no dejar la app esperando si el servidor no está. */
    private val okHttp: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .addInterceptor(HttpLoggingInterceptor().apply {
                // en Logcat se ven las peticiones y respuestas (solo en la versión debug)
                level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY
                else HttpLoggingInterceptor.Level.NONE
            })
            .build()
    }

    private fun retrofit(urlBase: String): Retrofit =
        Retrofit.Builder()
            .baseUrl(urlBase)
            .client(okHttp)
            .addConverterFactory(GsonConverterFactory.create()) // JSON <-> clases Kotlin
            .build()

    /** Microservicio propio ms-ofertas. */
    val ofertas: OfertasApiService by lazy {
        retrofit(BuildConfig.API_OFERTAS_URL).create(OfertasApiService::class.java)
    }

    /** Microservicio propio ms-vouchers. */
    val vouchers: VouchersApiService by lazy {
        retrofit(BuildConfig.API_VOUCHERS_URL).create(VouchersApiService::class.java)
    }

    /** API externa Open-Meteo. */
    val clima: ClimaApiService by lazy {
        retrofit(BuildConfig.API_CLIMA_URL).create(ClimaApiService::class.java)
    }
}
