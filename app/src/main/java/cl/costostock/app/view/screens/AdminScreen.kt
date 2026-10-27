package cl.costostock.app.view.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.costostock.app.model.PreguntaPorModerar
import cl.costostock.app.model.Producto
import cl.costostock.app.model.Usuario
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import cl.costostock.app.view.components.Co2Chip
import cl.costostock.app.view.components.CostoTopBar
import cl.costostock.app.view.components.EstadoVacio
import cl.costostock.app.view.components.ImagenProducto
import cl.costostock.app.view.components.PrecioConDescuento
import cl.costostock.app.view.theme.BadgeRed
import cl.costostock.app.view.theme.PrimaryOrange
import cl.costostock.app.view.theme.SuccessGreen
import cl.costostock.app.view.theme.TextSecondary
import cl.costostock.app.viewmodel.AdminViewModel
import cl.costostock.app.viewmodel.AppViewModelProvider

/** Panel del administrador: valida proveedores y aprueba publicaciones. */
@Composable
fun AdminScreen(viewModel: AdminViewModel = viewModel(factory = AppViewModelProvider.Factory)) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var pestana by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(estado.mensaje) {
        estado.mensaje?.let {
            snackbar.showSnackbar(it)
            viewModel.mensajeMostrado()
        }
    }

    Scaffold(
        topBar = { CostoTopBar("Panel de administración") },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(
                selectedTabIndex = pestana,
                containerColor = Color.White,
                indicator = { posiciones ->
                    TabRowDefaults.SecondaryIndicator(Modifier.tabIndicatorOffset(posiciones[pestana]), color = PrimaryOrange)
                }
            ) {
                TabConConteo("Ofertas", estado.publicaciones.size, pestana == 0) { pestana = 0 }
                TabConConteo("Tiendas", estado.proveedores.size, pestana == 1) { pestana = 1 }
                TabConConteo("Preguntas", estado.preguntas.size, pestana == 2) { pestana = 2 }
            }
            // Transición deslizante entre pestañas
            AnimatedContent(
                targetState = pestana,
                transitionSpec = {
                    val direccion = if (targetState > initialState) 1 else -1
                    (slideInHorizontally { it * direccion } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it * direccion } + fadeOut())
                },
                label = "pestanasAdmin"
            ) { seleccion ->
                if (seleccion == 2) {
                    if (estado.preguntas.isEmpty()) {
                        EstadoVacio(Icons.Filled.DoneAll, "Todo al día", "No hay preguntas esperando moderación.")
                    } else {
                        LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(estado.preguntas, key = { it.pregunta.id }) { p ->
                                PreguntaPendiente(
                                    p,
                                    onAprobar = { viewModel.aprobarPregunta(p) },
                                    onRechazar = { viewModel.rechazarPregunta(p) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    }
                } else if (seleccion == 0) {
                    if (estado.publicaciones.isEmpty()) {
                        EstadoVacio(Icons.Filled.DoneAll, "Todo al día", "No hay publicaciones pendientes de aprobación.")
                    } else {
                        LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(estado.publicaciones, key = { it.id }) { p ->
                                PublicacionPendiente(
                                    p,
                                    onAprobar = { viewModel.aprobarPublicacion(p) },
                                    onRechazar = { viewModel.rechazarPublicacion(p) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    }
                } else {
                    if (estado.proveedores.isEmpty()) {
                        EstadoVacio(Icons.Filled.DoneAll, "Todo al día", "No hay proveedores esperando validación.")
                    } else {
                        LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(estado.proveedores, key = { it.id }) { u ->
                                ProveedorPendiente(
                                    u,
                                    onAprobar = { viewModel.aprobarProveedor(u) },
                                    onRechazar = { viewModel.rechazarProveedor(u) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabConConteo(titulo: String, conteo: Int, seleccionada: Boolean, onClick: () -> Unit) {
    Tab(
        selected = seleccionada,
        onClick = onClick,
        selectedContentColor = PrimaryOrange,
        unselectedContentColor = TextSecondary,
        text = {
            BadgedBox(badge = { if (conteo > 0) Badge { Text("$conteo") } }) {
                Text(titulo, modifier = Modifier.padding(end = 14.dp))
            }
        }
    )
}

@Composable
private fun BotonesAprobacion(onAprobar: () -> Unit, onRechazar: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(onClick = onRechazar, modifier = Modifier.weight(1f)) {
            Icon(Icons.Filled.Close, null, tint = BadgeRed)
            Text(" Rechazar", color = BadgeRed)
        }
        Button(
            onClick = onAprobar,
            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Filled.Check, null)
            Text(" Aprobar")
        }
    }
}

@Composable
private fun PublicacionPendiente(p: Producto, onAprobar: () -> Unit, onRechazar: () -> Unit, modifier: Modifier) {
    Card(modifier = modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(1.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row {
                ImagenProducto(p.imagen, p.nombre, Modifier.size(80.dp).clip(RoundedCornerShape(10.dp)))
                Spacer(Modifier.width(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(p.nombre, fontWeight = FontWeight.Bold)
                    Text("${p.nombreProveedor} · ${p.categoria}", color = TextSecondary, fontSize = 12.sp)
                    PrecioConDescuento(p.precioOriginal, p.precioOferta, p.descuentoPorcentaje)
                    Text("Stock ${p.stock} · ${p.puntoRetiro}, ${p.comuna}", fontSize = 12.sp, color = TextSecondary)
                }
            }
            Text(p.descripcion, fontSize = 13.sp)
            Co2Chip(p.co2PorUnidadKg)
            BotonesAprobacion(onAprobar, onRechazar)
        }
    }
}

/** Pregunta de un comprador que no se publica hasta que el administrador la aprueba. */
@Composable
private fun PreguntaPendiente(p: PreguntaPorModerar, onAprobar: () -> Unit, onRechazar: () -> Unit, modifier: Modifier) {
    Card(modifier = modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(1.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.QuestionAnswer, null, tint = PrimaryOrange, modifier = Modifier.size(18.dp))
                Text(" ${p.nombreProducto}", fontWeight = FontWeight.Bold)
            }
            Text("Tienda: ${p.nombreTienda} · ${formatoFechaAdmin.format(Date(p.pregunta.fecha))}", color = TextSecondary, fontSize = 12.sp)
            Text(
                "${p.pregunta.nombreUsuario} pregunta: “${p.pregunta.texto}”",
                fontSize = 14.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF4F4F4), RoundedCornerShape(8.dp))
                    .padding(10.dp)
            )
            BotonesAprobacion(onAprobar, onRechazar)
        }
    }
}

private val formatoFechaAdmin = SimpleDateFormat("dd/MM HH:mm", Locale("es", "CL"))

@Composable
private fun ProveedorPendiente(u: Usuario, onAprobar: () -> Unit, onRechazar: () -> Unit, modifier: Modifier) {
    Card(modifier = modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(1.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(u.nombreComercial ?: u.nombre, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text("RUT ${u.rut.orEmpty()}", color = TextSecondary)
            if (u.direccion != null) {
                Text("Tienda: ${u.direccion}, ${u.comuna.orEmpty()}", fontSize = 13.sp)
            }
            Text("Contacto: ${u.nombre} · ${u.email}", fontSize = 13.sp)
            Spacer(Modifier.size(4.dp))
            BotonesAprobacion(onAprobar, onRechazar)
        }
    }
}
