package cl.costostock.vouchers.repository;

import cl.costostock.vouchers.model.Voucher;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Acceso a las tablas "vouchers" y "voucher_items". */
public interface VoucherRepository extends JpaRepository<Voucher, Long> {

    Optional<Voucher> findByCodigo(String codigo);

    Optional<Voucher> findByIdempotencyKey(String idempotencyKey);

    /**
     * Busca el voucher y bloquea su fila hasta terminar la transacción, para que dos solicitudes
     * no puedan anularlo o retirarlo al mismo tiempo.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Voucher v where v.codigo = :codigo")
    Optional<Voucher> buscarParaModificar(@Param("codigo") String codigo);

    boolean existsByCodigo(String codigo);

    List<Voucher> findByUsuarioIdOrderByFechaDesc(Long usuarioId);

    /** Vouchers que incluyen al menos un producto del proveedor (para que la tienda vea sus retiros). */
    @Query("select distinct v from Voucher v join v.items i where i.proveedorId = :proveedorId order by v.fecha desc")
    List<Voucher> buscarPorProveedor(@Param("proveedorId") Long proveedorId);
}
