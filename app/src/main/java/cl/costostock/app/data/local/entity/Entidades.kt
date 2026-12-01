package cl.costostock.app.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/**
 * Copia local de la cuenta que inició sesión y, si es el administrador, de los proveedores por validar.
 * El id lo entrega ms-usuarios. Las contraseñas no se guardan en el teléfono.
 */
@Entity(tableName = "usuarios")
data class UsuarioEntity(
    @PrimaryKey val id: Long,
    val nombre: String,
    val email: String,
    val telefono: String,
    val rol: String,
    val nombreComercial: String? = null,
    val rut: String? = null,
    val aprobado: Boolean = true,
    // Ubicación de la tienda (solo proveedores), siempre dentro de la Región de Valparaíso
    val direccion: String? = null,
    val comuna: String? = null,
    val latitud: Double? = null,
    val longitud: Double? = null
)

/** Datos públicos de una tienda aprobada, descargados de ms-usuarios para el mapa. */
@Entity(tableName = "tiendas")
data class TiendaEntity(
    @PrimaryKey val id: Long,
    val nombre: String,
    val direccion: String,
    val comuna: String,
    val latitud: Double,
    val longitud: Double
)

@Entity(
    tableName = "productos",
    indices = [Index("proveedorId"), Index("estado")]
)
data class ProductoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val proveedorId: Long,
    val nombreProveedor: String,
    val nombre: String,
    val descripcion: String,
    val categoria: String,
    val precioOriginal: Int,
    val precioOferta: Int,
    val stock: Int,
    val vigenciaHasta: Long,
    val puntoRetiro: String,
    val comuna: String,
    val latitud: Double,
    val longitud: Double,
    val imagen: String,
    val co2PorUnidadKg: Double,
    val estado: String,
    val creadoEn: Long
)

@Entity(
    tableName = "carrito",
    indices = [Index(value = ["usuarioId", "productoId"], unique = true), Index("productoId")],
    foreignKeys = [
        ForeignKey(
            entity = ProductoEntity::class,
            parentColumns = ["id"],
            childColumns = ["productoId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class CarritoItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val usuarioId: Long,
    val productoId: Long,
    val cantidad: Int
)

data class CarritoConProducto(
    @Embedded val item: CarritoItemEntity,
    @Relation(parentColumn = "productoId", entityColumn = "id")
    val producto: ProductoEntity
)

@Entity(
    tableName = "compras",
    indices = [Index("usuarioId"), Index(value = ["codigoVoucher"], unique = true)]
)
data class CompraEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val usuarioId: Long,
    val codigoVoucher: String,
    val fecha: Long,
    val total: Int,
    val co2TotalKg: Double,
    val ultimos4Tarjeta: String,  // solo se guardan los últimos 4 dígitos
    // Estado del voucher en ms-vouchers: EMITIDO o RETIRADO
    val estado: String = "EMITIDO"
)

@Entity(
    tableName = "compra_items",
    indices = [Index("compraId"), Index("proveedorId")],
    foreignKeys = [
        ForeignKey(
            entity = CompraEntity::class,
            parentColumns = ["id"],
            childColumns = ["compraId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class CompraItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val compraId: Long,
    val productoId: Long,
    val proveedorId: Long,
    val nombreProducto: String,
    val cantidad: Int,
    val precioUnitario: Int,
    val co2Kg: Double,
    val puntoRetiro: String
)

data class CompraConItems(
    @Embedded val compra: CompraEntity,
    @Relation(parentColumn = "id", entityColumn = "compraId")
    val items: List<CompraItemEntity>
)

@Entity(
    tableName = "preguntas",
    indices = [Index("productoId"), Index(value = ["productoId", "usuarioId"]), Index("estado")]
)
data class PreguntaEntity(
    @PrimaryKey val id: Long,     // id de ms-usuarios
    val productoId: Long,
    val usuarioId: Long,
    val nombreUsuario: String,
    val texto: String,
    val respuesta: String? = null,
    val fecha: Long,
    // Las preguntas quedan PENDIENTES hasta que el administrador las aprueba
    val estado: String = "PENDIENTE"
)

/** Pregunta pendiente de moderación, con el contexto que necesita el administrador. */
data class PreguntaPendiente(
    @Embedded val pregunta: PreguntaEntity,
    val nombreProducto: String,
    val nombreTienda: String
)

/** Calificación de 1 a 5 estrellas, descargada de ms-usuarios. */
@Entity(
    tableName = "resenas",
    indices = [Index("proveedorId"), Index(value = ["codigoVoucher", "proveedorId"], unique = true)]
)
data class ResenaEntity(
    @PrimaryKey val id: Long,
    val proveedorId: Long,
    val estrellas: Int,
    val fecha: Long,
    // El servidor lo envía solo en las calificaciones propias; en las demás es null
    val codigoVoucher: String? = null
)

/** Resumen público de una tienda: ubicación, estrellas promedio, ventas y CO2 evitado. */
data class TiendaResumen(
    val id: Long,
    val nombre: String,
    val direccion: String,
    val comuna: String,
    val latitud: Double,
    val longitud: Double,
    val calificacion: Double?,
    val numResenas: Int,
    val ventas: Int,
    val co2Kg: Double
)

data class ConteoEstrellas(val estrellas: Int, val cantidad: Int)

/** Métricas de ventas agregadas por proveedor. */
data class MetricasVentas(
    val unidades: Int,
    val ingresos: Long,
    val co2Kg: Double
)
