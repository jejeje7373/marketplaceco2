package cl.costostock.app.data.remote

import cl.costostock.app.data.local.entity.CompraEntity
import cl.costostock.app.data.local.entity.CompraItemEntity
import cl.costostock.app.data.local.entity.PreguntaEntity
import cl.costostock.app.data.local.entity.ProductoEntity
import cl.costostock.app.data.local.entity.ResenaEntity
import cl.costostock.app.data.local.entity.TiendaEntity
import cl.costostock.app.data.local.entity.UsuarioEntity
import cl.costostock.app.data.remote.dto.ItemVoucherDto
import cl.costostock.app.data.remote.dto.OfertaDto
import cl.costostock.app.data.remote.dto.OfertaRequestDto
import cl.costostock.app.data.remote.dto.PreguntaDto
import cl.costostock.app.data.remote.dto.ResenaDto
import cl.costostock.app.data.remote.dto.TiendaDto
import cl.costostock.app.data.remote.dto.UsuarioDto
import cl.costostock.app.data.remote.dto.VoucherDto
import cl.costostock.app.model.Producto

/** Conversión entre los DTOs de los microservicios y las entidades de Room (caché local). */

fun OfertaDto.aEntidad() = ProductoEntity(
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
    imagen = imagen ?: "categoria:$categoria",
    co2PorUnidadKg = co2PorUnidadKg,
    estado = estado,
    creadoEn = creadoEn
)

/** Arma el cuerpo del PUT a partir de una oferta existente (para editarla). */
fun Producto.aRequest() = OfertaRequestDto(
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
    co2PorUnidadKg = co2PorUnidadKg
)

fun VoucherDto.aEntidad(ultimos4Tarjeta: String) = CompraEntity(
    usuarioId = usuarioId,
    codigoVoucher = codigo,
    fecha = fecha,
    total = total,
    co2TotalKg = co2TotalKg,
    ultimos4Tarjeta = ultimos4Tarjeta,
    estado = estado
)

fun ItemVoucherDto.aEntidad(compraId: Long) = CompraItemEntity(
    compraId = compraId,
    productoId = ofertaId,
    proveedorId = proveedorId,
    nombreProducto = nombreProducto,
    cantidad = cantidad,
    precioUnitario = precioUnitario,
    co2Kg = co2Kg,
    puntoRetiro = puntoRetiro
)

fun UsuarioDto.aEntidad() = UsuarioEntity(
    id = id,
    nombre = nombre,
    email = email,
    telefono = telefono,
    rol = rol,
    nombreComercial = nombreComercial,
    rut = rut,
    aprobado = aprobado,
    direccion = direccion,
    comuna = comuna,
    latitud = latitud,
    longitud = longitud
)

fun TiendaDto.aEntidad() = TiendaEntity(
    id = id,
    nombre = nombre,
    direccion = direccion,
    comuna = comuna,
    latitud = latitud,
    longitud = longitud
)

fun ResenaDto.aEntidad() = ResenaEntity(
    id = id,
    proveedorId = proveedorId,
    estrellas = estrellas,
    fecha = fecha,
    codigoVoucher = codigoVoucher
)

fun PreguntaDto.aEntidad() = PreguntaEntity(
    id = id,
    productoId = ofertaId,
    usuarioId = usuarioId,
    nombreUsuario = nombreUsuario,
    texto = texto,
    respuesta = respuesta,
    fecha = fecha,
    estado = estado
)
