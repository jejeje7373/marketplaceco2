package cl.costostock.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Store
import androidx.compose.ui.graphics.vector.ImageVector
import cl.costostock.app.model.Rol

/** Rutas de navegación de la aplicación. */
object Rutas {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val REGISTRO = "registro"
    const val HOME = "home"
    const val DETALLE = "detalle/{productoId}"
    const val TIENDA = "tienda/{proveedorId}"
    const val CARRITO = "carrito"
    const val CHECKOUT = "checkout"
    const val VOUCHER = "voucher/{compraId}"
    const val COMPRAS = "compras"
    const val PERFIL = "perfil"
    const val PANEL_PROVEEDOR = "proveedor/panel"
    const val PUBLICAR = "proveedor/publicar"
    const val ADMIN = "admin"

    fun detalle(productoId: Long) = "detalle/$productoId"
    fun tienda(proveedorId: Long) = "tienda/$proveedorId"
    fun voucher(compraId: Long) = "voucher/$compraId"

    /** Pantalla inicial según el perfil del usuario. */
    fun inicioPara(rol: Rol) = when (rol) {
        Rol.COMPRADOR -> HOME
        Rol.PROVEEDOR -> PANEL_PROVEEDOR
        Rol.ADMIN -> ADMIN
    }
}

data class PestanaInferior(val ruta: String, val etiqueta: String, val icono: ImageVector)

/** Barra inferior distinta para cada perfil de usuario. */
fun pestanasPara(rol: Rol): List<PestanaInferior> = when (rol) {
    Rol.COMPRADOR -> listOf(
        PestanaInferior(Rutas.HOME, "Ofertas", Icons.Filled.Storefront),
        PestanaInferior(Rutas.CARRITO, "Carrito", Icons.Filled.ShoppingCart),
        PestanaInferior(Rutas.COMPRAS, "Vouchers", Icons.AutoMirrored.Filled.ReceiptLong),
        PestanaInferior(Rutas.PERFIL, "Perfil", Icons.Filled.Person)
    )
    Rol.PROVEEDOR -> listOf(
        PestanaInferior(Rutas.PANEL_PROVEEDOR, "Mi tienda", Icons.Filled.Store),
        PestanaInferior(Rutas.PUBLICAR, "Publicar", Icons.Filled.AddBusiness),
        PestanaInferior(Rutas.HOME, "Ofertas", Icons.Filled.Storefront),
        PestanaInferior(Rutas.PERFIL, "Perfil", Icons.Filled.Person)
    )
    Rol.ADMIN -> listOf(
        PestanaInferior(Rutas.ADMIN, "Aprobaciones", Icons.Filled.AdminPanelSettings),
        PestanaInferior(Rutas.HOME, "Ofertas", Icons.Filled.Storefront),
        PestanaInferior(Rutas.PERFIL, "Perfil", Icons.Filled.Person)
    )
}
