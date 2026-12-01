package cl.costostock.usuarios.controller;

import cl.costostock.usuarios.dto.LoginRequest;
import cl.costostock.usuarios.dto.RegistroRequest;
import cl.costostock.usuarios.dto.SesionResponse;
import cl.costostock.usuarios.seguridad.UsuarioActual;
import cl.costostock.usuarios.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * POST /api/auth/registro  crear una cuenta (público)
 * POST /api/auth/login     iniciar sesión (público)
 * GET  /api/auth/sesion    renovar el token y los datos de la cuenta
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    @PostMapping("/registro")
    public ResponseEntity<SesionResponse> registrar(@Valid @RequestBody RegistroRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.registrar(request));
    }

    @PostMapping("/login")
    public SesionResponse login(@Valid @RequestBody LoginRequest request) {
        return service.login(request);
    }

    @GetMapping("/sesion")
    public SesionResponse sesion(@AuthenticationPrincipal Jwt token) {
        return service.renovar(UsuarioActual.desde(token).id());
    }
}
