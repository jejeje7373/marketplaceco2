package cl.costostock.app.view.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.costostock.app.view.theme.AccentOrange
import cl.costostock.app.view.theme.EcoGreen
import cl.costostock.app.view.theme.PrimaryOrange
import cl.costostock.app.viewmodel.EstadoSesion
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Pantalla de bienvenida animada; decide si ir al login o al inicio del usuario. */
@Composable
fun SplashScreen(estado: EstadoSesion, onListo: (EstadoSesion) -> Unit) {
    val escala = remember { Animatable(0.3f) }
    val alfaTexto = remember { Animatable(0f) }
    val estadoActual by rememberUpdatedState(estado)
    val onListoActual by rememberUpdatedState(onListo)

    val transicion = rememberInfiniteTransition(label = "hoja")
    val giro by transicion.animateFloat(
        initialValue = -8f, targetValue = 8f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "giroHoja"
    )

    LaunchedEffect(Unit) {
        launch { escala.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)) }
        alfaTexto.animateTo(1f, tween(durationMillis = 900, delayMillis = 300))
        // espera a que se resuelva la sesión guardada antes de continuar
        val final = snapshotFlow { estadoActual }.first { it !is EstadoSesion.Cargando }
        onListoActual(final)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(PrimaryOrange, AccentOrange))),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .scale(escala.value)
                    .background(Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Eco, contentDescription = null, tint = EcoGreen,
                    modifier = Modifier
                        .size(72.dp)
                        .rotate(giro)
                )
            }
            Spacer(Modifier.height(24.dp))
            Text(
                "COSTOSTOCK", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.sp, modifier = Modifier.alpha(alfaTexto.value)
            )
            Text(
                "NADA SE PIERDE, TODOS GANAMOS", color = Color.White.copy(alpha = 0.9f),
                fontSize = 12.sp, modifier = Modifier.alpha(alfaTexto.value)
            )
        }
    }
}
