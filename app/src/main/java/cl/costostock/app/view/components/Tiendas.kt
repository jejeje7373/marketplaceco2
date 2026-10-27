package cl.costostock.app.view.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.StarHalf
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.costostock.app.view.theme.AccentOrange
import cl.costostock.app.view.theme.PrimaryOrange

val ColorEstrella = Color(0xFFFFB400)

/** Círculo con las iniciales de la tienda (sin fotos reales: datos ficticios). */
@Composable
fun AvatarTienda(nombre: String, tamano: Dp = 48.dp, modifier: Modifier = Modifier) {
    val iniciales = nombre.split(" ", "&").filter { it.isNotBlank() }.take(2)
        .joinToString("") { it.first().uppercase() }
    Box(
        modifier = modifier
            .size(tamano)
            .background(Brush.linearGradient(listOf(PrimaryOrange, AccentOrange)), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(iniciales, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = (tamano.value * 0.36f).sp)
    }
}

/** Fila de 5 estrellas (llenas, medias o vacías) según el promedio. */
@Composable
fun EstrellasCalificacion(promedio: Double, tamano: Dp = 16.dp) {
    Row {
        for (i in 1..5) {
            val icono = when {
                promedio >= i -> Icons.Filled.Star
                promedio >= i - 0.5 -> Icons.AutoMirrored.Filled.StarHalf
                else -> Icons.Filled.StarBorder
            }
            Icon(icono, contentDescription = null, tint = ColorEstrella, modifier = Modifier.size(tamano))
        }
    }
}

/** Selector interactivo de 1 a 5 estrellas; la estrella elegida rebota al tocarla. */
@Composable
fun SelectorEstrellas(seleccion: Int, onSeleccion: (Int) -> Unit, tamano: Dp = 36.dp) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (i in 1..5) {
            val activa = i <= seleccion
            val escala by animateFloatAsState(
                targetValue = if (activa) 1.15f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioHighBouncy),
                label = "estrella$i"
            )
            Icon(
                if (activa) Icons.Filled.Star else Icons.Filled.StarBorder,
                contentDescription = "$i estrellas",
                tint = if (activa) ColorEstrella else Color.LightGray,
                modifier = Modifier
                    .size(tamano)
                    .scale(escala)
                    .clickable { onSeleccion(i) }
            )
        }
    }
}
