package cl.costostock.app.view.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.costostock.app.model.formatoKg
import cl.costostock.app.model.formatoPrecio
import cl.costostock.app.view.components.BotonPrincipal
import cl.costostock.app.view.components.CampoValidado
import cl.costostock.app.view.components.CostoTopBar
import cl.costostock.app.view.components.TarjetaTransformation
import cl.costostock.app.view.components.VencimientoTransformation
import cl.costostock.app.view.components.sacudir
import cl.costostock.app.view.theme.BadgeRed
import cl.costostock.app.view.theme.EcoGreen
import cl.costostock.app.view.theme.PriceOrange
import cl.costostock.app.view.theme.TextSecondary
import cl.costostock.app.view.theme.WarningAmber
import cl.costostock.app.viewmodel.AppViewModelProvider
import cl.costostock.app.viewmodel.CheckoutViewModel

/** Pasarela de pago SIMULADA: no se realiza ningún cobro real. */
@Composable
fun CheckoutScreen(
    onVolver: () -> Unit,
    onCompraExitosa: (Long) -> Unit,
    viewModel: CheckoutViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val form = estado.form

    LaunchedEffect(form.compraExitosaId) {
        form.compraExitosaId?.let(onCompraExitosa)
    }

    Scaffold(topBar = { CostoTopBar("Pago", onVolver = onVolver) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Resumen de la compra
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(1.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Resumen", fontWeight = FontWeight.Bold)
                    estado.items.forEach {
                        Row {
                            Text("${it.cantidad} × ${it.producto.nombre}", modifier = Modifier.weight(1f), color = TextSecondary)
                            Text(it.subtotal.formatoPrecio())
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    Row {
                        Text("Distancia de entrega", modifier = Modifier.weight(1f), color = TextSecondary)
                        Text(String.format(java.util.Locale.US, "%.1f km (línea recta)", estado.distanciaKm), fontWeight = FontWeight.SemiBold)
                    }
                    Row {
                        Text("CO₂ evitado (productos)", modifier = Modifier.weight(1f), color = EcoGreen)
                        Text(estado.co2Total.formatoKg(), color = EcoGreen, fontWeight = FontWeight.SemiBold)
                    }
                    Row {
                        Text("Gasto CO₂ traslado", modifier = Modifier.weight(1f), color = BadgeRed)
                        Text("- ${estado.co2TransporteKg.formatoKg()}", color = BadgeRed, fontWeight = FontWeight.SemiBold)
                    }
                    Row {
                        Text("Balance neto CO₂", modifier = Modifier.weight(1f), color = EcoGreen, fontWeight = FontWeight.Bold)
                        Text(estado.co2Neto.formatoKg(), color = EcoGreen, fontWeight = FontWeight.Bold)
                    }
                    Row {
                        Text("Total a pagar", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        Text(estado.total.formatoPrecio(), color = PriceOrange, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(WarningAmber.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                    .padding(10.dp)
            ) {
                Icon(Icons.Filled.Info, null, tint = TextSecondary)
                Spacer(Modifier.width(8.dp))
                Text(
                    "Pago simulado: usa la tarjeta de prueba 4242 4242 4242 4242. Solo se guardan los últimos 4 dígitos.",
                    fontSize = 12.sp
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.sacudir(form.intentosFallidos)
            ) {
                CampoValidado(form.titular, viewModel::onTitularChange, "Nombre del titular", Icons.Filled.Person)
                CampoValidado(
                    form.numero, viewModel::onNumeroChange, "Número de tarjeta", Icons.Filled.CreditCard,
                    tipoTeclado = KeyboardType.Number, transformacion = TarjetaTransformation
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CampoValidado(
                        form.vencimiento, viewModel::onVencimientoChange, "Vence", Icons.Filled.CalendarMonth,
                        tipoTeclado = KeyboardType.Number, transformacion = VencimientoTransformation,
                        ayuda = "MM/AA", modifier = Modifier.weight(1f)
                    )
                    CampoValidado(
                        form.cvv, viewModel::onCvvChange, "CVV", Icons.Filled.Password,
                        tipoTeclado = KeyboardType.NumberPassword,
                        transformacion = PasswordVisualTransformation(),
                        ayuda = "3 dígitos", modifier = Modifier.weight(1f)
                    )
                }
            }

            AnimatedVisibility(visible = form.errorGeneral != null) {
                Text(
                    form.errorGeneral.orEmpty(), color = BadgeRed, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BadgeRed.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                        .padding(10.dp)
                )
            }

            BotonPrincipal(
                texto = "Pagar ${estado.total.formatoPrecio()}",
                onClick = viewModel::pagar,
                cargando = form.procesando,
                habilitado = estado.items.isNotEmpty(),
                icono = Icons.Filled.Lock
            )
            if (form.procesando) {
                Text(
                    "Conectando con la pasarela de pago…", color = TextSecondary, fontSize = 12.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
