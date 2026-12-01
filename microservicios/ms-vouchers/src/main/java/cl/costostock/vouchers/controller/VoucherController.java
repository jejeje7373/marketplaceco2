package cl.costostock.vouchers.controller;

import cl.costostock.vouchers.dto.CambioEstadoRequest;
import cl.costostock.vouchers.dto.CrearVoucherRequest;
import cl.costostock.vouchers.dto.VoucherResponse;
import cl.costostock.vouchers.seguridad.UsuarioActual;
import cl.costostock.vouchers.service.VoucherService;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints REST de los vouchers (CRUD completo). Todos necesitan un token.
 * Solo el comprador puede retirar o anular su voucher.
 *
 * POST   /api/vouchers                   emitir voucher al pagar
 * GET    /api/vouchers                   los de quien consulta, según su token
 * GET    /api/vouchers/{codigo}          detalle
 * PATCH  /api/vouchers/{codigo}/estado   marcar como RETIRADO
 * DELETE /api/vouchers/{codigo}          anular (devuelve el stock)
 */
@RestController
@RequestMapping("/api/vouchers")
public class VoucherController {

    private final VoucherService service;

    public VoucherController(VoucherService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<VoucherResponse> crear(@Valid @RequestBody CrearVoucherRequest request,
                                                 @AuthenticationPrincipal Jwt token) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(request, UsuarioActual.desde(token)));
    }

    @GetMapping
    public List<VoucherResponse> listar(@AuthenticationPrincipal Jwt token) {
        return service.listar(UsuarioActual.desde(token));
    }

    @GetMapping("/{codigo}")
    public VoucherResponse obtener(@PathVariable String codigo, @AuthenticationPrincipal Jwt token) {
        return service.obtener(codigo, UsuarioActual.desde(token));
    }

    @PatchMapping("/{codigo}/estado")
    public VoucherResponse cambiarEstado(@PathVariable String codigo,
                                         @Valid @RequestBody CambioEstadoRequest request,
                                         @AuthenticationPrincipal Jwt token) {
        return service.cambiarEstado(codigo, request.estado(), UsuarioActual.desde(token));
    }

    @DeleteMapping("/{codigo}")
    public ResponseEntity<Void> anular(@PathVariable String codigo, @AuthenticationPrincipal Jwt token) {
        service.anular(codigo, UsuarioActual.desde(token));
        return ResponseEntity.noContent().build();
    }
}
