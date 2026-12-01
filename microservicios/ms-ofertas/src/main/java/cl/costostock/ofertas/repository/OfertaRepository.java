package cl.costostock.ofertas.repository;

import cl.costostock.ofertas.model.EstadoOferta;
import cl.costostock.ofertas.model.Oferta;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Acceso a la tabla "ofertas". JpaRepository ya trae save, findById, findAll y deleteById;
 * Spring Data genera el SQL de los métodos sin @Query a partir de su nombre.
 */
public interface OfertaRepository extends JpaRepository<Oferta, Long> {

    List<Oferta> findByEstadoOrderByVigenciaHastaAsc(EstadoOferta estado);

    List<Oferta> findByProveedorIdOrderByCreadoEnDesc(Long proveedorId);

    /**
     * Revisa y descuenta el stock en una sola instrucción SQL: si llegan varias compras a la vez,
     * la base de datos las procesa una por una y nunca vende más de lo que hay.
     * Devuelve las filas modificadas (0 = no se pudo descontar).
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Oferta o set o.stock = o.stock - :cantidad
            where o.id = :id and o.stock >= :cantidad
              and o.estado = cl.costostock.ofertas.model.EstadoOferta.APROBADA
              and o.vigenciaHasta > :ahora
            """)
    int descontarStock(@Param("id") Long id, @Param("cantidad") int cantidad, @Param("ahora") long ahora);

    /** Suma stock en una sola instrucción SQL. Devuelve 0 si la oferta ya no existe. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Oferta o set o.stock = o.stock + :cantidad where o.id = :id")
    int reponerStock(@Param("id") Long id, @Param("cantidad") int cantidad);
}
