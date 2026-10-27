package cl.costostock.app.view.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Toys
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/** Prefijo usado por los datos de prueba para mostrar una ilustración en vez de una foto. */
const val PREFIJO_ILUSTRACION = "categoria:"

private data class Estilo(val icono: ImageVector, val desde: Color, val hasta: Color)

private fun estiloPara(categoria: String): Estilo = when (categoria) {
    "Alimentos" -> Estilo(Icons.Filled.BakeryDining, Color(0xFFFFE0B2), Color(0xFFFFB74D))
    "Despensa" -> Estilo(Icons.Filled.LocalGroceryStore, Color(0xFFFFF3C4), Color(0xFFFFCA28))
    "Hogar y Muebles" -> Estilo(Icons.Filled.Chair, Color(0xFFD7CCC8), Color(0xFFA1887F))
    "Juguetería y Bebés" -> Estilo(Icons.Filled.Toys, Color(0xFFF8BBD0), Color(0xFFF06292))
    "Limpieza" -> Estilo(Icons.Filled.CleaningServices, Color(0xFFB3E5FC), Color(0xFF4FC3F7))
    "Mascotas" -> Estilo(Icons.Filled.Pets, Color(0xFFC8E6C9), Color(0xFF81C784))
    "Moda y Calzado" -> Estilo(Icons.Filled.Checkroom, Color(0xFFD1C4E9), Color(0xFF9575CD))
    "Tecnología" -> Estilo(Icons.Filled.Devices, Color(0xFFCFD8DC), Color(0xFF78909C))
    else -> Estilo(Icons.Filled.Inventory2, Color(0xFFE0E0E0), Color(0xFFBDBDBD))
}

/** Ilustración liviana (sin descargar imágenes) según la categoría del producto. */
@Composable
fun IlustracionCategoria(categoria: String, modifier: Modifier = Modifier) {
    val estilo = estiloPara(categoria)
    BoxWithConstraints(
        modifier = modifier.background(Brush.linearGradient(listOf(estilo.desde, estilo.hasta))),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            estilo.icono,
            contentDescription = categoria,
            tint = Color.White,
            modifier = Modifier.size(minOf(maxWidth, maxHeight) * 0.45f)
        )
    }
}
