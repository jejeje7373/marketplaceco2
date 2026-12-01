package cl.costostock.vouchers.seguridad;

import java.time.Duration;
import java.time.Instant;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

/**
 * Crea un token con el rol SERVICIO, que dura un minuto, para cambiar el stock en ms-ofertas.
 * Ningún usuario tiene ese rol, así que la app no puede cambiar el stock por su cuenta.
 */
@Component
public class TokenInterno {

    private static final Duration DURACION = Duration.ofMinutes(1);

    private final JwtEncoder encoder;

    public TokenInterno(JwtEncoder encoder) {
        this.encoder = encoder;
    }

    public String crear() {
        Instant ahora = Instant.now();
        JwtClaimsSet datos = JwtClaimsSet.builder()
                .issuer("ms-vouchers")
                .subject("ms-vouchers")
                .claim("rol", "SERVICIO")
                .issuedAt(ahora)
                .expiresAt(ahora.plus(DURACION))
                .build();
        JwsHeader firma = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(firma, datos)).getTokenValue();
    }
}
