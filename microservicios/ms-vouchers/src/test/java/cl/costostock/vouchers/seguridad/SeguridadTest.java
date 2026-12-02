package cl.costostock.vouchers.seguridad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.costostock.vouchers.client.OfertaRemota;
import cl.costostock.vouchers.client.OfertasClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Permisos con tokens firmados de verdad y una base H2 en memoria. Solo se mockea ms-ofertas. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:seguridad-vouchers;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class SeguridadTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private TokenInterno tokenInterno;

    @Autowired
    private JwtDecoder decoder;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private OfertasClient ofertasClient;

    @Value("${jwt.secreto}")
    private String secreto;

    /** Firma un token como lo haría ms-usuarios. */
    private String token(String clave, long id, String rol, Instant vence) {
        JwtClaimsSet datos = JwtClaimsSet.builder()
                .subject(String.valueOf(id)).claim("nombre", "Prueba").claim("rol", rol)
                .issuedAt(vence.minusSeconds(3600)).expiresAt(vence).build();
        SecretKeySpec llave = new SecretKeySpec(clave.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        return "Bearer " + new NimbusJwtEncoder(new ImmutableSecret<>(llave))
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), datos))
                .getTokenValue();
    }

    private String token(long id, String rol) {
        return token(secreto, id, rol, Instant.now().plusSeconds(600));
    }

    /** El usuarioId del cuerpo es falso: el servidor debe usar el del token. */
    private MockHttpServletRequestBuilder comprar() {
        return post("/api/vouchers").contentType(MediaType.APPLICATION_JSON)
                .content("{\"usuarioId\":999,\"items\":[{\"ofertaId\":1,\"cantidad\":1}]}");
    }

    @Test
    void sin_token_no_hay_acceso() throws Exception {
        mvc.perform(get("/api/vouchers")).andExpect(status().isUnauthorized());
        mvc.perform(comprar()).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/vouchers/CS-ABCD-0001")).andExpect(status().isUnauthorized());
    }

    @Test
    void una_tienda_no_puede_comprar() throws Exception {
        mvc.perform(comprar().header("Authorization", token(8, "PROVEEDOR"))).andExpect(status().isForbidden());
    }

    @Test
    void la_compra_es_de_la_persona_del_token_y_nadie_mas_puede_verla_ni_anularla() throws Exception {
        when(ofertasClient.obtener(1L)).thenReturn(
                new OfertaRemota(1L, 8L, "Pan integral", 990, 30, "Av. Libertad 1150", "Viña del Mar", 2.5));

        String respuesta = mvc.perform(comprar().header("Authorization", token(1, "COMPRADOR")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuarioId").value(1))
                .andReturn().getResponse().getContentAsString();
        String url = "/api/vouchers/" + objectMapper.readTree(respuesta).get("codigo").asText();

        mvc.perform(get("/api/vouchers").header("Authorization", token(3, "COMPRADOR")))
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get(url).header("Authorization", token(3, "COMPRADOR"))).andExpect(status().isForbidden());
        mvc.perform(delete(url).header("Authorization", token(3, "COMPRADOR"))).andExpect(status().isForbidden());
        verify(ofertasClient, never()).reponerStock(anyMap());

        mvc.perform(delete(url).header("Authorization", token(1, "COMPRADOR"))).andExpect(status().isNoContent());
    }

    @Test
    void el_token_interno_tiene_el_rol_servicio_y_dura_poco() throws Exception {
        String bruto = tokenInterno.crear();
        Jwt interno = decoder.decode(bruto);

        assertEquals("SERVICIO", interno.getClaimAsString("rol"));
        assertTrue(interno.getExpiresAt().isBefore(Instant.now().plusSeconds(61)));
        // El token SERVICIO no debe poder consultar vouchers ni provocar HTTP 500
        mvc.perform(get("/api/vouchers").header("Authorization", "Bearer " + bruto))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/vouchers/CS-ABCD-0001").header("Authorization", "Bearer " + bruto))
                .andExpect(status().isForbidden());
    }

    @Test
    void un_proveedor_en_listar_solo_ve_sus_propios_items_y_no_el_id_del_comprador() throws Exception {
        when(ofertasClient.obtener(1L)).thenReturn(
                new OfertaRemota(1L, 8L, "Pan integral", 990, 30, "Av. Libertad 1150", "Viña del Mar", 2.5));
        when(ofertasClient.obtener(6L)).thenReturn(
                new OfertaRemota(6L, 9L, "Audífonos", 12000, 10, "Av. Libertad 500", "Viña del Mar", 30.0));

        String cuerpo = "{\"items\":[{\"ofertaId\":1,\"cantidad\":1},{\"ofertaId\":6,\"cantidad\":1}]}";
        String creado = mvc.perform(post("/api/vouchers").contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo).header("Authorization", token(1, "COMPRADOR")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String codigo = objectMapper.readTree(creado).get("codigo").asText();

        mvc.perform(get("/api/vouchers").header("Authorization", token(8, "PROVEEDOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].usuarioId").value(0))
                .andExpect(jsonPath("$[0].total").value(990))
                .andExpect(jsonPath("$[0].items.length()").value(1))
                .andExpect(jsonPath("$[0].items[0].proveedorId").value(8));

        mvc.perform(delete("/api/vouchers/" + codigo).header("Authorization", token(1, "COMPRADOR")))
                .andExpect(status().isNoContent());
    }
}
