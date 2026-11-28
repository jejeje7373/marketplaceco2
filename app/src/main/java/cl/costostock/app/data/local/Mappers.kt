package cl.costostock.app.data.local

import cl.costostock.app.data.local.entity.CarritoConProducto
import cl.costostock.app.data.local.entity.CompraConItems
import cl.costostock.app.data.local.entity.PreguntaEntity
import cl.costostock.app.data.local.entity.PreguntaPendiente
import cl.costostock.app.data.local.entity.ProductoEntity
import cl.costostock.app.data.local.entity.TiendaResumen
import cl.costostock.app.data.local.entity.UsuarioEntity
import cl.costostock.app.model.Compra
import cl.costostock.app.model.Coordenada
import cl.costostock.app.model.PreguntaPorModerar
import cl.costostock.app.model.Tienda
import cl.costostock.app.model.EstadoPublicacion
import cl.costostock.app.model.EstadoVoucher
import cl.costostock.app.model.ItemCarrito
import cl.costostock.app.model.ItemCompra
import cl.costostock.app.model.Pregunta
import cl.costostock.app.model.Producto
import cl.costostock.app.model.Rol
import cl.costostock.app.model.Usuario

/** Conversión entre entidades de Room y modelos usados por la UI. */

fun UsuarioEntity.aModelo() = Usuario(
    id = id,
    nombre = nombre,
    email = email,
    telefono = telefono,
    rol = Rol.valueOf(rol),
    nombreComercial = nombreComercial,
    rut = rut,
    aprobado = aprobado,
    direccion = direccion,
    comuna = comuna,
    ubicacion = if (latitud != null && longitud != null) Coordenada(latitud, longitud) else null
)

fun TiendaResumen.aModelo() = Tienda(
    id = id,
    nombre = nombre,
    direccion = direccion,
    comuna = comuna,
    ubicacion = Coordenada(latitud, longitud),
    calificacion = calificacion,
    numResenas = numResenas,
    ventas = ventas,
    co2EvitadoKg = co2Kg
)

fun PreguntaPendiente.aModelo() = PreguntaPorModerar(
    pregunta = pregunta.aModelo(),
    nombreProducto = nombreProducto,
    nombreTienda = nombreTienda
)

fun ProductoEntity.aModelo() = Producto(
    id = id,
    proveedorId = proveedorId,
    nombreProveedor = nombreProveedor,
    nombre = nombre,
    descripcion = descripcion,
    categoria = categoria,
    precioOriginal = precioOriginal,
    precioOferta = precioOferta,
    stock = stock,
    vigenciaHasta = vigenciaHasta,
    puntoRetiro = puntoRetiro,
    comuna = comuna,
    latitud = latitud,
    longitud = longitud,
    imagen = imagen,
    co2PorUnidadKg = co2PorUnidadKg,
    estado = EstadoPublicacion.valueOf(estado),
    creadoEn = creadoEn
)

fun CarritoConProducto.aModelo() = ItemCarrito(
    id = item.id,
    producto = producto.aModelo(),
    cantidad = item.cantidad
)

fun CompraConItems.aModelo() = Compra(
    id = compra.id,
    usuarioId = compra.usuarioId,
    codigoVoucher = compra.codigoVoucher,
    fecha = compra.fecha,
    total = compra.total,
    co2TotalKg = compra.co2TotalKg,
    ultimos4Tarjeta = compra.ultimos4Tarjeta,
    estado = runCatching { EstadoVoucher.valueOf(compra.estado) }.getOrDefault(EstadoVoucher.EMITIDO),
    items = items.map {
        ItemCompra(
            productoId = it.productoId,
            nombreProducto = it.nombreProducto,
            cantidad = it.cantidad,
            precioUnitario = it.precioUnitario,
            co2Kg = it.co2Kg,
            puntoRetiro = it.puntoRetiro,
            proveedorId = it.proveedorId
        )
    }
)

fun PreguntaEntity.aModelo() = Pregunta(
    id = id,
    productoId = productoId,
    usuarioId = usuarioId,
    nombreUsuario = nombreUsuario,
    texto = texto,
    respuesta = respuesta,
    fecha = fecha,
    estado = EstadoPublicacion.valueOf(estado)
)
