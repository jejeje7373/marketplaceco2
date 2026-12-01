package cl.costostock.usuarios.client;

import cl.costostock.usuarios.exception.RecursoNoEncontradoException;
import cl.costostock.usuarios.exception.ServicioNoDisponibleException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Comunicación con ms-ofertas: al recibir una pregunta se averigua quién es el dueño de la oferta. */
@Component
public class OfertasClient {

    private final RestClient restClient;

    public OfertasClient(RestClient.Builder builder, @Value("${ofertas.url}") String url) {
        this.restClient = builder.baseUrl(url).build();
    }

    /** GET /api/ofertas/{id} */
    public OfertaRemota obtener(Long id) {
        try {
            return restClient.get().uri("/api/ofertas/{id}", id).retrieve().body(OfertaRemota.class);
        } catch (HttpClientErrorException e) {
            throw new RecursoNoEncontradoException("No existe la oferta " + id);
        } catch (RestClientException e) {
            throw new ServicioNoDisponibleException("El servicio de ofertas no está disponible");
        }
    }
}
