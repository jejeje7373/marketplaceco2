package cl.costostock.app.model

import java.text.NumberFormat
import java.util.Locale

object MockData {

    val categorias = listOf(
        Categoria(0, "Todas las categorías"),
        Categoria(1, "Despensa"),
        Categoria(2, "Hogar y Muebles"),
        Categoria(3, "Juguetería y Bebés"),
        Categoria(4, "Mascotas"),
        Categoria(5, "Moda y Calzado"),
        Categoria(6, "Tecnología"),
        Categoria(7, "Alimentos"),
        Categoria(8, "Limpieza"),
        Categoria(9, "Otros"),
        Categoria(10, "Otras categorías")
    )

    val comunas = listOf(
        "Todas las comunas", "Santiago", "Providencia", "Las Condes",
        "Maipú", "Ñuñoa", "La Florida", "Puente Alto",
        "Viña del Mar", "Concepción", "Temuco"
    )

    val productos = listOf(
        Producto(1, "Sombrero", 19037, "https://picsum.photos/seed/sombrero/300/300", "Moda y Calzado", "Santiago", "TiendaModa", esDestacado = true),
        Producto(2, "Botella Deportiva", 5990, "https://picsum.photos/seed/botella/300/300", "Otros", "Providencia", "SportShop"),
        Producto(3, "Peluche Conejo", 12500, "https://picsum.photos/seed/peluche/300/300", "Juguetería y Bebés", "Las Condes", "JuguetesYa"),
        Producto(4, "Silla Auto Bebé", 89990, "https://picsum.photos/seed/silla/300/300", "Juguetería y Bebés", "Maipú", "BebéSeguro"),
        Producto(5, "Audífonos Bluetooth", 15990, "https://picsum.photos/seed/audifonos/300/300", "Tecnología", "Ñuñoa", "TechZone"),
        Producto(6, "Set de Limpieza", 8990, "https://picsum.photos/seed/limpieza/300/300", "Limpieza", "La Florida", "CleanHouse"),
        Producto(7, "Comida para Gato 10kg", 24990, "https://picsum.photos/seed/gatofood/300/300", "Mascotas", "Puente Alto", "PetWorld"),
        Producto(8, "Escritorio Plegable", 45990, "https://picsum.photos/seed/escritorio/300/300", "Hogar y Muebles", "Santiago", "MueblesTop"),
        Producto(9, "Arroz 5kg", 4590, "https://picsum.photos/seed/arroz/300/300", "Despensa", "Maipú", "AlmacénCentral"),
        Producto(10, "Cable USB-C 2m", 3990, "https://picsum.photos/seed/cable/300/300", "Tecnología", "Providencia", "TechZone")
    )

    val destacados = listOf(
        ProductoDestacado(
            producto = productos[0],    // Sombrero
            imagenes = listOf(
                "https://picsum.photos/seed/sombrero1/400/400",
                "https://picsum.photos/seed/sombrero2/400/400"
            )
        ),
        ProductoDestacado(
            producto = productos[4],    // Audífonos
            imagenes = listOf(
                "https://picsum.photos/seed/audio1/400/400",
                "https://picsum.photos/seed/audio2/400/400"
            )
        )
    )
}

fun Int.formatoPrecio(): String {
    val numberFormat = NumberFormat.getNumberInstance(Locale("es", "CL"))
    return "$${numberFormat.format(this)}"
}
