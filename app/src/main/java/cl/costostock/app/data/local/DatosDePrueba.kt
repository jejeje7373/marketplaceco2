package cl.costostock.app.data.local

import androidx.room.withTransaction
import cl.costostock.app.data.local.entity.CompraEntity
import cl.costostock.app.data.local.entity.CompraItemEntity
import cl.costostock.app.data.local.entity.ProductoEntity
import cl.costostock.app.data.local.entity.TiendaEntity
import cl.costostock.app.domain.co2.Co2Calculator
import cl.costostock.app.model.EstadoPublicacion
import java.util.Locale
import kotlin.random.Random

/**
 * Carga inicial de Room con datos ficticios: tiendas de la Región de Valparaíso, ofertas y un
 * historial de ventas. Así hay catálogo aunque todavía no se haya podido sincronizar.
 * Los ids son los mismos que usan los microservicios, que son la fuente oficial: las cuentas,
 * las calificaciones y las preguntas vienen solo de ms-usuarios.
 * No contiene información personal real (Ley 19.628 / 21.719).
 */
object DatosDePrueba {

    /** Cuentas de prueba de ms-usuarios, documentadas en el README. */
    const val EMAIL_COMPRADOR = "comprador@costostock.cl"
    const val EMAIL_PROVEEDOR = "proveedor@costostock.cl"
    const val EMAIL_ADMIN = "admin@costostock.cl"

    private const val HORA = 3_600_000L
    private const val DIA = 24 * HORA

    /** Prefijo de las ventas de ejemplo: existen solo en el teléfono, no en ms-vouchers. */
    const val PREFIJO_HISTORIAL = "CS-HIST-"

    suspend fun poblarSiVacia(db: AppDatabase) {
        if (db.tiendaDao().contar() > 0) return
        db.withTransaction { poblar(db) }
    }

    private suspend fun poblar(db: AppDatabase) {
        val ahora = System.currentTimeMillis()
        val random = Random(2026) // semilla fija: siempre los mismos datos
        val clientes = listOf(3L, 4L, 5L, 6L, 7L) // clientes ficticios de ms-usuarios

        val almacen = TiendaEntity(8, "Almacén Central", "Av. Libertad 1150", "Viña del Mar", -33.0128, -71.5502)
        val tech = TiendaEntity(9, "TechZone", "Av. Pedro Montt 2010", "Valparaíso", -33.0490, -71.6115)
        val bodega = TiendaEntity(10, "Bodega Puerto", "Blanco 1131", "Valparaíso", -33.0395, -71.6280)
        val casa = TiendaEntity(11, "Casa & Deco", "Av. Los Carrera 880", "Quilpué", -33.0470, -71.4410)
        val outlet = TiendaEntity(12, "Outlet Concón", "Av. Borgoño 21300", "Concón", -32.9360, -71.5420)
        val mascotas = TiendaEntity(13, "Mascotas Feliz", "Av. Valparaíso 650", "Villa Alemana", -33.0430, -71.3720)
        val frutos = TiendaEntity(14, "Frutos del Valle", "O'Higgins 220", "Quillota", -32.8805, -71.2475)
        db.tiendaDao().upsertTodas(listOf(almacen, tech, bodega, casa, outlet, mascotas, frutos))

        fun producto(
            t: TiendaEntity, nombre: String, descripcion: String, categoria: String,
            original: Int, oferta: Int, stock: Int, horas: Double,
            estado: EstadoPublicacion = EstadoPublicacion.APROBADA
        ) = ProductoEntity(
            proveedorId = t.id,
            nombreProveedor = t.nombre,
            nombre = nombre,
            descripcion = descripcion,
            categoria = categoria,
            precioOriginal = original,
            precioOferta = oferta,
            stock = stock,
            vigenciaHasta = ahora + (horas * HORA).toLong(),
            puntoRetiro = t.direccion,
            comuna = t.comuna,
            latitud = t.latitud,
            longitud = t.longitud,
            imagen = "categoria:$categoria", // ilustración local, sin descargar imágenes
            co2PorUnidadKg = Co2Calculator.factorPorUnidad(categoria),
            estado = estado.name,
            creadoEn = ahora - (horas * 1000).toLong()
        )

        val productos = listOf(
            producto(almacen, "Yogurt natural pack 6", "Pack de 6 yogures naturales, vencen en 3 días. Mantener refrigerado.", "Alimentos", 4990, 2490, 18, 0.75),
            producto(almacen, "Arroz grado 1 5kg", "Saco de arroz de 5 kg con envase levemente dañado, producto en perfecto estado.", "Despensa", 6990, 4590, 25, 30.0),
            producto(almacen, "Set de limpieza hogar", "Kit con detergente, cloro y limpiavidrios. Fin de temporada de la marca.", "Limpieza", 12990, 8990, 12, 52.0),
            producto(almacen, "Pan de molde integral", "Pan de molde integral que vence mañana. Ideal para congelar.", "Alimentos", 2790, 990, 30, 5.0),
            producto(almacen, "Aceite maravilla 1L pack 3", "Tres botellas de aceite de 1 litro, cambio de etiqueta del fabricante.", "Despensa", 8490, 5990, 20, 72.0),
            producto(tech, "Audífonos Bluetooth", "Audífonos inalámbricos de temporada anterior, nuevos y sellados.", "Tecnología", 29990, 15990, 9, 20.0),
            producto(tech, "Cable USB-C 2m", "Cable de carga rápida USB-C, sobrestock de importación.", "Tecnología", 7990, 3990, 40, 120.0),
            producto(tech, "Parlante portátil", "Parlante Bluetooth resistente al agua, caja con detalles.", "Tecnología", 24990, 14990, 6, 36.0),
            producto(tech, "Mouse inalámbrico", "Mouse ergonómico inalámbrico, publicación esperando aprobación.", "Tecnología", 14990, 8990, 15, 48.0, EstadoPublicacion.PENDIENTE),
            producto(bodega, "Fideos spaghetti pack 10", "Diez paquetes de 400 g con fecha de consumo preferente próxima.", "Despensa", 9990, 5490, 30, 26.0),
            producto(bodega, "Atún en lata pack 6", "Conservas de atún en agua, sobrestock de temporada.", "Despensa", 10990, 6990, 22, 90.0),
            producto(bodega, "Galletas surtidas caja", "Caja de galletas surtidas, envase exterior dañado.", "Alimentos", 5990, 2990, 15, 8.0),
            producto(casa, "Escritorio plegable", "Escritorio de melamina plegable, embalaje abierto de exhibición.", "Hogar y Muebles", 69990, 45990, 3, 96.0),
            producto(casa, "Set de toallas 4 piezas", "Toallas de algodón, colección de la temporada pasada.", "Hogar y Muebles", 19990, 11990, 10, 64.0),
            producto(casa, "Peluche conejo", "Peluche de 40 cm, fin de temporada de Pascua.", "Juguetería y Bebés", 19990, 12500, 7, 44.0),
            producto(outlet, "Zapatillas urbanas", "Zapatillas urbanas talla 38 a 42, colección pasada.", "Moda y Calzado", 49990, 27990, 10, 60.0),
            producto(outlet, "Chaqueta cortaviento", "Chaqueta liviana impermeable, tallas S a XL.", "Moda y Calzado", 39990, 19990, 8, 80.0),
            producto(mascotas, "Comida para gato 10kg", "Alimento seco para gatos adultos, cambio de etiqueta del fabricante.", "Mascotas", 34990, 24990, 6, 70.0),
            producto(mascotas, "Arena sanitaria 10kg", "Arena aglomerante con envase reforzado tras daño en bodega.", "Mascotas", 12990, 7990, 14, 100.0),
            producto(frutos, "Caja de paltas 2kg", "Paltas Hass maduras, listas para consumir hoy o mañana.", "Alimentos", 8990, 4490, 12, 10.0),
            producto(frutos, "Mermelada casera pack 3", "Mermeladas de frutilla, damasco y mora. Excedente de producción.", "Despensa", 9990, 6490, 9, 110.0)
        ).map { it.copy(id = db.productoDao().insertar(it)) }

        // ---------- Historial de ventas (para las métricas) ----------
        val ventasPorTienda = mapOf(
            almacen.id to 18, tech.id to 11, bodega.id to 14, casa.id to 6,
            outlet.id to 8, mascotas.id to 9, frutos.id to 5
        )
        var correlativo = 1
        ventasPorTienda.forEach { (tiendaId, ventas) ->
            val catalogo = productos.filter { it.proveedorId == tiendaId && it.estado == EstadoPublicacion.APROBADA.name }
            repeat(ventas) {
                val p = catalogo[random.nextInt(catalogo.size)]
                val cantidad = random.nextInt(1, 4)
                val co2 = Co2Calculator.co2Evitado(p.co2PorUnidadKg, cantidad)
                val fecha = ahora - random.nextLong(1, 60) * DIA
                val cliente = clientes[random.nextInt(clientes.size)]
                val compraId = db.compraDao().insertarCompra(
                    CompraEntity(
                        usuarioId = cliente,
                        codigoVoucher = PREFIJO_HISTORIAL + String.format(Locale.US, "%04d", correlativo++),
                        fecha = fecha,
                        total = p.precioOferta * cantidad,
                        co2TotalKg = co2,
                        ultimos4Tarjeta = "4242",
                        estado = "RETIRADO" // compras históricas ya retiradas
                    )
                )
                db.compraDao().insertarItems(
                    listOf(
                        CompraItemEntity(
                            compraId = compraId, productoId = p.id, proveedorId = tiendaId,
                            nombreProducto = p.nombre, cantidad = cantidad, precioUnitario = p.precioOferta,
                            co2Kg = co2, puntoRetiro = "${p.puntoRetiro}, ${p.comuna}"
                        )
                    )
                )
            }
        }
    }
}
