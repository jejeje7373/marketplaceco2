package cl.costostock.usuarios.repository;

import cl.costostock.usuarios.model.Resena;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso a la tabla "resenas". */
public interface ResenaRepository extends JpaRepository<Resena, Long> {

    Optional<Resena> findByCodigoVoucherAndProveedorId(String codigoVoucher, Long proveedorId);
}
