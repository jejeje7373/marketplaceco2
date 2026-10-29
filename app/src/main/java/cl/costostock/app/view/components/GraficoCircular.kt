package cl.costostock.app.view.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.costostock.app.view.theme.TextSecondary
import kotlin.math.atan2
import kotlin.math.sqrt

data class SeccionGrafico(
    val etiqueta: String,
    val valor: Float,
    val color: Color,
    val icono: ImageVector? = null,
    val unidad: String = ""
)

/** Gráfico circular interactivo estilo Nivo Pie / Donut Chart. Al tocar un sector del gráfico, muestra únicamente la tarjeta de detalle de esa métrica. */
@Composable
fun GraficoCircular(
    titulo: String,
    secciones: List<SeccionGrafico>,
    modifier: Modifier = Modifier
) {
    val total = secciones.sumOf { it.valor.toDouble() }.toFloat().let { if (it == 0f) 1f else it }
    val animacionProgreso = remember { Animatable(0f) }
    var seccionSeleccionada by remember { mutableStateOf<SeccionGrafico?>(null) }

    LaunchedEffect(secciones) {
        animacionProgreso.snapTo(0f)
        animacionProgreso.animateTo(1f, animationSpec = tween(1000))
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(titulo, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(4.dp))
            Text("Toca una sección del gráfico circular", fontSize = 11.sp, color = TextSecondary)
            Spacer(Modifier.height(16.dp))

            Box(
                modifier = Modifier.size(180.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .pointerInput(secciones) {
                            detectTapGestures { offset ->
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val dx = offset.x - center.x
                                val dy = offset.y - center.y
                                val distance = sqrt(dx * dx + dy * dy)
                                val outerRadius = size.width / 2f
                                val innerRadius = outerRadius - 40.dp.toPx()
                                if (distance in innerRadius..outerRadius) {
                                    var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                                    angle = (angle + 90f + 360f) % 360f
                                    var currentAngle = 0f
                                    for (seccion in secciones) {
                                        val sweep = (seccion.valor / total) * 360f
                                        if (angle in currentAngle..(currentAngle + sweep)) {
                                            seccionSeleccionada = if (seccionSeleccionada == seccion) null else seccion
                                            break
                                        }
                                        currentAngle += sweep
                                    }
                                }
                            }
                        }
                ) {
                    var anguloInicio = -90f
                    secciones.forEach { seccion ->
                        val anguloBarrido = (seccion.valor / total) * 360f * animacionProgreso.value
                        val esSeleccionada = seccion == seccionSeleccionada
                        drawArc(
                            color = seccion.color,
                            startAngle = anguloInicio,
                            sweepAngle = anguloBarrido,
                            useCenter = false,
                            style = Stroke(
                                width = if (esSeleccionada) 42.dp.toPx() else 34.dp.toPx(),
                                cap = StrokeCap.Butt
                            )
                        )
                        anguloInicio += (seccion.valor / total) * 360f
                    }
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { seccionSeleccionada = null }
                ) {
                    Text(
                        seccionSeleccionada?.etiqueta ?: "Total",
                        fontSize = 11.sp,
                        color = TextSecondary,
                        maxLines = 1
                    )
                    Text(
                        "${seccionSeleccionada?.valor?.toInt() ?: secciones.sumOf { it.valor.toDouble() }.toInt()}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = seccionSeleccionada?.color ?: Color.Black
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Leyenda limpia en columna vertical compacta
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                secciones.forEach { seccion ->
                    val esSeleccionada = seccion == seccionSeleccionada
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (esSeleccionada) seccion.color.copy(alpha = 0.12f) else Color.Transparent)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(seccion.color)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(seccion.etiqueta, fontSize = 12.sp, fontWeight = if (esSeleccionada) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f))
                    }
                }
            }

            // Tarjeta cuadrada de detalles (solo aparece cuando se presiona una sección del gráfico circular)
            AnimatedVisibility(
                visible = seccionSeleccionada != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                seccionSeleccionada?.let { sel ->
                    val porcentaje = if (total > 0f) (sel.valor / total) * 100f else 0f
                    Card(
                        colors = CardDefaults.cardColors(containerColor = sel.color.copy(alpha = 0.08f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                    ) {
                        Column(
                            Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (sel.icono != null) {
                                Icon(sel.icono, contentDescription = null, tint = sel.color, modifier = Modifier.size(24.dp))
                            }
                            Text(
                                "${sel.valor.toInt()} ${sel.unidad}".trim(),
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                color = sel.color
                            )
                            Text(
                                sel.etiqueta,
                                fontSize = 13.sp,
                                color = TextSecondary,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                "Representa el ${porcentaje.toInt()}% del total general.",
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
