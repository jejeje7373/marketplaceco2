package cl.costostock.app.view.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.rememberLottieAnimatable
import com.airbnb.lottie.compose.rememberLottieComposition
import kotlinx.coroutines.launch

@Composable
fun AnimatedUserIcon(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    onClick: (() -> Unit)? = null
) {
    val composition by rememberLottieComposition(LottieCompositionSpec.Asset("user.json"))
    val lottieAnimatable = rememberLottieAnimatable()
    val scope = rememberCoroutineScope()

    Box(
        modifier = modifier
            .size(size)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                scope.launch {
                    lottieAnimatable.animate(
                        composition = composition,
                        speed = 1.5f,
                        iterations = 1
                    )
                }
                onClick?.invoke()
            }
    ) {
        LottieAnimation(
            composition = composition,
            progress = { lottieAnimatable.progress }
        )
    }
}
