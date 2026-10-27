package cl.costostock.app.view

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import cl.costostock.app.view.theme.WhatsAppGreen

/** Botón de contacto con soporte vía WhatsApp (número ficticio de prueba). */
@Composable
fun WhatsAppFab() {
    val context = LocalContext.current
    FloatingActionButton(
        onClick = {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/56912345678")))
            } catch (e: ActivityNotFoundException) {
                Toast.makeText(context, "No hay una app para abrir el enlace", Toast.LENGTH_SHORT).show()
            }
        },
        containerColor = WhatsAppGreen,
        contentColor = Color.White,
        shape = CircleShape
    ) {
        Text(text = "💬", fontSize = 24.sp)
    }
}
