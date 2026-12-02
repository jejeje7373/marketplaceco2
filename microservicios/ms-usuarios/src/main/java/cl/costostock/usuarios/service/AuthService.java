package cl.costostock.usuarios.service;

import cl.costostock.usuarios.dto.LoginRequest;
import cl.costostock.usuarios.dto.RegistroRequest;
import cl.costostock.usuarios.dto.SesionResponse;
import cl.costostock.usuarios.dto.UsuarioResponse;
import cl.costostock.usuarios.exception.CredencialesInvalidasException;
import cl.costostock.usuarios.exception.ReglaNegocioException;
import cl.costostock.usuarios.model.Rol;
import cl.costostock.usuarios.model.Usuario;
import cl.costostock.usuarios.repository.UsuarioRepository;
import cl.costostock.usuarios.seguridad.TokenService;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/** Registro, inicio de sesión y renovación del token. */
@Service
public class AuthService {

    /** BCrypt admite contraseñas de hasta 72 bytes (las letras con tilde ocupan 2). */
    private static final int MAX_BYTES_BCRYPT = 72;

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    public AuthService(UsuarioRepository repository, PasswordEncoder passwordEncoder, TokenService tokenService) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    public SesionResponse login(LoginRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > MAX_BYTES_BCRYPT) {
            throw new CredencialesInvalidasException("Correo o contraseña incorrectos");
        }
        Usuario usuario = repository.findByEmail(normalizar(request.email())).orElse(null);
        if (usuario == null || !passwordEncoder.matches(request.password(), usuario.getPasswordHash())) {
            // el mismo mensaje en ambos casos, para no revelar qué correos están registrados
            throw new CredencialesInvalidasException("Correo o contraseña incorrectos");
        }
        return sesionDe(usuario);
    }

    /** El administrador no se puede registrar: solo existe la cuenta de los datos iniciales. */
    public SesionResponse registrar(RegistroRequest request) {
        if (request.rol() == Rol.ADMIN) {
            throw new ReglaNegocioException("Solo puedes registrarte como comprador o proveedor");
        }
        if (request.password().getBytes(StandardCharsets.UTF_8).length > MAX_BYTES_BCRYPT) {
            throw new ReglaNegocioException("La contraseña es demasiado larga");
        }
        String email = normalizar(request.email());
        if (repository.existsByEmail(email)) {
            throw new ReglaNegocioException("Ese correo ya está registrado");
        }
        Usuario usuario = new Usuario();
        usuario.setNombre(request.nombre().trim());
        usuario.setEmail(email);
        usuario.setTelefono(request.telefono());
        usuario.setPasswordHash(passwordEncoder.encode(request.password()));
        usuario.setRol(request.rol());
        if (request.rol() == Rol.PROVEEDOR) {
            copiarTienda(request, usuario);
            usuario.setAprobado(false); // espera que el administrador la valide
        }
        try {
            return sesionDe(repository.saveAndFlush(usuario));
        } catch (DataIntegrityViolationException e) {
            // dos registros con el mismo correo al mismo tiempo: la columna única rechaza el segundo
            throw new ReglaNegocioException("Ese correo ya está registrado");
        }
    }

    /** Entrega un token nuevo con los datos actuales (por ejemplo, si la tienda ya fue aprobada). */
    public SesionResponse renovar(Long usuarioId) {
        return repository.findById(usuarioId)
                .map(this::sesionDe)
                .orElseThrow(() -> new CredencialesInvalidasException("Tu cuenta ya no existe"));
    }

    private void copiarTienda(RegistroRequest r, Usuario u) {
        if (r.nombreComercial() == null || r.nombreComercial().trim().length() < 3) {
            throw new ReglaNegocioException("El nombre de la tienda debe tener al menos 3 caracteres");
        }
        if (!Rut.esValido(r.rut())) {
            throw new ReglaNegocioException("El RUT de la empresa no es válido");
        }
        if (r.direccion() == null || r.direccion().trim().length() < 5
                || r.direccion().chars().noneMatch(Character::isDigit)) {
            throw new ReglaNegocioException("La dirección de la tienda debe incluir la numeración");
        }
        if (!RegionValparaiso.esComuna(r.comuna()) || r.latitud() == null || r.longitud() == null
                || !RegionValparaiso.contiene(r.latitud(), r.longitud())) {
            throw new ReglaNegocioException("La tienda debe estar en la Región de Valparaíso");
        }
        u.setNombreComercial(r.nombreComercial().trim());
        u.setRut(r.rut().trim());
        u.setDireccion(r.direccion().trim());
        u.setComuna(r.comuna());
        u.setLatitud(r.latitud());
        u.setLongitud(r.longitud());
    }

    private SesionResponse sesionDe(Usuario usuario) {
        return new SesionResponse(tokenService.crear(usuario), UsuarioResponse.desde(usuario));
    }

    private String normalizar(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
