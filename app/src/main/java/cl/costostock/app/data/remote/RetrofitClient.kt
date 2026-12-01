package cl.costostock.app.data.remote

import cl.costostock.app.BuildConfig
import cl.costostock.app.data.remote.api.ClimaApiService
import cl.costostock.app.data.remote.api.OfertasApiService
import cl.costostock.app.data.remote.api.UsuariosApiService
import cl.costostock.app.data.remote.api.VouchersApiService
import cl.costostock.app.data.session.SessionManager
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Crea una instancia de Retrofit por cada servidor (cada uno tiene su propia URL base).
 * Las URLs vienen de BuildConfig (definidas en app/build.gradle.kts).
 */
class RetrofitClient(session: SessionManager) {

    /** Cliente HTTP base: tiempos cortos para no dejar la app esperando si el servidor no está. */
    private val clienteBase = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    /** El token se envía solo a los microservicios propios, nunca a la API externa de clima. */
    private val clientePropio = clienteBase.newBuilder()
        .addInterceptor(AutenticacionInterceptor(session))
        .build()

    /** Microservicio propio ms-ofertas. */
    val ofertas: OfertasApiService = crear(BuildConfig.API_OFERTAS_URL, clientePropio)

    /** Microservicio propio ms-vouchers. */
    val vouchers: VouchersApiService = crear(BuildConfig.API_VOUCHERS_URL, clientePropio)

    /** Microservicio propio ms-usuarios. No se registra el cuerpo porque lleva contraseñas y tokens. */
    val usuarios: UsuariosApiService =
        crear(BuildConfig.API_USUARIOS_URL, clientePropio, HttpLoggingInterceptor.Level.BASIC)

    /** API externa Open-Meteo. */
    val clima: ClimaApiService = crear(BuildConfig.API_CLIMA_URL, clienteBase)

    private inline fun <reified T> crear(
        urlBase: String,
        cliente: OkHttpClient,
        detalle: HttpLoggingInterceptor.Level = HttpLoggingInterceptor.Level.BODY
    ): T = Retrofit.Builder()
        .baseUrl(urlBase)
        .client(cliente.newBuilder().addInterceptor(registro(detalle)).build())
        .addConverterFactory(GsonConverterFactory.create()) // JSON <-> clases Kotlin
        .build()
        .create(T::class.java)

    /** En Logcat se ven las peticiones y respuestas (solo en la versión debug), sin mostrar el token. */
    private fun registro(detalle: HttpLoggingInterceptor.Level) = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) detalle else HttpLoggingInterceptor.Level.NONE
        redactHeader("Authorization")
    }
}
