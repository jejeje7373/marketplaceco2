package cl.costostock.usuarios.client;

import cl.costostock.usuarios.exception.RecursoNoEncontradoException;
import cl.costostock.usuarios.exception.ServicioNoDisponibleException;
import cl.costostock.usuarios.exception.SinPermisoException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Comunicación con ms-vouchers: antes de calificar se comprueba que la compra exista. */
@Component
public class VouchersClient {

    private final RestClient restClient;

    public VouchersClient(RestClient.Builder builder, @Value("${vouchers.url}") String url) {
        this.restClient = builder.baseUrl(url).build();
    }

    /**
     * GET /api/vouchers/{codigo}. Se reenvía el token de la persona, así ms-vouchers
     * solo responde si el voucher es suyo.
     */
    public VoucherRemoto obtener(String codigo, String token) {
        try {
            return restClient.get().uri("/api/vouchers/{codigo}", codigo)
                    .headers(h -> h.setBearerAuth(token))
                    .retrieve()
                    .body(VoucherRemoto.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new RecursoNoEncontradoException("No existe el voucher " + codigo);
        } catch (HttpClientErrorException e) {
            throw new SinPermisoException("Solo puedes calificar tus propias compras");
        } catch (RestClientException e) {
            throw new ServicioNoDisponibleException("El servicio de vouchers no está disponible");
        }
    }
}
