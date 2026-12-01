package cl.costostock.usuarios.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** Tabla "resenas": de 1 a 5 estrellas. Solo hay una por voucher y tienda. */
@Entity
@Table(name = "resenas",
        uniqueConstraints = @UniqueConstraint(columnNames = {"codigo_voucher", "proveedor_id"}))
public class Resena {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "proveedor_id", nullable = false)
    private Long proveedorId;

    @Column(nullable = false)
    private Long usuarioId;

    @Column(name = "codigo_voucher", nullable = false, length = 20)
    private String codigoVoucher;

    @Column(nullable = false)
    private int estrellas;

    @Column(nullable = false)
    private long fecha;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getProveedorId() { return proveedorId; }
    public void setProveedorId(Long proveedorId) { this.proveedorId = proveedorId; }

    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }

    public String getCodigoVoucher() { return codigoVoucher; }
    public void setCodigoVoucher(String codigoVoucher) { this.codigoVoucher = codigoVoucher; }

    public int getEstrellas() { return estrellas; }
    public void setEstrellas(int estrellas) { this.estrellas = estrellas; }

    public long getFecha() { return fecha; }
    public void setFecha(long fecha) { this.fecha = fecha; }
}
