package cl.costostock.app.view.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.offset
import cl.costostock.app.model.formatoKg
import cl.costostock.app.model.formatoPrecio
import cl.costostock.app.view.theme.BadgeRed
import cl.costostock.app.view.theme.EcoGreen
import cl.costostock.app.view.theme.EcoGreenLight
import cl.costostock.app.view.theme.PriceOrange
import cl.costostock.app.view.theme.PrimaryOrange
import cl.costostock.app.view.theme.TextSecondary
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.roundToInt

/** Barra superior estándar de las pantallas secundarias. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CostoTopBar(
    titulo: String,
    onVolver: (() -> Unit)? = null,
    acciones: @Composable RowScope.() -> Unit = {}
) {
    CenterAlignedTopAppBar(
        title = { Text(titulo, fontWeight = FontWeight.Bold) },
        navigationIcon = {
            if (onVolver != null) {
                IconButton(onClick = onVolver) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                }
            }
        },
        actions = acciones,
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = PrimaryOrange,
            titleContentColor = Color.White,
            navigationIconContentColor = Color.White,
            actionIconContentColor = Color.White
        )
    )
}

/** Botón principal que muestra un indicador de carga mientras se procesa la acción. */
@Composable
fun BotonPrincipal(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cargando: Boolean = false,
    habilitado: Boolean = true,
    icono: ImageVector? = null,
    color: Color = PrimaryOrange
) {
    Button(
        onClick = onClick,
        enabled = habilitado && !cargando,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color),
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        AnimatedContent(
            targetState = cargando,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(200)) },
            label = "botonCargando"
        ) { estaCargando ->
            if (estaCargando) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (icono != null) {
                        Icon(icono, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(texto, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
    }
}

/** Animación de "sacudida" horizontal: retroalimenta un envío de formulario con errores. */
fun Modifier.sacudir(disparador: Int): Modifier = composed {
    val desplazamiento = remember { Animatable(0f) }
    LaunchedEffect(disparador) {
        if (disparador > 0) {
            for (x in listOf(-20f, 20f, -14f, 14f, -7f, 7f, 0f)) {
                desplazamiento.animateTo(x, tween(durationMillis = 45))
            }
        }
    }
    offset { IntOffset(desplazamiento.value.roundToInt(), 0) }
}

/** Hora actual que se actualiza cada segundo (para los contadores regresivos). */
@Composable
fun rememberAhora(intervaloMs: Long = 1_000): State<Long> =
    produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            delay(intervaloMs)
            value = System.currentTimeMillis()
        }
    }

fun formatoTiempoRestante(ms: Long): String {
    if (ms <= 0) return "Expirada"
    val totalSeg = ms / 1000
    val dias = totalSeg / 86_400
    val horas = (totalSeg % 86_400) / 3_600
    val minutos = (totalSeg % 3_600) / 60
    val segundos = totalSeg % 60
    return if (dias > 0) "${dias}d ${horas}h ${minutos}m"
    else "%02d:%02d:%02d".format(horas, minutos, segundos)
}

/** Contador regresivo de la oferta. Parpadea en rojo cuando queda menos de 1 hora. */
@Composable
fun ContadorRegresivo(vigenciaHasta: Long, modifier: Modifier = Modifier, grande: Boolean = false) {
    val ahora by rememberAhora()
    val restante = vigenciaHasta - ahora
    val urgente = restante in 1 until 3_600_000
    val color = when {
        restante <= 0 -> TextSecondary
        urgente -> BadgeRed
        restante < 6 * 3_600_000 -> Color(0xFFB26A00)
        else -> EcoGreen
    }
    val transicion = rememberInfiniteTransition(label = "parpadeo")
    val alfa by transicion.animateFloat(
        initialValue = 1f,
        targetValue = if (urgente) 0.35f else 1f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "alfaContador"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .background(color.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .alpha(alfa)
    ) {
        Icon(Icons.Filled.Timer, contentDescription = "Tiempo restante", tint = color, modifier = Modifier.size(if (grande) 20.dp else 14.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            formatoTiempoRestante(restante),
            color = color,
            fontWeight = FontWeight.Bold,
            fontSize = if (grande) 18.sp else 12.sp
        )
    }
}

/** Chip verde con los kg de CO2 que se evitan. */
@Composable
fun Co2Chip(kg: Double, modifier: Modifier = Modifier, texto: String? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .background(EcoGreenLight, RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Icon(Icons.Filled.Eco, contentDescription = "CO2 evitado", tint = EcoGreen, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(texto ?: "-${kg.formatoKg()} CO₂", color = EcoGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Precio original tachado vs. precio de oferta y porcentaje de descuento. */
@Composable
fun PrecioConDescuento(original: Int, oferta: Int, descuento: Int, grande: Boolean = false) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                original.formatoPrecio(),
                color = TextSecondary,
                fontSize = if (grande) 15.sp else 12.sp,
                textDecoration = TextDecoration.LineThrough
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "-$descuento%",
                color = Color.White,
                fontSize = if (grande) 13.sp else 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .background(BadgeRed, RoundedCornerShape(6.dp))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            )
        }
        Text(
            oferta.formatoPrecio(),
            color = PriceOrange,
            fontSize = if (grande) 26.sp else 16.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/** Imagen desde URL o desde una foto tomada con la cámara (ruta local). */
@Composable
fun ImagenProducto(imagen: String, descripcion: String, modifier: Modifier = Modifier) {
    if (imagen.startsWith(PREFIJO_ILUSTRACION)) {
        IlustracionCategoria(imagen.removePrefix(PREFIJO_ILUSTRACION), modifier)
        return
    }
    val modelo: Any = if (imagen.startsWith("http")) imagen else File(imagen)
    AsyncImage(
        model = modelo,
        contentDescription = descripcion,
        contentScale = ContentScale.Crop,
        modifier = modifier.background(Color.LightGray.copy(alpha = 0.3f))
    )
}

/** Estado vacío con ícono, mensaje y acción opcional. */
@Composable
fun EstadoVacio(
    icono: ImageVector,
    titulo: String,
    mensaje: String,
    modifier: Modifier = Modifier,
    textoAccion: String? = null,
    onAccion: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icono, contentDescription = null, tint = PrimaryOrange.copy(alpha = 0.6f), modifier = Modifier.size(72.dp))
        Spacer(Modifier.height(12.dp))
        Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(mensaje, color = TextSecondary, textAlign = TextAlign.Center)
        if (textoAccion != null && onAccion != null) {
            Spacer(Modifier.height(16.dp))
            BotonPrincipal(texto = textoAccion, onClick = onAccion, modifier = Modifier.width(240.dp))
        }
    }
}

/** Tarjeta de indicador numérico (métricas e impacto). */
@Composable
fun IndicadorCard(titulo: String, valor: String, icono: ImageVector, color: Color, modifier: Modifier = Modifier) {
    androidx.compose.material3.Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = color.copy(alpha = 0.08f))
    ) {
        Column(Modifier.padding(12.dp)) {
            Icon(icono, contentDescription = null, tint = color)
            Spacer(Modifier.height(6.dp))
            Text(valor, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = color)
            Text(titulo, fontSize = 12.sp, color = TextSecondary)
        }
    }
}
