package cl.costostock.app.view.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.costostock.app.model.Rol
import cl.costostock.app.model.Usuario
import cl.costostock.app.view.components.BotonPrincipal
import cl.costostock.app.view.components.CostoTopBar
import cl.costostock.app.view.theme.BadgeRed
import cl.costostock.app.view.theme.PrimaryOrange
import cl.costostock.app.view.theme.SuccessGreen
import cl.costostock.app.view.theme.TextSecondary
import cl.costostock.app.view.theme.WarningAmber

@Composable
fun PerfilScreen(usuario: Usuario?, onCerrarSesion: () -> Unit) {
    var confirmarSalida by rememberSaveable { mutableStateOf(false) }

    Scaffold(topBar = { CostoTopBar("Mi perfil") }) { padding ->
        if (usuario == null) return@Scaffold
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .background(PrimaryOrange, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(usuario.nombre.take(1).uppercase(), color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Bold)
            }
            Text(usuario.nombre, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(
                usuario.rol.etiqueta, color = PrimaryOrange, fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .background(PrimaryOrange.copy(alpha = 0.1f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )

            Card(colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(1.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Dato(Icons.Filled.Email, "Correo", usuario.email)
                    Dato(Icons.Filled.Phone, "Teléfono", usuario.telefono)
                    if (usuario.rol == Rol.PROVEEDOR) {
                        Dato(Icons.Filled.Store, "Comercio", usuario.nombreComercial.orEmpty())
                        Dato(Icons.Filled.Badge, "RUT", usuario.rut.orEmpty())
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Verified, null,
                                tint = if (usuario.aprobado) SuccessGreen else WarningAmber
                            )
                            Text(
                                if (usuario.aprobado) "  Proveedor validado" else "  Validación pendiente del administrador",
                                color = if (usuario.aprobado) SuccessGreen else TextSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F5FF)), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(14.dp)) {
                    Icon(Icons.Filled.PrivacyTip, null, tint = Color(0xFF3557B7))
                    Text(
                        "  Tu cuenta y tus compras se guardan en el servidor de CostoStock. De tu contraseña se guarda solo " +
                            "un hash, nunca el texto. De las tiendas se muestran el nombre, la dirección y la ubicación; " +
                            "si se publica una pregunta tuya, se ve tu primer nombre. Al cerrar sesión se borran de este " +
                            "teléfono los datos de tu cuenta, pero queda el historial de compras. CostoStock no guarda ni " +
                            "envía a sus servidores la ubicación que usas para buscar ofertas (Ley 19.628 y Ley 21.719).",
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            BotonPrincipal(
                texto = "Cerrar sesión",
                onClick = { confirmarSalida = true },
                icono = Icons.AutoMirrored.Filled.Logout,
                color = BadgeRed
            )
        }
    }

    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            title = { Text("¿Cerrar sesión?") },
            text = { Text("Tu carrito y tus vouchers quedarán guardados para la próxima vez.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarSalida = false
                    onCerrarSesion()
                }) { Text("Cerrar sesión", color = BadgeRed) }
            },
            dismissButton = { TextButton(onClick = { confirmarSalida = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun Dato(icono: ImageVector, etiqueta: String, valor: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icono, null, tint = TextSecondary)
        Column(Modifier.padding(start = 12.dp)) {
            Text(etiqueta, fontSize = 12.sp, color = TextSecondary)
            Text(valor, fontWeight = FontWeight.Medium)
        }
    }
}
