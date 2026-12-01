package cl.costostock.usuarios.service;

import cl.costostock.usuarios.dto.TiendaResponse;
import cl.costostock.usuarios.dto.UsuarioResponse;
import cl.costostock.usuarios.exception.RecursoNoEncontradoException;
import cl.costostock.usuarios.exception.ReglaNegocioException;
import cl.costostock.usuarios.model.Rol;
import cl.costostock.usuarios.model.Usuario;
import cl.costostock.usuarios.repository.UsuarioRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Tiendas públicas y validación de proveedores por el administrador. */
@Service
public class UsuarioService {

    private final UsuarioRepository repository;

    public UsuarioService(UsuarioRepository repository) {
        this.repository = repository;
    }

    /** Tiendas aprobadas, las que se muestran en el mapa. */
    public List<TiendaResponse> tiendas() {
        return repository.findByRolAndAprobadoOrderByIdDesc(Rol.PROVEEDOR, true).stream()
                .map(TiendaResponse::desde)
                .toList();
    }

    public List<UsuarioResponse> proveedoresPendientes() {
        return repository.findByRolAndAprobadoOrderByIdDesc(Rol.PROVEEDOR, false).stream()
                .map(UsuarioResponse::desde)
                .toList();
    }

    @Transactional
    public UsuarioResponse aprobar(Long id) {
        Usuario proveedor = buscarPendiente(id);
        proveedor.setAprobado(true);
        return UsuarioResponse.desde(repository.save(proveedor));
    }

    /** Rechazar una solicitud elimina la cuenta. Una tienda ya aprobada no se puede eliminar así. */
    @Transactional
    public void rechazar(Long id) {
        repository.delete(buscarPendiente(id));
    }

    private Usuario buscarPendiente(Long id) {
        Usuario usuario = repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario " + id));
        if (usuario.getRol() != Rol.PROVEEDOR || usuario.isAprobado()) {
            throw new ReglaNegocioException("Esa cuenta no está esperando aprobación");
        }
        return usuario;
    }
}
