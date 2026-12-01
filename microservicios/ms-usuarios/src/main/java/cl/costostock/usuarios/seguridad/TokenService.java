package cl.costostock.usuarios.seguridad;

import cl.costostock.usuarios.model.Rol;
import cl.costostock.usuarios.model.Usuario;
import java.time.Duration;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/**
 * Crea el token JWT que la app envía en cada petición. Lleva el id, el nombre, el rol y la fecha
 * de vencimiento. Va firmado: si alguien lo modifica, los microservicios lo rechazan.
 */
@Service
public class TokenService {

    /** Rol de una tienda sin aprobar: ms-ofertas exige PROVEEDOR, así que no puede publicar. */
    static final String ROL_PENDIENTE = "PENDIENTE";

    private final JwtEncoder encoder;
    private final Duration duracion;

    public TokenService(JwtEncoder encoder, @Value("${jwt.duracion-horas}") long horas) {
        this.encoder = encoder;
        this.duracion = Duration.ofHours(horas);
    }

    public String crear(Usuario usuario) {
        Instant ahora = Instant.now();
        JwtClaimsSet datos = JwtClaimsSet.builder()
                .issuer("ms-usuarios")
                .subject(String.valueOf(usuario.getId()))
                .claim("nombre", usuario.nombrePublico())
                .claim("rol", rolDe(usuario))
                .issuedAt(ahora)
                .expiresAt(ahora.plus(duracion))
                .build();
        JwsHeader firma = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(firma, datos)).getTokenValue();
    }

    private String rolDe(Usuario usuario) {
        boolean sinAprobar = usuario.getRol() == Rol.PROVEEDOR && !usuario.isAprobado();
        return sinAprobar ? ROL_PENDIENTE : usuario.getRol().name();
    }
}
