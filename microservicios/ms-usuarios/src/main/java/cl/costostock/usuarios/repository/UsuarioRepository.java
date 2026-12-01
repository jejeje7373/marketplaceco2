package cl.costostock.usuarios.repository;

import cl.costostock.usuarios.model.Rol;
import cl.costostock.usuarios.model.Usuario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso a la tabla "usuarios". Spring Data arma la consulta con el nombre de cada método. */
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);

    List<Usuario> findByRolAndAprobadoOrderByIdDesc(Rol rol, boolean aprobado);
}
