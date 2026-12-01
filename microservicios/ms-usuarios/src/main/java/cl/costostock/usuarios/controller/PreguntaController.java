package cl.costostock.usuarios.controller;

import cl.costostock.usuarios.dto.CambioEstadoRequest;
import cl.costostock.usuarios.dto.PreguntaRequest;
import cl.costostock.usuarios.dto.RespuestaRequest;
import cl.costostock.usuarios.model.Pregunta;
import cl.costostock.usuarios.seguridad.UsuarioActual;
import cl.costostock.usuarios.service.PreguntaService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * GET   /api/preguntas                 las aprobadas y las propias (el administrador ve todas)
 * POST  /api/preguntas                 preguntar sobre una oferta, máximo 2 (comprador)
 * PATCH /api/preguntas/{id}/estado     aprobar o rechazar (administrador)
 * PATCH /api/preguntas/{id}/respuesta  responder (solo la tienda que publicó la oferta)
 */
@RestController
@RequestMapping("/api/preguntas")
public class PreguntaController {

    private final PreguntaService service;

    public PreguntaController(PreguntaService service) {
        this.service = service;
    }

    @GetMapping
    public List<Pregunta> listar(@AuthenticationPrincipal Jwt token) {
        return service.listar(UsuarioActual.desde(token));
    }

    @PostMapping
    public ResponseEntity<Pregunta> preguntar(@Valid @RequestBody PreguntaRequest request,
                                              @AuthenticationPrincipal Jwt token) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.preguntar(request, UsuarioActual.desde(token)));
    }

    @PatchMapping("/{id}/estado")
    public Pregunta moderar(@PathVariable Long id, @Valid @RequestBody CambioEstadoRequest request) {
        return service.moderar(id, request.estado());
    }

    @PatchMapping("/{id}/respuesta")
    public Pregunta responder(@PathVariable Long id, @Valid @RequestBody RespuestaRequest request,
                              @AuthenticationPrincipal Jwt token) {
        return service.responder(id, request.respuesta(), UsuarioActual.desde(token));
    }
}
