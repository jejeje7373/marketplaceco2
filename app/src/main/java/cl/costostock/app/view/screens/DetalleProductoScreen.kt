package cl.costostock.app.view.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.costostock.app.domain.co2.Co2Calculator
import cl.costostock.app.model.Coordenada
import cl.costostock.app.model.EstadoPublicacion
import cl.costostock.app.model.Pregunta
import cl.costostock.app.model.Producto
import cl.costostock.app.model.formatoEstrellas
import cl.costostock.app.model.formatoKg
import cl.costostock.app.nativo.abrirComoLlegar
import kotlin.math.roundToInt
import androidx.compose.material.icons.filled.WbSunny
import cl.costostock.app.viewmodel.EstadoClima
import cl.costostock.app.view.components.AvatarTienda
import cl.costostock.app.view.components.BotonPrincipal
import cl.costostock.app.view.components.ColorEstrella
import cl.costostock.app.view.components.CampoValidado
import cl.costostock.app.view.components.ContadorRegresivo
import cl.costostock.app.view.components.CostoTopBar
import cl.costostock.app.view.components.EstadoVacio
import cl.costostock.app.view.components.ImagenProducto
import cl.costostock.app.view.components.PrecioConDescuento
import cl.costostock.app.view.components.sacudir
import cl.costostock.app.view.theme.BadgeRed
import cl.costostock.app.view.theme.BorderGray
import cl.costostock.app.view.theme.EcoGreen
import cl.costostock.app.view.theme.EcoGreenLight
import cl.costostock.app.view.theme.PrimaryOrange
import cl.costostock.app.view.theme.TextSecondary
import cl.costostock.app.view.theme.WarningAmber
import cl.costostock.app.viewmodel.AppViewModelProvider
import cl.costostock.app.viewmodel.DetalleProductoViewModel
import cl.costostock.app.viewmodel.DetalleUiState

@Composable
fun DetalleProductoScreen(
    onVolver: () -> Unit,
    onIrAlCarrito: () -> Unit,
    onTienda: (Long) -> Unit,
    viewModel: DetalleProductoViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(estado.form.mensaje) {
        estado.form.mensaje?.let {
            snackbar.showSnackbar(it)
            viewModel.mensajeMostrado()
        }
    }

    Scaffold(
        topBar = {
            CostoTopBar("Detalle de la oferta", onVolver = onVolver) {
                if (estado.esComprador) {
                    IconButton(onClick = onIrAlCarrito) { Icon(Icons.Filled.ShoppingCart, "Ir al carrito") }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        val producto = estado.producto
        when {
            estado.cargando -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PrimaryOrange)
            }
            producto == null -> EstadoVacio(
                icono = Icons.Filled.Inventory2,
                titulo = "Oferta no encontrada",
                mensaje = "Es posible que el proveedor la haya retirado.",
                modifier = Modifier.padding(padding)
            )
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
            ) {
                ImagenProducto(
                    imagen = producto.imagen,
                    descripcion = producto.nombre,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                )
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Cabecera(producto)
                    TarjetaVendedor(estado, onClick = { onTienda(producto.proveedorId) })
                    if (estado.esComprador) SeccionCompra(estado, viewModel)
                    TarjetaCo2(producto, estado.form.cantidad)
                    TarjetaRetiro(producto)
                    TarjetaClima(estado.clima, onReintentar = { viewModel.cargarClima(producto) })
                    Text("Descripción", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(producto.descripcion, color = TextSecondary)
                    HorizontalDivider()
                    SeccionPreguntas(estado, viewModel)
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun Cabecera(producto: Producto) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(producto.nombre, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(producto.categoria, color = TextSecondary, fontSize = 14.sp)
        PrecioConDescuento(producto.precioOriginal, producto.precioOferta, producto.descuentoPorcentaje, grande = true)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ContadorRegresivo(producto.vigenciaHasta, grande = true)
            Text(
                "Quedan ${producto.stock} unidades",
                color = if (producto.stock <= 5) BadgeRed else TextSecondary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/** Vendedor de la oferta: al tocarlo se abre el perfil de la tienda con su catálogo. */
@Composable
private fun TarjetaVendedor(estado: DetalleUiState, onClick: () -> Unit) {
    val producto = estado.producto ?: return
    val tienda = estado.tienda
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = tienda != null, onClick = onClick)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            AvatarTienda(producto.nombreProveedor, 46.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Vendido por", fontSize = 12.sp, color = TextSecondary)
                Text(producto.nombreProveedor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                if (tienda != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Star, null, tint = ColorEstrella, modifier = Modifier.size(14.dp))
                        Text(
                            (tienda.calificacion?.let { " ${it.formatoEstrellas()} (${tienda.numResenas})" } ?: " Nueva") +
                                " · ${tienda.ventas} ventas",
                            fontSize = 13.sp, color = TextSecondary
                        )
                    }
                }
            }
            if (tienda != null) {
                Text("Ver tienda", color = PrimaryOrange, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = PrimaryOrange)
            }
        }
    }
}

@Composable
private fun SeccionCompra(estado: DetalleUiState, viewModel: DetalleProductoViewModel) {
    val producto = estado.producto ?: return
    val vigente = producto.estaVigente()

    // Animación de rebote del botón cuando se agrega un producto al carrito
    val escala = remember { Animatable(1f) }
    LaunchedEffect(estado.form.agregados) {
        if (estado.form.agregados > 0) {
            escala.animateTo(1.08f, tween(100))
            escala.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier.sacudir(estado.form.intentosFallidos)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Cantidad", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                FilledIconButton(
                    onClick = { viewModel.cambiarCantidad(-1) },
                    enabled = estado.form.cantidad > 1,
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = PrimaryOrange.copy(alpha = 0.15f), contentColor = PrimaryOrange)
                ) { Icon(Icons.Filled.Remove, "Restar") }
                Text(
                    "${estado.form.cantidad}", fontSize = 20.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
                FilledIconButton(
                    onClick = { viewModel.cambiarCantidad(+1) },
                    enabled = estado.form.cantidad < producto.stock,
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = PrimaryOrange.copy(alpha = 0.15f), contentColor = PrimaryOrange)
                ) { Icon(Icons.Filled.Add, "Sumar") }
            }
            AnimatedVisibility(visible = estado.form.errorCantidad != null) {
                Text(estado.form.errorCantidad.orEmpty(), color = BadgeRed, fontSize = 12.sp)
            }
            BotonPrincipal(
                texto = if (vigente) "Agregar al carrito" else "Oferta no disponible",
                onClick = viewModel::agregarAlCarrito,
                habilitado = vigente,
                icono = Icons.Filled.AddShoppingCart,
                modifier = Modifier.scale(escala.value)
            )
        }
    }
}

@Composable
private fun TarjetaCo2(producto: Producto, cantidad: Int) {
    val kg = Co2Calculator.co2Evitado(producto.co2PorUnidadKg, cantidad)
    Card(colors = CardDefaults.cardColors(containerColor = EcoGreenLight), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(44.dp)
                    .background(EcoGreen, CircleShape),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Eco, null, tint = Color.White) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.animateContentSize()) {
                Text("Impacto ambiental", fontWeight = FontWeight.Bold, color = EcoGreen)
                Text(
                    "Comprando $cantidad unidad(es) evitas ${kg.formatoKg()} de CO₂",
                    color = EcoGreen, fontSize = 14.sp
                )
                Text(
                    "≈ ${Co2Calculator.kmEnAutoEquivalentes(kg)} km en auto que no se emiten",
                    color = EcoGreen.copy(alpha = 0.8f), fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun TarjetaRetiro(producto: Producto) {
    val context = LocalContext.current
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.LocationOn, null, tint = PrimaryOrange)
                Text(" Punto de retiro", fontWeight = FontWeight.Bold)
            }
            Text("${producto.puntoRetiro}, ${producto.comuna}")
            Text(
                "Coordenadas: %.4f, %.4f".format(producto.latitud, producto.longitud),
                color = TextSecondary, fontSize = 12.sp
            )
            OutlinedButton(onClick = {
                // Abre la app de mapas del dispositivo en el punto de retiro
                abrirComoLlegar(context, Coordenada(producto.latitud, producto.longitud), producto.nombreProveedor)
            }) {
                Icon(Icons.Filled.Directions, null, tint = PrimaryOrange)
                Text(" Cómo llegar", color = PrimaryOrange)
            }
        }
    }
}

/** Clima actual en el punto de retiro, obtenido de la API externa Open-Meteo. */
@Composable
private fun TarjetaClima(clima: EstadoClima, onReintentar: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.WbSunny, null, tint = Color(0xFF1565C0))
                Text(" Clima en el punto de retiro", fontWeight = FontWeight.Bold)
            }
            when (clima) {
                EstadoClima.Cargando -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    Text("  Consultando Open-Meteo...", color = TextSecondary, fontSize = 13.sp)
                }
                is EstadoClima.Listo -> {
                    val c = clima.clima
                    Text(
                        "${c.emoji} ${c.descripcion} · ${c.temperatura.roundToInt()}°C",
                        fontSize = 18.sp, fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Humedad ${c.humedad}% · Viento ${c.viento.roundToInt()} km/h",
                        color = TextSecondary, fontSize = 12.sp
                    )
                    Text(clima.recomendacion, fontSize = 13.sp)
                    Text("Fuente: Open-Meteo (API externa)", color = TextSecondary, fontSize = 10.sp)
                }
                is EstadoClima.Error -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(clima.mensaje, color = TextSecondary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = onReintentar) { Text("Reintentar", color = PrimaryOrange) }
                }
            }
        }
    }
}

@Composable
private fun SeccionPreguntas(estado: DetalleUiState, viewModel: DetalleProductoViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.animateContentSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.QuestionAnswer, null, tint = PrimaryOrange)
            Text(" Preguntas al vendedor", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        if (estado.preguntas.isEmpty()) {
            Text("Aún no hay preguntas sobre este producto.", color = TextSecondary)
        }
        if (estado.esComprador) {
            Text(
                "Las preguntas se publican después de que un administrador las revisa.",
                fontSize = 12.sp, color = TextSecondary
            )
        }
        estado.preguntas.forEach { pregunta ->
            PreguntaItem(pregunta, estado, viewModel)
        }

        if (estado.esComprador) {
            val usadas = estado.preguntasRealizadas
            Text(
                "Puedes hacer hasta 2 preguntas por producto · te quedan ${estado.preguntasDisponibles}",
                fontSize = 12.sp, color = TextSecondary
            )
            LinearProgressIndicator(
                progress = { usadas / 2f },
                color = if (usadas >= 2) BadgeRed else PrimaryOrange,
                trackColor = BorderGray,
                modifier = Modifier.fillMaxWidth()
            )
            if (estado.preguntasDisponibles > 0) {
                CampoValidado(
                    campo = estado.form.pregunta,
                    onValorChange = viewModel::onPreguntaChange,
                    etiqueta = "Escribe tu pregunta",
                    icono = Icons.Filled.QuestionAnswer,
                    singleLine = false,
                    maxLength = 200,
                    ayuda = "${estado.form.pregunta.valor.length}/200"
                )
                BotonPrincipal(
                    texto = "Enviar pregunta",
                    onClick = viewModel::enviarPregunta,
                    cargando = estado.form.enviando,
                    icono = Icons.AutoMirrored.Filled.Send
                )
            }
        }
    }
}

@Composable
private fun EtiquetaModeracion(icono: ImageVector, texto: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(color.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Icon(icono, null, tint = if (color == WarningAmber) TextSecondary else color, modifier = Modifier.size(14.dp))
        Text(" $texto", fontSize = 12.sp, color = TextSecondary)
    }
}

@Composable
private fun PreguntaItem(pregunta: Pregunta, estado: DetalleUiState, viewModel: DetalleProductoViewModel) {
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF4F4F4)), shape = RoundedCornerShape(10.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("${pregunta.nombreUsuario} pregunta:", fontSize = 12.sp, color = TextSecondary)
            Text(pregunta.texto)
            if (pregunta.estado == EstadoPublicacion.PENDIENTE) {
                EtiquetaModeracion(Icons.Filled.HourglassTop, "En revisión: solo tú la ves hasta que el administrador la apruebe", WarningAmber)
            } else if (pregunta.estado == EstadoPublicacion.RECHAZADA) {
                EtiquetaModeracion(Icons.Filled.Block, "No fue aprobada por moderación y no es pública", BadgeRed)
            } else if (pregunta.respuesta != null) {
                Row {
                    Icon(Icons.AutoMirrored.Filled.Reply, null, tint = EcoGreen, modifier = Modifier.size(16.dp))
                    Text(" ${pregunta.respuesta}", color = EcoGreen, fontWeight = FontWeight.Medium)
                }
            } else if (estado.esDueno) {
                if (estado.form.respondiendoId == pregunta.id) {
                    CampoValidado(
                        campo = estado.form.respuesta,
                        onValorChange = viewModel::onRespuestaChange,
                        etiqueta = "Tu respuesta",
                        icono = Icons.AutoMirrored.Filled.Reply,
                        singleLine = false
                    )
                    TextButton(onClick = viewModel::enviarRespuesta) { Text("Publicar respuesta", color = PrimaryOrange) }
                } else {
                    TextButton(onClick = { viewModel.empezarRespuesta(pregunta.id) }) {
                        Text("Responder", color = PrimaryOrange)
                    }
                }
            } else {
                Text("Esperando respuesta del vendedor", fontSize = 12.sp, color = TextSecondary)
            }
        }
    }
}
