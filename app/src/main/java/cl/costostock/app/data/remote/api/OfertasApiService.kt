package cl.costostock.app.data.remote.api

import cl.costostock.app.data.remote.dto.CambioEstadoOfertaDto
import cl.costostock.app.data.remote.dto.OfertaDto
import cl.costostock.app.data.remote.dto.OfertaRequestDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/**
 * Servicio Retrofit del microservicio propio ms-ofertas (puerto 8081).
 * Retrofit genera la implementación: cada función es una petición HTTP.
 */
interface OfertasApiService {

    @GET("api/ofertas")
    suspend fun listar(): List<OfertaDto>

    @GET("api/ofertas/{id}")
    suspend fun obtener(@Path("id") id: Long): OfertaDto

    @POST("api/ofertas")
    suspend fun crear(@Body oferta: OfertaRequestDto): OfertaDto

    @PUT("api/ofertas/{id}")
    suspend fun actualizar(@Path("id") id: Long, @Body oferta: OfertaRequestDto): OfertaDto

    @PATCH("api/ofertas/{id}/estado")
    suspend fun cambiarEstado(@Path("id") id: Long, @Body estado: CambioEstadoOfertaDto): OfertaDto

    /** Responde 204 sin cuerpo, por eso se usa Response<Unit>. */
    @DELETE("api/ofertas/{id}")
    suspend fun eliminar(@Path("id") id: Long): Response<Unit>
}
