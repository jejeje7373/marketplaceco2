package cl.costostock.app.data.remote.api

import cl.costostock.app.data.remote.dto.CambioEstadoVoucherDto
import cl.costostock.app.data.remote.dto.CrearVoucherDto
import cl.costostock.app.data.remote.dto.VoucherDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

/** Servicio Retrofit del microservicio propio ms-vouchers (puerto 8082). */
interface VouchersApiService {

    @POST("api/vouchers")
    suspend fun crear(@Body voucher: CrearVoucherDto): VoucherDto

    /** Los vouchers de quien inició sesión (el servidor lo sabe por el token). */
    @GET("api/vouchers")
    suspend fun listar(): List<VoucherDto>

    @GET("api/vouchers/{codigo}")
    suspend fun obtener(@Path("codigo") codigo: String): VoucherDto

    @PATCH("api/vouchers/{codigo}/estado")
    suspend fun cambiarEstado(@Path("codigo") codigo: String, @Body estado: CambioEstadoVoucherDto): VoucherDto

    /** Anula el voucher y el servidor devuelve el stock a ms-ofertas. Responde 204. */
    @DELETE("api/vouchers/{codigo}")
    suspend fun anular(@Path("codigo") codigo: String): Response<Unit>
}
