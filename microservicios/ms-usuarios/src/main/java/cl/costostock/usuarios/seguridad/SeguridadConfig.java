package cl.costostock.usuarios.seguridad;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

/**
 * Spring Security revisa cada petición antes de que llegue al controlador:
 * 401 si falta el token o no es válido, y 403 si el rol no tiene permiso.
 */
@Configuration
public class SeguridadConfig {

    /** Las reglas se revisan de arriba hacia abajo y se usa la primera que coincide. */
    @Bean
    SecurityFilterChain seguridad(HttpSecurity http) throws Exception {
        AuthenticationEntryPoint sinToken = (request, response, e) ->
                responder(response, 401, "Tu sesión no es válida o venció. Inicia sesión de nuevo.");
        AccessDeniedHandler sinPermiso = (request, response, e) ->
                responder(response, 403, "Tu perfil no tiene permiso para hacer esto.");

        return http
                .authorizeHttpRequests(reglas -> reglas
                        .requestMatchers("/h2-console/**", "/error").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/registro").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/tiendas").permitAll()
                        .requestMatchers("/api/usuarios/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/resenas", "/api/preguntas").hasRole("COMPRADOR")
                        .requestMatchers(HttpMethod.PATCH, "/api/preguntas/*/estado").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/preguntas/*/respuesta").hasRole("PROVEEDOR")
                        .anyRequest().hasAnyRole("COMPRADOR", "PROVEEDOR", "ADMIN", "PENDIENTE"))
                .oauth2ResourceServer(servidor -> servidor
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(rolDelToken()))
                        .authenticationEntryPoint(sinToken)
                        .accessDeniedHandler(sinPermiso))
                .exceptionHandling(e -> e.authenticationEntryPoint(sinToken).accessDeniedHandler(sinPermiso))
                // Sin cookies ni sesiones en el servidor: todo viene en el token, por eso CSRF no aplica
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(AbstractHttpConfigurer::disable)
                .headers(h -> h.frameOptions(HeadersConfigurer.FrameOptionsConfig::sameOrigin)) // consola H2
                .build();
    }

    /** Usa el dato "rol" del token como rol de Spring (ADMIN pasa a ser ROLE_ADMIN). */
    private JwtAuthenticationConverter rolDelToken() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("rol");
        roles.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter conversor = new JwtAuthenticationConverter();
        conversor.setJwtGrantedAuthoritiesConverter(roles);
        return conversor;
    }

    private static void responder(HttpServletResponse response, int codigo, String mensaje) throws IOException {
        response.setStatus(codigo);
        response.setContentType("application/json;charset=UTF-8");
        String limpio = mensaje.replace("\\", "\\\\").replace("\"", "\\\"");
        response.getWriter().write("{\"error\":\"" + limpio + "\"}");
    }

    private static SecretKey clave(String secreto) {
        byte[] bytes = secreto == null ? new byte[0] : secreto.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("jwt.secreto debe tener al menos 32 bytes para HS256");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    /** Comprueba la firma y el vencimiento de cada token. */
    @Bean
    JwtDecoder jwtDecoder(@Value("${jwt.secreto}") String secreto) {
        return NimbusJwtDecoder.withSecretKey(clave(secreto)).macAlgorithm(MacAlgorithm.HS256).build();
    }

    /** Firma los tokens nuevos (lo usa TokenService). */
    @Bean
    JwtEncoder jwtEncoder(@Value("${jwt.secreto}") String secreto) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(clave(secreto)));
    }

    /** BCrypt agrega un valor aleatorio a cada contraseña y es lento a propósito. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
