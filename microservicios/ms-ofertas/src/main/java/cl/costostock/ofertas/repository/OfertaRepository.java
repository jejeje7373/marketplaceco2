package cl.costostock.ofertas.repository;

import cl.costostock.ofertas.model.EstadoOferta;
import cl.costostock.ofertas.model.Oferta;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la tabla "ofertas". JpaRepository ya trae save, findById, findAll y deleteById;
 * Spring Data genera el SQL de los métodos de abajo a partir de su nombre.
 */
public interface OfertaRepository extends JpaRepository<Oferta, Long> {

    List<Oferta> findByEstadoOrderByVigenciaHastaAsc(EstadoOferta estado);

    List<Oferta> findByProveedorIdOrderByCreadoEnDesc(Long proveedorId);
}
