package cl.costostock.usuarios.seguridad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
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
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Prueba de integración con una base H2 en memoria y los datos iniciales:
 * inicia sesión de verdad y usa el token que entrega el login.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:seguridad-usuarios;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class SeguridadTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtDecoder decoder;

    @Value("${jwt.secreto}")
    private String secreto;

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder peticion, String cuerpo) {
        return peticion.contentType(MediaType.APPLICATION_JSON).content(cuerpo);
    }

    private String login(String email, String password) throws Exception {
        String respuesta = mvc.perform(json(post("/api/auth/login"),
                        "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertFalse(respuesta.contains("passwordHash")); // el hash nunca sale del servidor
        return objectMapper.readTree(respuesta).get("token").asText();
    }

    @Test
    void los_datos_iniciales_usan_los_mismos_ids_que_las_ofertas() throws Exception {
        assertEquals("1", decoder.decode(login("comprador@costostock.cl", "Comprador123")).getSubject());
        assertEquals("8", decoder.decode(login("proveedor@costostock.cl", "Proveedor123")).getSubject());
        assertEquals("14", decoder.decode(login("frutos@costostock.cl", "Proveedor123")).getSubject());
    }

    @Test
    void el_token_lleva_el_rol_y_una_tienda_sin_aprobar_queda_como_pendiente() throws Exception {
        assertEquals("ADMIN", decoder.decode(login("admin@costostock.cl", "Admin1234")).getClaimAsString("rol"));
        assertEquals("PENDIENTE",
                decoder.decode(login("petworld@costostock.cl", "Proveedor123")).getClaimAsString("rol"));
    }

    @Test
    void una_clave_incorrecta_responde_401() throws Exception {
        mvc.perform(json(post("/api/auth/login"), "{\"email\":\"admin@costostock.cl\",\"password\":\"mala\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Correo o contraseña incorrectos"));
    }

    @Test
    void las_tiendas_son_publicas_pero_sin_datos_privados() throws Exception {
        String tiendas = mvc.perform(get("/api/tiendas"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode primera = objectMapper.readTree(tiendas).get(0);
        assertFalse(primera.has("email"));
        assertFalse(primera.has("telefono"));
        assertFalse(primera.has("rut"));
    }

    @Test
    void sin_token_no_se_ven_cuentas_resenas_ni_preguntas() throws Exception {
        for (String url : new String[]{"/api/usuarios/pendientes", "/api/resenas", "/api/preguntas", "/api/auth/sesion"}) {
            mvc.perform(get(url)).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.error").exists());
        }
    }

    @Test
    void solo_el_administrador_valida_proveedores_y_modera_preguntas() throws Exception {
        String tienda = "Bearer " + login("proveedor@costostock.cl", "Proveedor123");
        String comprador = "Bearer " + login("comprador@costostock.cl", "Comprador123");
        for (String token : new String[]{tienda, comprador}) {
            mvc.perform(get("/api/usuarios/pendientes").header("Authorization", token)).andExpect(status().isForbidden());
            mvc.perform(patch("/api/usuarios/15/aprobar").header("Authorization", token)).andExpect(status().isForbidden());
            mvc.perform(delete("/api/usuarios/15").header("Authorization", token)).andExpect(status().isForbidden());
            mvc.perform(json(patch("/api/preguntas/2/estado"), "{\"estado\":\"APROBADA\"}").header("Authorization", token))
                    .andExpect(status().isForbidden());
        }
        mvc.perform(get("/api/usuarios/pendientes")
                        .header("Authorization", "Bearer " + login("admin@costostock.cl", "Admin1234")))
                .andExpect(status().isOk());
    }

    @Test
    void al_aprobar_una_tienda_su_token_renovado_ya_permite_publicar() throws Exception {
        String cuerpo = """
                {"nombre":"Rosa Vera","email":"rosa@correo.cl","telefono":"+56912345678","password":"Clave1234",
                 "rol":"PROVEEDOR","nombreComercial":"Panadería Rosa","rut":"76.123.456-0",
                 "direccion":"Av. Libertad 500","comuna":"Viña del Mar","latitud":-33.0150,"longitud":-71.5510}
                """;
        JsonNode sesion = objectMapper.readTree(mvc.perform(json(post("/api/auth/registro"), cuerpo))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
        String tokenTienda = sesion.get("token").asText();
        assertEquals("PENDIENTE", decoder.decode(tokenTienda).getClaimAsString("rol"));

        mvc.perform(patch("/api/usuarios/" + sesion.get("usuario").get("id").asLong() + "/aprobar")
                        .header("Authorization", "Bearer " + login("admin@costostock.cl", "Admin1234")))
                .andExpect(status().isOk());

        String renovada = mvc.perform(get("/api/auth/sesion").header("Authorization", "Bearer " + tokenTienda))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String tokenNuevo = objectMapper.readTree(renovada).get("token").asText();
        assertEquals("PROVEEDOR", decoder.decode(tokenNuevo).getClaimAsString("rol"));
        assertEquals("Panadería Rosa", decoder.decode(tokenNuevo).getClaimAsString("nombre"));
    }

    @Test
    void el_registro_valida_los_datos_y_no_permite_crear_administradores() throws Exception {
        mvc.perform(json(post("/api/auth/registro"), "{\"nombre\":\"A\",\"email\":\"malo\",\"rol\":\"COMPRADOR\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.email").exists())
                .andExpect(jsonPath("$.campos.password").exists());
        mvc.perform(json(post("/api/auth/registro"), """
                        {"nombre":"Intruso","email":"intruso@correo.cl","telefono":"+56912345678",
                         "password":"Clave1234","rol":"ADMIN"}
                        """))
                .andExpect(status().isConflict());
    }

    @Test
    void el_token_interno_servicio_es_rechazado_con_403_y_no_causa_500() throws Exception {
        Instant ahora = Instant.now();
        JwtClaimsSet datos = JwtClaimsSet.builder()
                .issuer("ms-vouchers").subject("ms-vouchers").claim("rol", "SERVICIO")
                .issuedAt(ahora).expiresAt(ahora.plusSeconds(60)).build();
        SecretKeySpec llave = new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        String tokenServicio = "Bearer " + new NimbusJwtEncoder(new ImmutableSecret<>(llave))
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), datos))
                .getTokenValue();

        for (String url : new String[]{"/api/auth/sesion", "/api/resenas", "/api/preguntas"}) {
            mvc.perform(get(url).header("Authorization", tokenServicio))
                    .andExpect(status().isForbidden());
        }
    }
}
