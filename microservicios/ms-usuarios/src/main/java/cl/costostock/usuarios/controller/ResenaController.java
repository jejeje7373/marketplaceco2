package cl.costostock.usuarios.controller;

import cl.costostock.usuarios.dto.ResenaRequest;
import cl.costostock.usuarios.dto.ResenaResponse;
import cl.costostock.usuarios.seguridad.UsuarioActual;
import cl.costostock.usuarios.service.ResenaService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * GET  /api/resenas  todas las calificaciones
 * POST /api/resenas  calificar una tienda donde se compró, o cambiar la calificación (comprador)
 */
@RestController
@RequestMapping("/api/resenas")
public class ResenaController {

    private final ResenaService service;

    public ResenaController(ResenaService service) {
        this.service = service;
    }

    @GetMapping
    public List<ResenaResponse> listar(@AuthenticationPrincipal Jwt token) {
        return service.listar(UsuarioActual.desde(token));
    }

    @PostMapping
    public ResenaResponse calificar(@Valid @RequestBody ResenaRequest request, @AuthenticationPrincipal Jwt token) {
        return service.calificar(request, UsuarioActual.desde(token), token.getTokenValue());
    }
}
