package cl.costostock.app.data.remote.api

import cl.costostock.app.data.remote.dto.CalificarDto
import cl.costostock.app.data.remote.dto.CambioEstadoPreguntaDto
import cl.costostock.app.data.remote.dto.LoginDto
import cl.costostock.app.data.remote.dto.PreguntaDto
import cl.costostock.app.data.remote.dto.PreguntarDto
import cl.costostock.app.data.remote.dto.RegistroDto
import cl.costostock.app.data.remote.dto.ResenaDto
import cl.costostock.app.data.remote.dto.ResponderDto
import cl.costostock.app.data.remote.dto.SesionDto
import cl.costostock.app.data.remote.dto.TiendaDto
import cl.costostock.app.data.remote.dto.UsuarioDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

/** Servicio Retrofit del microservicio propio ms-usuarios (puerto 8083). */
interface UsuariosApiService {

    // ---------- Cuenta ----------

    @POST("api/auth/login")
    suspend fun login(@Body datos: LoginDto): SesionDto

    @POST("api/auth/registro")
    suspend fun registrar(@Body datos: RegistroDto): SesionDto

    /** Entrega un token nuevo y los datos actuales de la cuenta. */
    @GET("api/auth/sesion")
    suspend fun sesion(): SesionDto

    // ---------- Tiendas y validación de proveedores ----------

    @GET("api/tiendas")
    suspend fun tiendas(): List<TiendaDto>

    @GET("api/usuarios/pendientes")
    suspend fun proveedoresPendientes(): List<UsuarioDto>

    @PATCH("api/usuarios/{id}/aprobar")
    suspend fun aprobarProveedor(@Path("id") id: Long): UsuarioDto

    /** Responde 204 sin cuerpo, por eso se usa Response<Unit>. */
    @DELETE("api/usuarios/{id}")
    suspend fun rechazarProveedor(@Path("id") id: Long): Response<Unit>

    // ---------- Calificaciones ----------

    @GET("api/resenas")
    suspend fun resenas(): List<ResenaDto>

    @POST("api/resenas")
    suspend fun calificar(@Body datos: CalificarDto): ResenaDto

    // ---------- Preguntas ----------

    @GET("api/preguntas")
    suspend fun preguntas(): List<PreguntaDto>

    @POST("api/preguntas")
    suspend fun preguntar(@Body datos: PreguntarDto): PreguntaDto

    @PATCH("api/preguntas/{id}/estado")
    suspend fun moderarPregunta(@Path("id") id: Long, @Body datos: CambioEstadoPreguntaDto): PreguntaDto

    @PATCH("api/preguntas/{id}/respuesta")
    suspend fun responder(@Path("id") id: Long, @Body datos: ResponderDto): PreguntaDto
}
