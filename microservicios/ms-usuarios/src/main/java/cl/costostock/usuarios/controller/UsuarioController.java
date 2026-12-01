package cl.costostock.usuarios.controller;

import cl.costostock.usuarios.dto.TiendaResponse;
import cl.costostock.usuarios.dto.UsuarioResponse;
import cl.costostock.usuarios.service.UsuarioService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * GET    /api/tiendas                tiendas aprobadas, sin datos privados (público)
 * GET    /api/usuarios/pendientes    proveedores por validar (administrador)
 * PATCH  /api/usuarios/{id}/aprobar  aprobar un proveedor (administrador)
 * DELETE /api/usuarios/{id}          rechazar la solicitud (administrador)
 */
@RestController
@RequestMapping("/api")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    @GetMapping("/tiendas")
    public List<TiendaResponse> tiendas() {
        return service.tiendas();
    }

    @GetMapping("/usuarios/pendientes")
    public List<UsuarioResponse> pendientes() {
        return service.proveedoresPendientes();
    }

    @PatchMapping("/usuarios/{id}/aprobar")
    public UsuarioResponse aprobar(@PathVariable Long id) {
        return service.aprobar(id);
    }

    @DeleteMapping("/usuarios/{id}")
    public ResponseEntity<Void> rechazar(@PathVariable Long id) {
        service.rechazar(id);
        return ResponseEntity.noContent().build();
    }
}
