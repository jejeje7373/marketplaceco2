package cl.costostock.ofertas.controller;

import cl.costostock.ofertas.dto.CambioEstadoRequest;
import cl.costostock.ofertas.dto.CambioStockRequest;
import cl.costostock.ofertas.dto.OfertaRequest;
import cl.costostock.ofertas.dto.ReponerStockRequest;
import cl.costostock.ofertas.model.EstadoOferta;
import cl.costostock.ofertas.model.Oferta;
import cl.costostock.ofertas.seguridad.UsuarioActual;
import cl.costostock.ofertas.service.OfertaService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints REST de las ofertas (CRUD completo).
 *
 * Los permisos por rol están en SeguridadConfig.
 *
 * GET    /api/ofertas                      lista (filtros opcionales ?estado= y ?proveedorId=)
 * GET    /api/ofertas/{id}                 detalle
 * POST   /api/ofertas                      publicar (tienda aprobada)
 * PUT    /api/ofertas/{id}                 editar (tienda dueña)
 * PATCH  /api/ofertas/{id}/estado          aprobar / rechazar (administrador)
 * PATCH  /api/ofertas/{id}/stock/descontar lo usa ms-vouchers al vender
 * PATCH  /api/ofertas/stock/reponer        lo usa ms-vouchers al anular (varias ofertas, todo o nada)
 * DELETE /api/ofertas/{id}                 eliminar (tienda dueña)
 */
@RestController
@RequestMapping("/api/ofertas")
public class OfertaController {

    private final OfertaService service;

    public OfertaController(OfertaService service) {
        this.service = service;
    }

    @GetMapping
    public List<Oferta> listar(
            @RequestParam(required = false) EstadoOferta estado,
            @RequestParam(required = false) Long proveedorId,
            @AuthenticationPrincipal Jwt token) {
        UsuarioActual usuario = token != null ? UsuarioActual.desde(token) : null;
        return service.listar(estado, proveedorId, usuario);
    }

    @GetMapping("/{id}")
    public Oferta obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @PostMapping
    public ResponseEntity<Oferta> crear(@Valid @RequestBody OfertaRequest request,
                                        @AuthenticationPrincipal Jwt token) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(request, UsuarioActual.desde(token)));
    }

    @PutMapping("/{id}")
    public Oferta actualizar(@PathVariable Long id, @Valid @RequestBody OfertaRequest request,
                             @AuthenticationPrincipal Jwt token) {
        return service.actualizar(id, request, UsuarioActual.desde(token));
    }

    @PatchMapping("/{id}/estado")
    public Oferta cambiarEstado(@PathVariable Long id, @Valid @RequestBody CambioEstadoRequest request) {
        return service.cambiarEstado(id, request.estado());
    }

    @PatchMapping("/{id}/stock/descontar")
    public Oferta descontarStock(@PathVariable Long id, @Valid @RequestBody CambioStockRequest request) {
        return service.descontarStock(id, request.cantidad());
    }

    @PatchMapping("/stock/reponer")
    public ResponseEntity<Void> reponerStock(@Valid @RequestBody ReponerStockRequest request) {
        service.reponerStock(request.items());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id, @AuthenticationPrincipal Jwt token) {
        service.eliminar(id, UsuarioActual.desde(token));
        return ResponseEntity.noContent().build();
    }
}
