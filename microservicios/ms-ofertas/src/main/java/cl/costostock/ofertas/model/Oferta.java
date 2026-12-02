package cl.costostock.ofertas.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.DynamicUpdate;

/**
 * Entidad JPA: cada fila de la tabla "ofertas" es un producto excedente publicado.
 * Con @DynamicUpdate, al guardar solo se actualizan las columnas que cambiaron: aprobar una oferta,
 * por ejemplo, no sobrescribe el stock que otra compra acaba de descontar.
 */
@Entity
@DynamicUpdate
@Table(name = "ofertas")
public class Oferta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long proveedorId;

    @Column(nullable = false, length = 80)
    private String nombreProveedor;

    @Column(nullable = false, length = 60)
    private String nombre;

    @Column(nullable = false, length = 500)
    private String descripcion;

    @Column(nullable = false, length = 40)
    private String categoria;

    private int precioOriginal;
    private int precioOferta;
    private int stock;

    /** Momento en que termina la oferta (milisegundos desde 1970). */
    private long vigenciaHasta;

    @Column(nullable = false, length = 120)
    private String puntoRetiro;

    @Column(nullable = false, length = 40)
    private String comuna;

    private double latitud;
    private double longitud;

    @Column(length = 500)
    private String imagen;

    private double co2PorUnidadKg;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoOferta estado = EstadoOferta.APROBADA;

    private long creadoEn;

    @Version
    private Long version;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getProveedorId() { return proveedorId; }
    public void setProveedorId(Long proveedorId) { this.proveedorId = proveedorId; }
    public String getNombreProveedor() { return nombreProveedor; }
    public void setNombreProveedor(String nombreProveedor) { this.nombreProveedor = nombreProveedor; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }
    public int getPrecioOriginal() { return precioOriginal; }
    public void setPrecioOriginal(int precioOriginal) { this.precioOriginal = precioOriginal; }
    public int getPrecioOferta() { return precioOferta; }
    public void setPrecioOferta(int precioOferta) { this.precioOferta = precioOferta; }
    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }
    public long getVigenciaHasta() { return vigenciaHasta; }
    public void setVigenciaHasta(long vigenciaHasta) { this.vigenciaHasta = vigenciaHasta; }
    public String getPuntoRetiro() { return puntoRetiro; }
    public void setPuntoRetiro(String puntoRetiro) { this.puntoRetiro = puntoRetiro; }
    public String getComuna() { return comuna; }
    public void setComuna(String comuna) { this.comuna = comuna; }
    public double getLatitud() { return latitud; }
    public void setLatitud(double latitud) { this.latitud = latitud; }
    public double getLongitud() { return longitud; }
    public void setLongitud(double longitud) { this.longitud = longitud; }
    public String getImagen() { return imagen; }
    public void setImagen(String imagen) { this.imagen = imagen; }
    public double getCo2PorUnidadKg() { return co2PorUnidadKg; }
    public void setCo2PorUnidadKg(double co2PorUnidadKg) { this.co2PorUnidadKg = co2PorUnidadKg; }
    public EstadoOferta getEstado() { return estado; }
    public void setEstado(EstadoOferta estado) { this.estado = estado; }
    public long getCreadoEn() { return creadoEn; }
    public void setCreadoEn(long creadoEn) { this.creadoEn = creadoEn; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
}
