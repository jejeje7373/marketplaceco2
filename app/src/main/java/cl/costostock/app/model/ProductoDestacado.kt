package cl.costostock.app.model

data class ProductoDestacado(
    val producto: Producto,
    val imagenes: List<String>          // URLs de imágenes para el carrusel
)
