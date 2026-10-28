package cl.costostock.app.view.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Ícono de perfil animado de la barra superior (assets/user.json).
 * Se anima al tocarlo y, además, solo cada [intervaloMs] para llamar la atención.
 */
@Composable
fun AnimatedUserIcon(
    modifier: Modifier = Modifier,
    size: Dp = 30.dp,
    color: Color = Color.White,
    intervaloMs: Long = 4000,
    onClick: () -> Unit = {}
) {
    BotonLottie(
        asset = IconosLottie.USUARIO,
        descripcion = "Perfil",
        onClick = onClick,
        modifier = modifier,
        color = color,
        tamano = size,
        repetirCadaMs = intervaloMs
    )
}
