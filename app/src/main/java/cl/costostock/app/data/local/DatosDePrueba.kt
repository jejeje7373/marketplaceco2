package cl.costostock.app.data.local

import androidx.room.withTransaction
import cl.costostock.app.data.local.entity.CompraEntity
import cl.costostock.app.data.local.entity.CompraItemEntity
import cl.costostock.app.data.local.entity.PreguntaEntity
import cl.costostock.app.data.local.entity.ProductoEntity
import cl.costostock.app.data.local.entity.ResenaEntity
import cl.costostock.app.data.local.entity.UsuarioEntity
import cl.costostock.app.data.session.PasswordHasher
import cl.costostock.app.domain.co2.Co2Calculator
import cl.costostock.app.model.EstadoPublicacion
import cl.costostock.app.model.Rol
import java.util.Locale
import kotlin.random.Random

/**
 * Carga inicial con datos ficticios: tiendas de la Región de Valparaíso, ofertas,
 * un historial de ventas con calificaciones y preguntas de ejemplo.
 * Se ejecuta solo cuando la base de datos está vacía.
 * No contiene información personal real (Ley 19.628 / 21.719).
 */
object DatosDePrueba {

    /** Credenciales de prueba documentadas en el README. */
    const val EMAIL_COMPRADOR = "comprador@costostock.cl"
    const val EMAIL_PROVEEDOR = "proveedor@costostock.cl"
    const val EMAIL_ADMIN = "admin@costostock.cl"

    private const val HORA = 3_600_000L
    private const val DIA = 24 * HORA

    /** Tienda ficticia con su ubicación dentro de la V Región. */
    private class Tienda(
        val id: Long,
        val nombre: String,
        val direccion: String,
        val comuna: String,
        val latitud: Double,
        val longitud: Double
    )

    suspend fun poblarSiVacia(db: AppDatabase) {
        if (db.usuarioDao().contar() > 0) return
        db.withTransaction { poblar(db) }
    }

    private suspend fun poblar(db: AppDatabase) {
        val usuarioDao = db.usuarioDao()
        val ahora = System.currentTimeMillis()
        val random = Random(2026) // semilla fija: siempre los mismos datos

        usuarioDao.insertar(usuario("Camila Rojas", EMAIL_COMPRADOR, "Comprador123", Rol.COMPRADOR))
        usuarioDao.insertar(usuario("Admin Costo Stock", EMAIL_ADMIN, "Admin1234", Rol.ADMIN))

        // Clientes ficticios que generan el historial de ventas y reseñas
        val clientes = listOf("Ana Fuentes", "Jorge Vidal", "Valentina Araya", "Matías Torres", "Sofía Reyes")
            .mapIndexed { i, nombre ->
                usuarioDao.insertar(usuario(nombre, "cliente${i + 1}@costostock.cl", "Cliente123", Rol.COMPRADOR))
            }

        suspend fun tienda(
            contacto: String, email: String, comercio: String, rut: String,
            direccion: String, comuna: String, lat: Double, lon: Double, aprobado: Boolean = true
        ): Tienda {
            val id = usuarioDao.insertar(
                usuario(contacto, email, "Proveedor123", Rol.PROVEEDOR, comercio, rut, aprobado)
                    .copy(direccion = direccion, comuna = comuna, latitud = lat, longitud = lon)
            )
            return Tienda(id, comercio, direccion, comuna, lat, lon)
        }

        val almacen = tienda("Pedro Soto", EMAIL_PROVEEDOR, "Almacén Central", "76.123.456-0", "Av. Libertad 1150", "Viña del Mar", -33.0128, -71.5502)
        val tech = tienda("Laura Pérez", "techzone@costostock.cl", "TechZone", "77.654.321-7", "Av. Pedro Montt 2010", "Valparaíso", -33.0490, -71.6115)
        val bodega = tienda("Rodrigo Lagos", "bodegapuerto@costostock.cl", "Bodega Puerto", "76.555.111-0", "Blanco 1131", "Valparaíso", -33.0395, -71.6280)
        val casa = tienda("Marcela Díaz", "casadeco@costostock.cl", "Casa & Deco", "77.222.333-1", "Av. Los Carrera 880", "Quilpué", -33.0470, -71.4410)
        val outlet = tienda("Felipe Navarro", "outlet@costostock.cl", "Outlet Concón", "76.888.999-6", "Av. Borgoño 21300", "Concón", -32.9360, -71.5420)
        val mascotas = tienda("Daniela Silva", "mascotas@costostock.cl", "Mascotas Feliz", "77.444.555-2", "Av. Valparaíso 650", "Villa Alemana", -33.0430, -71.3720)
        val frutos = tienda("Andrés Bravo", "frutos@costostock.cl", "Frutos del Valle", "76.333.444-9", "O'Higgins 220", "Quillota", -32.8805, -71.2475)
        // Proveedor que se registró y espera validación del administrador
        tienda("Diego Muñoz", "petworld@costostock.cl", "PetWorld", "78.111.222-4", "Av. Urmeneta 400", "Limache", -32.9850, -71.2750, aprobado = false)

        fun producto(
            t: Tienda, nombre: String, descripcion: String, categoria: String,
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

        // ---------- Historial de ventas con calificaciones (para estrellas y métricas) ----------
        val estrellasPorTienda = mapOf(
            almacen.id to listOf(5, 5, 5, 4, 5, 4),
            tech.id to listOf(5, 4, 4, 3, 5),
            bodega.id to listOf(5, 4, 5, 4, 4),
            casa.id to listOf(4, 3, 5, 4),
            outlet.id to listOf(5, 5, 4),
            mascotas.id to listOf(5, 5, 5, 4),
            frutos.id to listOf(4, 5, 3)
        )
        val ventasPorTienda = mapOf(
            almacen.id to 18, tech.id to 11, bodega.id to 14, casa.id to 6,
            outlet.id to 8, mascotas.id to 9, frutos.id to 5
        )
        val resenas = mutableListOf<ResenaEntity>()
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
                        codigoVoucher = String.format(Locale.US, "CS-HIST-%04d", correlativo++),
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
                // 4 de cada 5 compras dejan calificación
                if (random.nextInt(5) != 0) {
                    val opciones = estrellasPorTienda.getValue(tiendaId)
                    resenas += ResenaEntity(
                        proveedorId = tiendaId, usuarioId = cliente, compraId = compraId,
                        estrellas = opciones[random.nextInt(opciones.size)], fecha = fecha + HORA
                    )
                }
            }
        }
        db.tiendaDao().insertarResenas(resenas)

        // ---------- Preguntas de ejemplo (una publicada y dos esperando moderación) ----------
        fun idDe(nombre: String) = productos.first { it.nombre == nombre }.id
        db.preguntaDao().insertarTodas(
            listOf(
                PreguntaEntity(
                    productoId = idDe("Yogurt natural pack 6"), usuarioId = clientes[0], nombreUsuario = "Ana",
                    texto = "¿Tiene azúcar añadida?", respuesta = "No, es natural sin azúcar. ¡Ideal para postres!",
                    fecha = ahora - 2 * HORA, estado = EstadoPublicacion.APROBADA.name
                ),
                PreguntaEntity(
                    productoId = idDe("Audífonos Bluetooth"), usuarioId = clientes[1], nombreUsuario = "Jorge",
                    texto = "¿Tienen garantía? ¿Puedo probarlos al retirar?",
                    fecha = ahora - HORA, estado = EstadoPublicacion.PENDIENTE.name
                ),
                PreguntaEntity(
                    productoId = idDe("Arroz grado 1 5kg"), usuarioId = clientes[2], nombreUsuario = "Valentina",
                    texto = "¿El saco está roto o solo la etiqueta?",
                    fecha = ahora - 30 * 60_000L, estado = EstadoPublicacion.PENDIENTE.name
                )
            )
        )
    }

    private fun usuario(
        nombre: String, email: String, password: String, rol: Rol,
        comercio: String? = null, rut: String? = null, aprobado: Boolean = true
    ): UsuarioEntity {
        val salt = PasswordHasher.nuevoSalt()
        return UsuarioEntity(
            nombre = nombre,
            email = email,
            telefono = "+56900000000",
            passwordHash = PasswordHasher.hash(password, salt),
            salt = salt,
            rol = rol.name,
            nombreComercial = comercio,
            rut = rut,
            aprobado = aprobado
        )
    }
}
