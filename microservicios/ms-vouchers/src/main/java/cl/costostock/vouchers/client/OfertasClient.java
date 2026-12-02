package cl.costostock.vouchers.client;

import cl.costostock.vouchers.exception.ReglaNegocioException;
import cl.costostock.vouchers.exception.ServicioNoDisponibleException;
import cl.costostock.vouchers.seguridad.TokenInterno;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Comunicación entre microservicios: ms-vouchers llama por HTTP a ms-ofertas
 * para leer el precio real de cada oferta y para descontar o reponer su stock.
 * Leer es público; para cambiar el stock se envía un token interno con el rol SERVICIO.
 */
@Component
public class OfertasClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final TokenInterno tokenInterno;

    public OfertasClient(RestClient.Builder builder, ObjectMapper objectMapper, TokenInterno tokenInterno,
                         @Value("${ofertas.url}") String ofertasUrl) {
        this.restClient = builder.baseUrl(ofertasUrl).build();
        this.objectMapper = objectMapper;
        this.tokenInterno = tokenInterno;
    }

    /** GET /api/ofertas/{id} */
    public OfertaRemota obtener(Long ofertaId) {
        return llamar(() -> restClient.get()
                .uri("/api/ofertas/{id}", ofertaId)
                .retrieve()
                .body(OfertaRemota.class));
    }

    /** PATCH /api/ofertas/{id}/stock/descontar */
    public OfertaRemota descontarStock(Long ofertaId, int cantidad) {
        return llamar(() -> restClient.patch()
                .uri("/api/ofertas/{id}/stock/descontar", ofertaId)
                .headers(h -> h.setBearerAuth(tokenInterno.crear()))
                .body(Map.of("cantidad", cantidad))
                .retrieve()
                .body(OfertaRemota.class));
    }

    /** PATCH /api/ofertas/stock/reponer: ms-ofertas repone todas las ofertas o ninguna. */
    public void reponerStock(Map<Long, Integer> cantidades) {
        List<Map<String, Object>> items = cantidades.entrySet().stream()
                .map(e -> Map.<String, Object>of("ofertaId", e.getKey(), "cantidad", e.getValue()))
                .toList();
        llamar(() -> restClient.patch()
                .uri("/api/ofertas/stock/reponer")
                .headers(h -> h.setBearerAuth(tokenInterno.crear()))
                .body(Map.of("items", items))
                .retrieve()
                .toBodilessEntity());
    }

    /** Traduce los errores HTTP de ms-ofertas a excepciones de este microservicio. */
    private <T> T llamar(java.util.function.Supplier<T> peticion) {
        try {
            return peticion.get();
        } catch (HttpClientErrorException.Unauthorized | HttpClientErrorException.Forbidden e) {
            // ms-ofertas rechazó el token interno: revisar que jwt.secreto sea igual en ambos
            throw new ServicioNoDisponibleException("El servicio de ofertas rechazó la conexión interna");
        } catch (HttpClientErrorException e) {
            // 404 o 409 de ms-ofertas: se reenvía su mensaje (por ejemplo "Solo quedan 2 unidades")
            throw new ReglaNegocioException(mensajeDe(e));
        } catch (RestClientException e) {
            // sin conexión, tiempo agotado o error interno (5xx) de ms-ofertas
            throw new ServicioNoDisponibleException("El servicio de ofertas no está disponible");
        }
    }

    private String mensajeDe(HttpClientErrorException e) {
        try {
            JsonNode cuerpo = objectMapper.readTree(e.getResponseBodyAsString());
            if (cuerpo.hasNonNull("error")) return cuerpo.get("error").asText();
        } catch (Exception ignorado) {
            // la respuesta no era JSON: se usa el mensaje genérico
        }
        return "La oferta no está disponible";
    }
}
