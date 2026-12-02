package cl.costostock.app.view.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Ícono animado de perfil (assets/user.json) con tinte adaptable al tema de la barra. */
@Composable
fun AnimatedUserIcon(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = Color.Black,
    disparoExterno: Int = 0,
    onClick: (() -> Unit)? = null
) {
    var disparoInterno by remember { mutableIntStateOf(0) }
    val baseModifier = modifier
        .size(size)
        .semantics { contentDescription = "Perfil" }
    val finalModifier = if (onClick != null) {
        baseModifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            role = Role.Button
        ) {
            disparoInterno++
            onClick()
        }
    } else {
        baseModifier
    }

    IconoLottie(
        asset = IconosLottie.USUARIO,
        disparo = disparoExterno + disparoInterno,
        color = tint,
        modifier = finalModifier
    )
}
