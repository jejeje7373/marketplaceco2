package cl.costostock.app.view

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import cl.costostock.app.view.theme.WhatsAppGreen

@Composable
fun WhatsAppFab(
    onClick: (() -> Unit)? = null
) {
    val context = LocalContext.current

    FloatingActionButton(
        onClick = {
            if (onClick != null) {
                onClick()
            } else {
                val intent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://wa.me/56912345678")
                )
                context.startActivity(intent)
            }
        },
        containerColor = WhatsAppGreen,
        contentColor = Color.White,
        shape = CircleShape
    ) {
        Text(
            text = "💬",
            fontSize = 24.sp
        )
    }
}
