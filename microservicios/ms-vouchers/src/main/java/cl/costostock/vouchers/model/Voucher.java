package cl.costostock.vouchers.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;

/** Entidad JPA "vouchers": una compra con su código de retiro. Sus productos están en VoucherItem. */
@Entity
@Table(name = "vouchers")
public class Voucher {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    @Column(unique = true, length = 64)
    private String idempotencyKey;

    @Column(nullable = false)
    private Long usuarioId;

    private long fecha;
    private int total;
    private double co2TotalKg;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoVoucher estado = EstadoVoucher.EMITIDO;

    /** Relación 1 a N: al guardar o borrar el voucher también se guardan o borran sus ítems. */
    @OneToMany(mappedBy = "voucher", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<VoucherItem> items = new ArrayList<>();

    public void agregarItem(VoucherItem item) {
        item.setVoucher(this);
        items.add(item);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }
    public long getFecha() { return fecha; }
    public void setFecha(long fecha) { this.fecha = fecha; }
    public int getTotal() { return total; }
    public void setTotal(int total) { this.total = total; }
    public double getCo2TotalKg() { return co2TotalKg; }
    public void setCo2TotalKg(double co2TotalKg) { this.co2TotalKg = co2TotalKg; }
    public EstadoVoucher getEstado() { return estado; }
    public void setEstado(EstadoVoucher estado) { this.estado = estado; }
    public List<VoucherItem> getItems() { return items; }
}
