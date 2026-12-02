package cl.costostock.ofertas.seguridad;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Prueba los permisos con tokens firmados de verdad, Spring Security y una base H2 en memoria.
 * La oferta 1 es de la tienda 8 y la 6, de la tienda 9 (datos iniciales).
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:seguridad-ofertas;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class SeguridadTest {

    @Autowired
    private MockMvc mvc;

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

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder peticion, String cuerpo) {
        return peticion.contentType(MediaType.APPLICATION_JSON).content(cuerpo);
    }

    /** Intenta publicar a nombre de la tienda 14 y con otro estado: el servidor debe ignorarlo. */
    private String ofertaConDuenoFalso() {
        return """
                {"proveedorId":14,"nombreProveedor":"Otra tienda","estado":"PENDIENTE","nombre":"Queso fresco",
                 "descripcion":"Queso que vence en dos días","categoria":"Alimentos","precioOriginal":5000,
                 "precioOferta":2500,"stock":5,"vigenciaHasta":%d,"puntoRetiro":"Av. Libertad 1150",
                 "comuna":"Viña del Mar","latitud":-33.0128,"longitud":-71.5502,
                 "imagen":"categoria:Alimentos","co2PorUnidadKg":2.5}
                """.formatted(System.currentTimeMillis() + 3_600_000L);
    }

    @Test
    void ver_ofertas_es_publico() throws Exception {
        mvc.perform(get("/api/ofertas")).andExpect(status().isOk());
        mvc.perform(get("/api/ofertas/1")).andExpect(status().isOk());
        mvc.perform(get("/api/ofertas?estado=PENDIENTE")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/ofertas?estado=PENDIENTE").header("Authorization", token(2, "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void sin_token_no_se_puede_modificar_nada() throws Exception {
        mvc.perform(json(post("/api/ofertas"), ofertaConDuenoFalso()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").exists());
        mvc.perform(delete("/api/ofertas/1")).andExpect(status().isUnauthorized());
        mvc.perform(json(patch("/api/ofertas/1/estado"), "{\"estado\":\"APROBADA\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void un_token_vencido_o_firmado_con_otra_clave_se_rechaza() throws Exception {
        String vencido = token(secreto, 8, "PROVEEDOR", Instant.now().minusSeconds(600));
        String falso = token("otra-clave-de-mas-de-treinta-y-dos-caracteres", 8, "PROVEEDOR",
                Instant.now().plusSeconds(600));

        mvc.perform(delete("/api/ofertas/1").header("Authorization", vencido)).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/ofertas/1").header("Authorization", falso)).andExpect(status().isUnauthorized());
    }

    @Test
    void la_oferta_queda_a_nombre_de_la_tienda_del_token() throws Exception {
        mvc.perform(json(post("/api/ofertas"), ofertaConDuenoFalso()).header("Authorization", token(8, "PROVEEDOR")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.proveedorId").value(8))
                .andExpect(jsonPath("$.nombreProveedor").value("Prueba"))
                .andExpect(jsonPath("$.estado").value("APROBADA"));
    }

    @Test
    void ni_un_comprador_ni_una_tienda_sin_aprobar_pueden_publicar() throws Exception {
        for (String rol : new String[]{"COMPRADOR", "PENDIENTE", "ADMIN"}) {
            mvc.perform(json(post("/api/ofertas"), ofertaConDuenoFalso()).header("Authorization", token(1, rol)))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void una_tienda_no_puede_modificar_las_ofertas_de_otra() throws Exception {
        mvc.perform(json(put("/api/ofertas/6"), ofertaConDuenoFalso()).header("Authorization", token(8, "PROVEEDOR")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Solo puedes modificar tus propias ofertas"));
        mvc.perform(delete("/api/ofertas/6").header("Authorization", token(8, "PROVEEDOR")))
                .andExpect(status().isForbidden());
    }

    @Test
    void solo_el_administrador_modera_las_ofertas() throws Exception {
        String cuerpo = "{\"estado\":\"APROBADA\"}";
        mvc.perform(json(patch("/api/ofertas/9/estado"), cuerpo).header("Authorization", token(9, "PROVEEDOR")))
                .andExpect(status().isForbidden());
        mvc.perform(json(patch("/api/ofertas/9/estado"), cuerpo).header("Authorization", token(2, "ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void solo_otro_microservicio_puede_cambiar_el_stock() throws Exception {
        String descontar = "{\"cantidad\":1}";
        String reponer = "{\"items\":[{\"ofertaId\":2,\"cantidad\":1}]}";
        for (String rol : new String[]{"COMPRADOR", "PROVEEDOR", "ADMIN"}) {
            mvc.perform(json(patch("/api/ofertas/2/stock/descontar"), descontar).header("Authorization", token(8, rol)))
                    .andExpect(status().isForbidden());
            mvc.perform(json(patch("/api/ofertas/stock/reponer"), reponer).header("Authorization", token(8, rol)))
                    .andExpect(status().isForbidden());
        }
        mvc.perform(json(patch("/api/ofertas/2/stock/descontar"), descontar).header("Authorization", token(0, "SERVICIO")))
                .andExpect(status().isOk());
        mvc.perform(json(patch("/api/ofertas/stock/reponer"), reponer).header("Authorization", token(0, "SERVICIO")))
                .andExpect(status().isNoContent());
    }
}
