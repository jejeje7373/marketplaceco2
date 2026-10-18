package cl.costostock.app.model

data class Producto(
    val id: Int,
    val nombre: String,
    val precio: Int,                    // Precio en CLP (pesos chilenos), entero sin decimales
    val imagenUrl: String,
    val categoria: String,
    val comuna: String,
    val vendedor: String,
    val esDestacado: Boolean = false,
    val esOferta: Boolean = false
)
