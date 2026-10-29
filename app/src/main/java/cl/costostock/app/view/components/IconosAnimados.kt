package cl.costostock.app.view.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieDynamicProperties
import com.airbnb.lottie.compose.rememberLottieDynamicProperty
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Animaciones Lottie de la app (archivos en src/main/assets). */
object IconosLottie {
    const val USUARIO = "user.json"
    const val CARRITO = "carrito.json"
    const val VOUCHER = "voucher.json"
    const val MERCADO = "mercado.json"
}

/**
 * Dibuja un ícono Lottie y lo reproduce una vez cada vez que cambia [disparo].
 * Con [disparo] = 0 queda quieto en su primer cuadro.
 * Los archivos se dibujan en negro: [color] los pinta del color que necesite cada pantalla.
 */
@Composable
fun IconoLottie(
    asset: String,
    disparo: Int,
    color: Color,
    modifier: Modifier = Modifier,
    velocidad: Float = 1.5f
) {
    val composition by rememberLottieComposition(LottieCompositionSpec.Asset(asset))
    val lottie = rememberLottieAnimatable()

    LaunchedEffect(composition, disparo) {
        val c = composition ?: return@LaunchedEffect
        if (disparo > 0) lottie.animate(c, speed = velocidad, iterations = 1)
    }

    val propiedades = rememberLottieDynamicProperties(
        rememberLottieDynamicProperty(LottieProperty.STROKE_COLOR, color.toArgb(), "**"),
        rememberLottieDynamicProperty(LottieProperty.COLOR, color.toArgb(), "**")
    )

    LottieAnimation(
        composition = composition,
        progress = { lottie.progress },
        dynamicProperties = propiedades,
        modifier = modifier
    )
}

/** Rebote al tocar: se usa junto con los íconos Lottie y también con íconos normales. */
@Composable
fun rememberEscalaRebote(disparo: Int): Float {
    val escala = remember { Animatable(1f) }
    LaunchedEffect(disparo) {
        if (disparo > 0) {
            escala.animateTo(1.25f, tween(110))
            escala.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }
    }
    return escala.value
}

/**
 * Botón con ícono Lottie que se anima al tocarlo.
 *
 * @param esperarAnimacion si el toque cambia de pantalla y el botón desaparece (barra superior),
 *   la acción espera el rebote para que la animación alcance a verse.
 * @param repetirCadaMs si no es null, además se anima solo cada cierto tiempo.
 * @param insignia número que se muestra en un globo rojo (por ejemplo, productos en el carrito).
 */
@Composable
fun BotonLottie(
    asset: String,
    descripcion: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    tamano: Dp = 30.dp,
    esperarAnimacion: Boolean = true,
    repetirCadaMs: Long? = null,
    insignia: Int = 0
) {
    var disparo by remember { mutableIntStateOf(0) }
    val escala = rememberEscalaRebote(disparo)
    val scope = rememberCoroutineScope()
    val alTocar by rememberUpdatedState(onClick)

    if (repetirCadaMs != null) {
        LaunchedEffect(repetirCadaMs) {
            delay(600)
            while (true) {
                disparo++
                delay(repetirCadaMs)
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(44.dp)
            .semantics { contentDescription = descripcion }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 22.dp),
                role = Role.Button
            ) {
                disparo++
                if (esperarAnimacion) {
                    scope.launch {
                        delay(DURACION_REBOTE_MS)
                        alTocar()
                    }
                } else {
                    alTocar()
                }
            }
    ) {
        val icono = @Composable {
            IconoLottie(
                asset = asset,
                disparo = disparo,
                color = color,
                modifier = Modifier
                    .size(tamano)
                    .scale(escala)
            )
        }
        if (insignia > 0) {
            BadgedBox(badge = {
                Badge(containerColor = Color.Red, contentColor = Color.White) { Text("$insignia") }
            }) { icono() }
        } else {
            icono()
        }
    }
}

/** Tiempo que espera la navegación para que el toque alcance a animarse. */
private const val DURACION_REBOTE_MS = 380L

/** Ícono animado de carrito de compras cargado vía URL desde useanimations.com. */
@Composable
fun AnimatedCartIcon(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    insignia: Int = 0,
    onClick: (() -> Unit)? = null
) {
    val composition by rememberLottieComposition(
        LottieCompositionSpec.Url("https://useanimations.com/icons/shopping-cart.json")
    )
    var isPlaying by remember { mutableStateOf(false) }
    val progress by animateLottieCompositionAsState(
        composition = composition,
        isPlaying = isPlaying,
        iterations = 1
    )

    LaunchedEffect(progress) {
        if (progress == 1f && isPlaying) {
            isPlaying = false
            onClick?.invoke()
        }
    }

    val icono = @Composable {
        LottieAnimation(
            composition = composition,
            progress = { progress },
            modifier = Modifier
                .size(size)
                .clickable { isPlaying = true }
        )
    }

    if (insignia > 0) {
        BadgedBox(
            badge = {
                Badge(containerColor = Color.Red, contentColor = Color.White) {
                    Text("$insignia")
                }
            },
            modifier = modifier
        ) {
            icono()
        }
    } else {
        Box(modifier = modifier) {
            icono()
        }
    }
}

/** Ícono animado de voucher (voucher.json). */
@Composable
fun AnimatedVoucherIcon(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = Color.Black,
    onClick: (() -> Unit)? = null
) {
    val composition by rememberLottieComposition(LottieCompositionSpec.Asset("voucher.json"))
    var isPlaying by remember { mutableStateOf(false) }
    val progress by animateLottieCompositionAsState(
        composition = composition,
        isPlaying = isPlaying,
        iterations = 1
    )

    LaunchedEffect(progress) {
        if (progress == 1f && isPlaying) {
            isPlaying = false
            onClick?.invoke()
        }
    }

    val propiedades = rememberLottieDynamicProperties(
        rememberLottieDynamicProperty(LottieProperty.STROKE_COLOR, tint.toArgb(), "**"),
        rememberLottieDynamicProperty(LottieProperty.COLOR, tint.toArgb(), "**")
    )

    LottieAnimation(
        composition = composition,
        progress = { progress },
        dynamicProperties = propiedades,
        modifier = modifier
            .size(size)
            .clickable { isPlaying = true }
    )
}
