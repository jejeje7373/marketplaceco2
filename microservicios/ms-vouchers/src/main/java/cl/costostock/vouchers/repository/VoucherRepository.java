package cl.costostock.vouchers.repository;

import cl.costostock.vouchers.model.Voucher;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Acceso a las tablas "vouchers" y "voucher_items". */
public interface VoucherRepository extends JpaRepository<Voucher, Long> {

    Optional<Voucher> findByCodigo(String codigo);

    boolean existsByCodigo(String codigo);

    List<Voucher> findByUsuarioIdOrderByFechaDesc(Long usuarioId);

    /** Vouchers que incluyen al menos un producto del proveedor (para que la tienda vea sus retiros). */
    @Query("select distinct v from Voucher v join v.items i where i.proveedorId = :proveedorId order by v.fecha desc")
    List<Voucher> buscarPorProveedor(@Param("proveedorId") Long proveedorId);
}
