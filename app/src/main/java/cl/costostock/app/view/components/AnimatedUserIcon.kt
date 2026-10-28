package cl.costostock.app.view.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.LottieProperty
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.rememberLottieAnimatable
import com.airbnb.lottie.compose.rememberLottieComposition
import com.airbnb.lottie.compose.rememberLottieDynamicProperties
import com.airbnb.lottie.compose.rememberLottieDynamicProperty
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Ícono de perfil animado con Lottie (assets/user.json).
 *
 * - Se anima solo al aparecer y luego cada [intervaloMs], para que la animación se note.
 * - Al tocarlo rebota y se vuelve a animar; la navegación espera ese rebote para que se alcance a ver.
 * - El dibujo original es negro: se pinta de [color] para que se vea sobre la barra naranja.
 */
@Composable
fun AnimatedUserIcon(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    color: Color = Color.White,
    intervaloMs: Long = 4000,
    onClick: (() -> Unit)? = null
) {
    val composition by rememberLottieComposition(LottieCompositionSpec.Asset("user.json"))
    val lottie = rememberLottieAnimatable()
    val escala = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val alTocar by rememberUpdatedState(onClick)

    // Cada vez que cambia este contador se reproduce la animación una vez
    var disparo by remember { mutableIntStateOf(0) }

    LaunchedEffect(composition, disparo) {
        composition?.let { lottie.animate(it, speed = 1.2f, iterations = 1) }
    }

    // Animación automática: al aparecer y luego cada cierto tiempo
    LaunchedEffect(intervaloMs) {
        delay(600)
        while (true) {
            disparo++
            delay(intervaloMs)
        }
    }

    // Cambia el color negro del trazo del archivo Lottie por el color pedido
    val propiedades = rememberLottieDynamicProperties(
        rememberLottieDynamicProperty(
            property = LottieProperty.STROKE_COLOR,
            value = color.toArgb(),
            keyPath = arrayOf("**")
        )
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(40.dp)
            .semantics { contentDescription = "Perfil" }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 20.dp),
                role = Role.Button
            ) {
                disparo++
                scope.launch {
                    escala.animateTo(1.3f, tween(110))
                    escala.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                    alTocar?.invoke()
                }
            }
    ) {
        LottieAnimation(
            composition = composition,
            progress = { lottie.progress },
            dynamicProperties = propiedades,
            modifier = Modifier
                .size(size)
                .scale(escala.value)
        )
    }
}
