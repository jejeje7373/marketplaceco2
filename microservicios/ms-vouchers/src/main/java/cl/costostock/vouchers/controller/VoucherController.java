package cl.costostock.vouchers.controller;

import cl.costostock.vouchers.dto.CambioEstadoRequest;
import cl.costostock.vouchers.dto.CrearVoucherRequest;
import cl.costostock.vouchers.dto.VoucherResponse;
import cl.costostock.vouchers.service.VoucherService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints REST de los vouchers (CRUD completo).
 *
 * POST   /api/vouchers                   emitir voucher al pagar
 * GET    /api/vouchers?usuarioId=        vouchers de un comprador (o ?proveedorId= de una tienda)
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
    public ResponseEntity<VoucherResponse> crear(@Valid @RequestBody CrearVoucherRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(request));
    }

    @GetMapping
    public List<VoucherResponse> listar(
            @RequestParam(required = false) Long usuarioId,
            @RequestParam(required = false) Long proveedorId) {
        return service.listar(usuarioId, proveedorId);
    }

    @GetMapping("/{codigo}")
    public VoucherResponse obtener(@PathVariable String codigo) {
        return service.obtener(codigo);
    }

    @PatchMapping("/{codigo}/estado")
    public VoucherResponse cambiarEstado(@PathVariable String codigo, @Valid @RequestBody CambioEstadoRequest request) {
        return service.cambiarEstado(codigo, request.estado());
    }

    @DeleteMapping("/{codigo}")
    public ResponseEntity<Void> anular(@PathVariable String codigo) {
        service.anular(codigo);
        return ResponseEntity.noContent().build();
    }
}
