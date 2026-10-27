package cl.costostock.app.view.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.costostock.app.data.local.DatosDePrueba
import cl.costostock.app.model.Usuario
import cl.costostock.app.view.components.BotonPrincipal
import cl.costostock.app.view.components.CampoValidado
import cl.costostock.app.view.components.sacudir
import cl.costostock.app.view.theme.AccentOrange
import cl.costostock.app.view.theme.BadgeRed
import cl.costostock.app.view.theme.PrimaryOrange
import cl.costostock.app.viewmodel.AppViewModelProvider
import cl.costostock.app.viewmodel.LoginViewModel

@Composable
fun LoginScreen(
    onIngresado: (Usuario) -> Unit,
    onRegistrarse: () -> Unit,
    viewModel: LoginViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(estado.usuarioIngresado) {
        estado.usuarioIngresado?.let(onIngresado)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(PrimaryOrange, AccentOrange, Color.White)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))
            Text("COSTOSTOCK", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
            Text("Ofertas de excedentes cerca de ti", color = Color.White.copy(alpha = 0.9f))
            Spacer(Modifier.height(28.dp))

            Card(
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(6.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .sacudir(estado.intentosFallidos)
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Iniciar sesión", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

                    CampoValidado(
                        campo = estado.email,
                        onValorChange = viewModel::onEmailChange,
                        etiqueta = "Correo electrónico",
                        icono = Icons.Filled.Email,
                        tipoTeclado = KeyboardType.Email
                    )
                    CampoValidado(
                        campo = estado.password,
                        onValorChange = viewModel::onPasswordChange,
                        etiqueta = "Contraseña",
                        icono = Icons.Filled.Lock,
                        tipoTeclado = KeyboardType.Password,
                        esPassword = true
                    )

                    AnimatedVisibility(
                        visible = estado.errorGeneral != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(BadgeRed.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                                .padding(10.dp)
                        ) {
                            Icon(Icons.Filled.Error, contentDescription = null, tint = BadgeRed, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(estado.errorGeneral.orEmpty(), color = BadgeRed)
                        }
                    }

                    BotonPrincipal(
                        texto = "Ingresar",
                        onClick = viewModel::ingresar,
                        cargando = estado.cargando,
                        icono = Icons.AutoMirrored.Filled.Login
                    )
                    TextButton(onClick = onRegistrarse, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Text("¿No tienes cuenta? Regístrate", color = PrimaryOrange, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text("Cuentas de prueba (datos ficticios)", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(
                    onClick = { viewModel.usarCuentaDemo(DatosDePrueba.EMAIL_COMPRADOR, "Comprador123") },
                    label = { Text("Comprador") }
                )
                AssistChip(
                    onClick = { viewModel.usarCuentaDemo(DatosDePrueba.EMAIL_PROVEEDOR, "Proveedor123") },
                    label = { Text("Proveedor") }
                )
                AssistChip(
                    onClick = { viewModel.usarCuentaDemo(DatosDePrueba.EMAIL_ADMIN, "Admin1234") },
                    label = { Text("Admin") }
                )
            }
        }
    }
}
