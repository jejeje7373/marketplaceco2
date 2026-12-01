package cl.costostock.app.view.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.costostock.app.model.Catalogos
import cl.costostock.app.model.Rol
import cl.costostock.app.model.Usuario
import cl.costostock.app.view.components.BotonPrincipal
import cl.costostock.app.view.components.BuscadorDireccion
import cl.costostock.app.view.components.CampoValidado
import cl.costostock.app.view.components.SelectorValidado
import cl.costostock.app.view.components.CostoTopBar
import cl.costostock.app.view.components.sacudir
import cl.costostock.app.view.theme.BadgeRed
import cl.costostock.app.view.theme.BorderGray
import cl.costostock.app.view.theme.PrimaryOrange
import cl.costostock.app.view.theme.SuccessGreen
import cl.costostock.app.view.theme.TextSecondary
import cl.costostock.app.view.theme.WarningAmber
import cl.costostock.app.viewmodel.AppViewModelProvider
import cl.costostock.app.viewmodel.RegistroViewModel

@Composable
fun RegistroScreen(
    onRegistrado: (Usuario) -> Unit,
    onVolver: () -> Unit,
    viewModel: RegistroViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(estado.usuarioRegistrado) {
        estado.usuarioRegistrado?.let(onRegistrado)
    }

    Scaffold(topBar = { CostoTopBar("Crear cuenta", onVolver = onVolver) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .sacudir(estado.intentosFallidos),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("¿Cómo usarás Costo Stock?", fontWeight = FontWeight.SemiBold)
            val roles = listOf(Rol.COMPRADOR, Rol.PROVEEDOR)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                roles.forEachIndexed { i, rol ->
                    SegmentedButton(
                        selected = estado.rol == rol,
                        onClick = { viewModel.onRolChange(rol) },
                        shape = SegmentedButtonDefaults.itemShape(i, roles.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = PrimaryOrange.copy(alpha = 0.15f),
                            activeContentColor = PrimaryOrange
                        )
                    ) { Text(if (rol == Rol.COMPRADOR) "Quiero comprar" else "Quiero vender") }
                }
            }

            CampoValidado(estado.nombre, viewModel::onNombreChange, "Nombre completo", Icons.Filled.Person)
            CampoValidado(
                estado.email, viewModel::onEmailChange, "Correo electrónico", Icons.Filled.Email,
                tipoTeclado = KeyboardType.Email
            )
            CampoValidado(
                estado.telefono, viewModel::onTelefonoChange, "Teléfono", Icons.Filled.Phone,
                tipoTeclado = KeyboardType.Phone, ayuda = "Ej: +56 9 1234 5678"
            )

            // Campos extra solo para proveedores, con animación de entrada/salida
            AnimatedVisibility(
                visible = estado.esProveedor,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CampoValidado(
                        estado.nombreComercial, viewModel::onNombreComercialChange,
                        "Nombre del comercio", Icons.Filled.Store
                    )
                    CampoValidado(
                        estado.rut, viewModel::onRutChange, "RUT de la empresa", Icons.Filled.Badge,
                        ayuda = "Ej: 76.123.456-0", maxLength = 12
                    )
                    BuscadorDireccion(
                        valorDireccion = estado.direccionTienda.valor,
                        onDireccionChange = viewModel::onDireccionTiendaChange,
                        onSugerenciaElegida = viewModel::onSugerenciaElegida,
                        etiqueta = "Dirección de la tienda"
                    )

                    SelectorValidado(
                        estado.comunaTienda, Catalogos.nombresComunas, viewModel::onComunaTiendaChange,
                        "Comuna (V Región)", Icons.Filled.LocationCity
                    )

                    var mostrarMapaRegistro by remember { mutableStateOf(false) }
                    OutlinedButton(
                        onClick = { mostrarMapaRegistro = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Map, null, tint = PrimaryOrange)
                        Spacer(Modifier.width(6.dp))
                        Text("Señalar ubicación exacta en el mapa", color = PrimaryOrange)
                    }
                    Text(
                        estado.ubicacionTienda?.let { "📍 Punto exacto: %.5f, %.5f".format(it.latitud, it.longitud) }
                            ?: "Si no eliges un punto, se usará el centro de la comuna.",
                        fontSize = 12.sp,
                        color = if (estado.ubicacionTienda != null) SuccessGreen else TextSecondary
                    )

                    if (mostrarMapaRegistro) {
                        cl.costostock.app.view.components.MapaSelectorDialog(
                            ubicacionInicial = estado.ubicacionTienda,
                            onUbicacionSeleccionada = viewModel::setUbicacionMapa,
                            onCerrar = { mostrarMapaRegistro = false }
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(WarningAmber.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = TextSecondary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Tu cuenta de proveedor será validada por un administrador antes de publicar.",
                            fontSize = 13.sp
                        )
                    }
                }
            }

            CampoValidado(
                estado.password, viewModel::onPasswordChange, "Contraseña", Icons.Filled.Lock,
                tipoTeclado = KeyboardType.Password, esPassword = true,
                ayuda = "Mínimo 8 caracteres, una mayúscula y un número"
            )
            IndicadorFortaleza(estado.fortalezaPassword, visible = estado.password.valor.isNotEmpty())
            CampoValidado(
                estado.confirmar, viewModel::onConfirmarChange, "Repetir contraseña", Icons.Filled.LockReset,
                tipoTeclado = KeyboardType.Password, esPassword = true
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = estado.terminosAceptados,
                    onCheckedChange = viewModel::onTerminosChange,
                    colors = CheckboxDefaults.colors(
                        checkedColor = PrimaryOrange,
                        uncheckedColor = if (estado.errorTerminos != null) BadgeRed else TextSecondary
                    )
                )
                Text(
                    "Acepto el tratamiento de mis datos personales según la Ley 19.628 y Ley 21.719",
                    fontSize = 13.sp
                )
            }
            AnimatedVisibility(visible = estado.errorTerminos != null) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 12.dp)) {
                    Icon(Icons.Filled.Error, null, tint = BadgeRed, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(estado.errorTerminos.orEmpty(), color = BadgeRed, style = MaterialTheme.typography.bodySmall)
                }
            }

            AnimatedVisibility(visible = estado.errorGeneral != null) {
                Text(
                    estado.errorGeneral.orEmpty(), color = BadgeRed, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BadgeRed.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                        .padding(10.dp)
                )
            }

            BotonPrincipal(
                texto = "Crear cuenta",
                onClick = viewModel::registrar,
                cargando = estado.cargando,
                icono = Icons.Filled.PersonAdd
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Barra animada que muestra qué tan segura es la contraseña. */
@Composable
private fun IndicadorFortaleza(nivel: Int, visible: Boolean) {
    val progreso by animateFloatAsState(targetValue = nivel / 4f, label = "fortaleza")
    val color by animateColorAsState(
        targetValue = when (nivel) {
            0, 1 -> BadgeRed
            2 -> WarningAmber
            else -> SuccessGreen
        },
        label = "colorFortaleza"
    )
    val texto = when (nivel) {
        0, 1 -> "Débil"
        2 -> "Media"
        3 -> "Buena"
        else -> "Excelente"
    }
    AnimatedVisibility(visible = visible) {
        Column(Modifier.padding(horizontal = 4.dp)) {
            Box {
                LinearProgressIndicator(
                    progress = { progreso },
                    color = color,
                    trackColor = BorderGray,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                )
            }
            Text("Seguridad: $texto", fontSize = 12.sp, color = color, modifier = Modifier.padding(top = 2.dp))
        }
    }
}
