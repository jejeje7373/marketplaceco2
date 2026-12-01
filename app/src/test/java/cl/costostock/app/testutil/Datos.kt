package cl.costostock.app.testutil

import cl.costostock.app.data.local.entity.CarritoConProducto
import cl.costostock.app.data.local.entity.CarritoItemEntity
import cl.costostock.app.data.local.entity.ProductoEntity
import cl.costostock.app.data.local.entity.UsuarioEntity
import cl.costostock.app.data.remote.dto.ItemVoucherDto
import cl.costostock.app.data.remote.dto.OfertaDto
import cl.costostock.app.data.remote.dto.PreguntaDto
import cl.costostock.app.data.remote.dto.UsuarioDto
import cl.costostock.app.data.remote.dto.VoucherDto
import cl.costostock.app.model.Compra
import cl.costostock.app.model.Coordenada
import cl.costostock.app.model.EstadoPublicacion
import cl.costostock.app.model.EstadoVoucher
import cl.costostock.app.model.ItemCarrito
import cl.costostock.app.model.ItemCompra
import cl.costostock.app.model.Producto
import cl.costostock.app.model.Rol
import cl.costostock.app.model.Tienda
import cl.costostock.app.model.Usuario

/** Datos ficticios reutilizados por las pruebas (mismos valores que la carga inicial de la app). */
object Datos {

    const val HORA = 3_600_000L
    val VALPARAISO = Coordenada(-33.0245, -71.5518)
    val SANTIAGO = Coordenada(-33.4489, -70.6693)

    fun enUnaHora() = System.currentTimeMillis() + HORA

    fun producto(
        id: Long = 1,
        nombre: String = "Pan de molde integral",
        categoria: String = "Alimentos",
        stock: Int = 10,
        estado: EstadoPublicacion = EstadoPublicacion.APROBADA,
        vigenciaHasta: Long = enUnaHora(),
        proveedorId: Long = 8
    ) = Producto(
        id = id, proveedorId = proveedorId, nombreProveedor = "Almacén Central", nombre = nombre,
        descripcion = "Pan de molde que vence mañana", categoria = categoria,
        precioOriginal = 2790, precioOferta = 990, stock = stock, vigenciaHasta = vigenciaHasta,
        puntoRetiro = "Av. Libertad 1150", comuna = "Viña del Mar", latitud = -33.0128, longitud = -71.5502,
        imagen = "categoria:$categoria", co2PorUnidadKg = 2.5, estado = estado, creadoEn = 0
    )

    fun productoEntity(
        id: Long = 1,
        stock: Int = 10,
        vigenciaHasta: Long = enUnaHora(),
        estado: String = "APROBADA"
    ) = ProductoEntity(
        id = id, proveedorId = 8, nombreProveedor = "Almacén Central", nombre = "Pan de molde integral",
        descripcion = "Pan de molde que vence mañana", categoria = "Alimentos", precioOriginal = 2790,
        precioOferta = 990, stock = stock, vigenciaHasta = vigenciaHasta, puntoRetiro = "Av. Libertad 1150",
        comuna = "Viña del Mar", latitud = -33.0128, longitud = -71.5502, imagen = "categoria:Alimentos",
        co2PorUnidadKg = 2.5, estado = estado, creadoEn = 0
    )

    fun ofertaDto(id: Long = 1, estado: String = "APROBADA", stock: Int = 10) = OfertaDto(
        id = id, proveedorId = 8, nombreProveedor = "Almacén Central", nombre = "Pan de molde integral",
        descripcion = "Pan de molde que vence mañana", categoria = "Alimentos", precioOriginal = 2790,
        precioOferta = 990, stock = stock, vigenciaHasta = enUnaHora(), puntoRetiro = "Av. Libertad 1150",
        comuna = "Viña del Mar", latitud = -33.0128, longitud = -71.5502, imagen = null,
        co2PorUnidadKg = 2.5, estado = estado, creadoEn = 0
    )

    fun voucherDto(codigo: String = "CS-ABCD-0001", estado: String = "EMITIDO") = VoucherDto(
        id = 1, codigo = codigo, usuarioId = 1, fecha = 0, total = 1980, co2TotalKg = 5.0, estado = estado,
        items = listOf(ItemVoucherDto(1, 8, "Pan de molde integral", 2, 990, 5.0, "Av. Libertad 1150, Viña del Mar"))
    )

    fun comprador() = Usuario(
        id = 1, nombre = "Camila Rojas", email = "comprador@costostock.cl", telefono = "+56900000000",
        rol = Rol.COMPRADOR
    )

    fun proveedor(aprobado: Boolean = true) = Usuario(
        id = 8, nombre = "Pedro Soto", email = "proveedor@costostock.cl", telefono = "+56900000000",
        rol = Rol.PROVEEDOR, nombreComercial = "Almacén Central", aprobado = aprobado,
        direccion = "Av. Libertad 1150", comuna = "Viña del Mar", ubicacion = Coordenada(-33.0128, -71.5502)
    )

    fun usuarioEntity(id: Long = 1, rol: Rol = Rol.COMPRADOR) = UsuarioEntity(
        id = id, nombre = "Camila Rojas", email = "comprador@costostock.cl", telefono = "+56900000000",
        rol = rol.name
    )

    fun usuarioDto(id: Long = 1, rol: Rol = Rol.COMPRADOR, aprobado: Boolean = true) = UsuarioDto(
        id = id, nombre = "Camila Rojas", email = "comprador@costostock.cl", telefono = "+56900000000",
        rol = rol.name, aprobado = aprobado, nombreComercial = null, rut = null, direccion = null,
        comuna = null, latitud = null, longitud = null
    )

    fun proveedorDto(id: Long = 15, aprobado: Boolean = true) = usuarioDto(id, Rol.PROVEEDOR, aprobado).copy(
        nombreComercial = "PetWorld", direccion = "Av. Urmeneta 400", comuna = "Limache",
        latitud = -32.985, longitud = -71.275
    )

    fun preguntaDto(id: Long = 5, estado: String = "PENDIENTE", respuesta: String? = null) = PreguntaDto(
        id = id, ofertaId = 1, usuarioId = 1, nombreUsuario = "Camila", texto = "¿Tiene azúcar?",
        respuesta = respuesta, fecha = 0, estado = estado
    )

    fun tienda(id: Long = 8) = Tienda(
        id = id, nombre = "Almacén Central", direccion = "Av. Libertad 1150", comuna = "Viña del Mar",
        ubicacion = Coordenada(-33.0128, -71.5502), calificacion = 4.7, numResenas = 6, ventas = 18,
        co2EvitadoKg = 40.0
    )

    fun carritoConProducto(itemId: Long = 1, cantidad: Int = 2, producto: ProductoEntity = productoEntity()) =
        CarritoConProducto(CarritoItemEntity(itemId, 1, producto.id, cantidad), producto)

    fun itemCarrito(cantidad: Int = 2, producto: Producto = producto()) = ItemCarrito(1, producto, cantidad)

    fun compra(estado: EstadoVoucher = EstadoVoucher.EMITIDO) = Compra(
        id = 1, usuarioId = 1, codigoVoucher = "CS-ABCD-0001", fecha = 0, total = 1980, co2TotalKg = 5.0,
        ultimos4Tarjeta = "4242",
        items = listOf(ItemCompra(1, "Pan de molde integral", 2, 990, 5.0, "Av. Libertad 1150", 8)),
        estado = estado
    )
}
