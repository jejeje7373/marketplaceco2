package cl.costostock.app.view.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import cl.costostock.app.view.components.GraficoCircular
import cl.costostock.app.view.components.SeccionGrafico
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import cl.costostock.app.view.theme.BadgeRed
import cl.costostock.app.model.EstadoVoucher
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.costostock.app.domain.co2.Co2Calculator
import cl.costostock.app.model.Compra
import cl.costostock.app.model.formatoKg
import cl.costostock.app.model.formatoPrecio
import cl.costostock.app.view.components.AvatarTienda
import cl.costostock.app.view.components.BotonPrincipal
import cl.costostock.app.view.components.ColorEstrella
import cl.costostock.app.view.components.SelectorEstrellas
import cl.costostock.app.view.components.CostoTopBar
import cl.costostock.app.view.components.EstadoVacio
import cl.costostock.app.view.components.IndicadorCard
import cl.costostock.app.view.theme.EcoGreen
import cl.costostock.app.view.theme.EcoGreenLight
import cl.costostock.app.view.theme.PriceOrange
import cl.costostock.app.view.theme.PrimaryOrange
import cl.costostock.app.view.theme.SuccessGreen
import cl.costostock.app.view.theme.TextSecondary
import cl.costostock.app.viewmodel.AppViewModelProvider
import cl.costostock.app.viewmodel.ComprasViewModel
import cl.costostock.app.viewmodel.VoucherUiState
import cl.costostock.app.viewmodel.VoucherViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val formatoFecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "CL"))

// ------------------------------- Voucher -------------------------------

@Composable
fun VoucherScreen(
    onVolver: () -> Unit,
    onVerCompras: () -> Unit,
    viewModel: VoucherViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var confirmarAnulacion by remember { mutableStateOf(false) }
    LaunchedEffect(estado.mensaje) {
        estado.mensaje?.let {
            snackbar.showSnackbar(it)
            viewModel.mensajeMostrado()
        }
    }
    // Después de anular (DELETE en ms-vouchers) se vuelve a la lista de vouchers
    LaunchedEffect(estado.anulado) {
        if (estado.anulado) onVerCompras()
    }
    if (confirmarAnulacion) {
        AlertDialog(
            onDismissRequest = { confirmarAnulacion = false },
            title = { Text("Anular compra") },
            text = { Text("El voucher se eliminará y las unidades volverán a estar disponibles para otros compradores.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarAnulacion = false
                    viewModel.anular()
                }) { Text("Anular", color = BadgeRed) }
            },
            dismissButton = { TextButton(onClick = { confirmarAnulacion = false }) { Text("Volver") } }
        )
    }
    Scaffold(
        topBar = { CostoTopBar("Voucher de retiro", onVolver = onVolver) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        val compra = estado.compra
        when {
            estado.cargando -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PrimaryOrange)
            }
            compra == null -> EstadoVacio(Icons.AutoMirrored.Filled.ReceiptLong, "Voucher no encontrado", "", Modifier.padding(padding))
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ExitoAnimado()
                Text("¡Compra confirmada!", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(formatoFecha.format(Date(compra.fecha)), color = TextSecondary)
                CodigoVoucher(compra.codigoVoucher)
                EstadoVoucherChip(compra.estado)
                if (estado.puedeModificarse) {
                    // Acciones sobre el microservicio ms-vouchers
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = viewModel::marcarRetirado,
                            enabled = !estado.procesando,
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                            modifier = Modifier.weight(1f)
                        ) { Text("Ya lo retiré") }
                        OutlinedButton(
                            onClick = { confirmarAnulacion = true },
                            enabled = !estado.procesando,
                            modifier = Modifier.weight(1f)
                        ) { Text("Anular compra", color = BadgeRed) }
                    }
                }
                if (estado.procesando) LinearProgressIndicator(color = PrimaryOrange, modifier = Modifier.fillMaxWidth())
                DesgloseCo2(compra)
                DetalleRetiro(compra)
                CalificarTiendas(estado, viewModel::calificar)
                BotonPrincipal(texto = "Ver mis vouchers", onClick = onVerCompras, icono = Icons.AutoMirrored.Filled.ReceiptLong)
            }
        }
    }
}

/** Círculo verde con ✓ que aparece con rebote: retroalimentación de compra exitosa. */
@Composable
private fun ExitoAnimado() {
    val escala = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        escala.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }
    Box(
        modifier = Modifier
            .size(96.dp)
            .scale(escala.value)
            .background(SuccessGreen, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Filled.Check, contentDescription = "Compra exitosa", tint = Color.White, modifier = Modifier.size(56.dp))
    }
}

@Composable
private fun CodigoVoucher(codigo: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .border(BorderStroke(2.dp, PrimaryOrange), RoundedCornerShape(14.dp))
            .background(PrimaryOrange.copy(alpha = 0.06f), RoundedCornerShape(14.dp))
            .padding(18.dp)
    ) {
        Text("Código de retiro", color = TextSecondary)
        Text(
            codigo, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Monospace, color = PrimaryOrange, letterSpacing = 2.sp
        )
        Text("Muestra este código en el punto de retiro", color = TextSecondary, fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}

/** Trazabilidad ambiental: CO2 evitado por producto, con conteo animado del total. */
@Composable
private fun DesgloseCo2(compra: Compra) {
    var iniciar by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { iniciar = true }
    val totalAnimado by animateFloatAsState(
        targetValue = if (iniciar) compra.co2TotalKg.toFloat() else 0f,
        animationSpec = tween(1_500),
        label = "co2Voucher"
    )
    Card(colors = CardDefaults.cardColors(containerColor = EcoGreenLight), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Eco, null, tint = EcoGreen)
                Text(" CO₂ evitado con esta compra", fontWeight = FontWeight.Bold, color = EcoGreen)
            }
            Text(totalAnimado.toDouble().formatoKg(), fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = EcoGreen)
            compra.items.forEach {
                Row {
                    Text("${it.cantidad} × ${it.nombreProducto}", modifier = Modifier.weight(1f), color = EcoGreen.copy(alpha = 0.85f), fontSize = 13.sp)
                    Text(it.co2Kg.formatoKg(), color = EcoGreen, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            HorizontalDivider(color = EcoGreen.copy(alpha = 0.3f))
            Text(
                "Equivale a ${Co2Calculator.kmEnAutoEquivalentes(compra.co2TotalKg)} km en auto o a " +
                    "${Co2Calculator.diasDeArbolEquivalentes(compra.co2TotalKg)} días de absorción de un árbol 🌳",
                color = EcoGreen, fontSize = 12.sp
            )
        }
    }
}

/** El comprador califica de 1 a 5 estrellas a cada tienda de la compra (alimenta su perfil). */
@Composable
private fun CalificarTiendas(estado: VoucherUiState, onCalificar: (Long, Int) -> Unit) {
    if (estado.tiendasDeLaCompra.isEmpty()) return
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(1.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Star, null, tint = ColorEstrella)
                Text(" Califica tu experiencia", fontWeight = FontWeight.Bold)
            }
            if (estado.puedeModificarse) {
                Text("Podrás calificar cuando confirmes el retiro.", fontSize = 13.sp, color = TextSecondary)
                return@Column
            }
            estado.tiendasDeLaCompra.forEach { proveedorId ->
                val nombre = estado.nombresTiendas[proveedorId] ?: "Tienda"
                val estrellas = estado.calificaciones[proveedorId] ?: 0
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AvatarTienda(nombre, 36.dp)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(nombre, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(
                            if (estrellas == 0) "Toca las estrellas" else "Tu calificación: $estrellas de 5",
                            fontSize = 12.sp, color = TextSecondary
                        )
                    }
                }
                SelectorEstrellas(seleccion = estrellas, onSeleccion = { onCalificar(proveedorId, it) })
            }
        }
    }
}

@Composable
private fun DetalleRetiro(compra: Compra) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(1.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Retiro", fontWeight = FontWeight.Bold)
            compra.items.distinctBy { it.puntoRetiro }.forEach {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.LocationOn, null, tint = PrimaryOrange, modifier = Modifier.size(16.dp))
                    Text(" ${it.puntoRetiro}", fontSize = 13.sp)
                }
            }
            HorizontalDivider()
            Row {
                Text("Pagado con tarjeta •••• ${compra.ultimos4Tarjeta}", color = TextSecondary, modifier = Modifier.weight(1f), fontSize = 13.sp)
                Text(compra.total.formatoPrecio(), color = PriceOrange, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ------------------------------- Mis compras -------------------------------

@Composable
fun MisComprasScreen(
    onVoucher: (Long) -> Unit,
    onExplorar: () -> Unit,
    viewModel: ComprasViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    Scaffold(topBar = { CostoTopBar("Mis vouchers e impacto") }) { padding ->
        when {
            estado.cargando -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PrimaryOrange)
            }
            estado.compras.isEmpty() -> EstadoVacio(
                icono = Icons.AutoMirrored.Filled.ReceiptLong,
                titulo = "Aún no tienes compras",
                mensaje = "Cada compra de excedentes evita emisiones de CO₂.",
                textoAccion = "Ver ofertas",
                onAccion = onExplorar,
                modifier = Modifier.padding(padding)
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                item {
                    Text("Tu impacto acumulado", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(8.dp))
                    GraficoCircular(
                        titulo = "Resumen de Impacto Ambiental",
                        secciones = listOf(
                            SeccionGrafico("CO₂ evitado", estado.co2Total.toFloat(), EcoGreen, Icons.Filled.Eco, "kg"),
                            SeccionGrafico("Km en auto equivalentes", Co2Calculator.kmEnAutoEquivalentes(estado.co2Total).toFloat(), Color(0xFF2196F3), Icons.Filled.DirectionsCar, "km"),
                            SeccionGrafico("Productos rescatados", estado.unidades.toFloat(), PrimaryOrange, Icons.Filled.ShoppingBag, "unidades"),
                            SeccionGrafico("Días de un árbol equivalentes", Co2Calculator.diasDeArbolEquivalentes(estado.co2Total).toFloat(), Color(0xFF009688), Icons.Filled.Forest, "días")
                        )
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("Historial de vouchers", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                items(estado.compras, key = { it.id }) { compra ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .clickable { onVoucher(compra.id) },
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(1.dp)
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(compra.codigoVoucher, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = PrimaryOrange)
                                EstadoVoucherChip(compra.estado)
                                Text(formatoFecha.format(Date(compra.fecha)), fontSize = 12.sp, color = TextSecondary)
                                Text("${compra.items.sumOf { it.cantidad }} productos · ${compra.total.formatoPrecio()}", fontSize = 13.sp)
                                Text("-${compra.co2TotalKg.formatoKg()} CO₂", color = EcoGreen, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Icon(Icons.AutoMirrored.Filled.ArrowForwardIos, null, tint = TextSecondary, modifier = Modifier.size(16.dp).alpha(0.7f))
                        }
                    }
                }
            }
        }
    }
}

/** Muestra si el voucher sigue pendiente de retiro o ya fue retirado (dato de ms-vouchers). */
@Composable
private fun EstadoVoucherChip(estado: EstadoVoucher) {
    val color = if (estado == EstadoVoucher.RETIRADO) TextSecondary else SuccessGreen
    Text(
        estado.etiqueta,
        color = color,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .background(color.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}
