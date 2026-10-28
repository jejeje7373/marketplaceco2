package cl.costostock.app.view.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.costostock.app.model.Catalogos
import cl.costostock.app.model.formatoKg
import cl.costostock.app.nativo.FotoHelper
import cl.costostock.app.view.components.BotonPrincipal
import cl.costostock.app.view.components.BuscadorDireccionGoogleMaps
import cl.costostock.app.view.components.CampoValidado
import cl.costostock.app.view.components.Co2Chip
import cl.costostock.app.view.components.CostoTopBar
import cl.costostock.app.view.components.ImagenProducto
import cl.costostock.app.view.components.SelectorValidado
import cl.costostock.app.view.components.sacudir
import cl.costostock.app.view.theme.BadgeRed
import cl.costostock.app.view.theme.BorderGray
import cl.costostock.app.view.theme.EcoGreen
import cl.costostock.app.view.theme.PrimaryOrange
import cl.costostock.app.view.theme.SuccessGreen
import cl.costostock.app.view.theme.TextSecondary
import cl.costostock.app.view.theme.WarningAmber
import cl.costostock.app.viewmodel.AppViewModelProvider
import cl.costostock.app.viewmodel.PublicarProductoViewModel
import java.io.File

@Composable
fun PublicarProductoScreen(
    onPublicado: () -> Unit,
    viewModel: PublicarProductoViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    // Ruta del archivo donde la cámara guardará la foto (sobrevive a la rotación)
    var fotoPendiente by rememberSaveable { mutableStateOf<String?>(null) }

    // ---------- Recurso nativo: cámara ----------
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { exito ->
        val ruta = fotoPendiente
        if (exito && ruta != null) viewModel.onImagenSeleccionada(ruta)
        else ruta?.let { File(it).delete() }
        fotoPendiente = null
    }
    val permisoCamara = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        if (concedido) {
            val (archivo, uri) = FotoHelper.nuevaFoto(context)
            fotoPendiente = archivo.absolutePath
            camara.launch(uri)
        } else {
            viewModel.onPermisoDenegado("cámara")
        }
    }
    // Galería con el selector del sistema (no requiere permisos de almacenamiento)
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.onImagenSeleccionada(FotoHelper.copiarDesdeGaleria(context, uri)?.absolutePath)
    }
    // ---------- Recurso nativo: GPS ----------
    val permisoUbicacion = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { resultado ->
        if (resultado.values.any { it }) viewModel.usarUbicacionActual() else viewModel.onPermisoDenegado("ubicación")
    }

    LaunchedEffect(estado.mensaje) {
        estado.mensaje?.let {
            snackbar.showSnackbar(it)
            viewModel.mensajeMostrado()
        }
    }
    LaunchedEffect(estado.publicado) {
        if (estado.publicado) {
            viewModel.reiniciar()
            onPublicado()
        }
    }

    Scaffold(
        topBar = { CostoTopBar("Publicar excedente") },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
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
            if (!estado.proveedorAprobado) {
                Text(
                    "⏳ Tu cuenta aún no fue validada por el administrador. Podrás publicar cuando sea aprobada.",
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(WarningAmber.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                        .padding(12.dp)
                )
            }

            // ---------- Foto ----------
            Text("Foto del producto", fontWeight = FontWeight.Bold)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(
                        BorderStroke(2.dp, if (estado.errorImagen != null) BadgeRed else BorderGray),
                        RoundedCornerShape(14.dp)
                    )
                    .background(BorderGray.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = estado.imagen,
                    transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.9f)) togetherWith fadeOut() },
                    label = "foto"
                ) { imagen ->
                    if (imagen != null) {
                        ImagenProducto(imagen, "Foto del producto", Modifier.fillMaxSize())
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.AddAPhoto, null, tint = TextSecondary, modifier = Modifier.size(48.dp))
                            Text("Toma una foto o elige una de la galería", color = TextSecondary)
                        }
                    }
                }
            }
            AnimatedVisibility(visible = estado.errorImagen != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Error, null, tint = BadgeRed, modifier = Modifier.size(14.dp))
                    Text(" ${estado.errorImagen.orEmpty()}", color = BadgeRed, fontSize = 12.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { permisoCamara.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.AddAPhoto, null, tint = PrimaryOrange)
                    Text("  Cámara", color = PrimaryOrange)
                }
                OutlinedButton(
                    onClick = { galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.PhotoLibrary, null, tint = PrimaryOrange)
                    Text("  Galería", color = PrimaryOrange)
                }
            }

            // ---------- Datos del producto ----------
            CampoValidado(estado.nombre, viewModel::onNombreChange, "Nombre del producto", Icons.Filled.Sell, maxLength = 60)
            CampoValidado(
                estado.descripcion, viewModel::onDescripcionChange, "Descripción", Icons.Filled.Description,
                singleLine = false, minLines = 3, maxLength = 300,
                ayuda = "${estado.descripcion.valor.length}/300 · indica fecha de vencimiento o motivo del excedente"
            )
            SelectorValidado(estado.categoria, Catalogos.categorias, viewModel::onCategoriaChange, "Categoría", Icons.Filled.Category)
            estado.co2PorUnidad?.let {
                Co2Chip(it, texto = "Cada unidad vendida evita ${it.formatoKg()} de CO₂")
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CampoValidado(
                    estado.precioOriginal, viewModel::onPrecioOriginalChange, "Original", Icons.Filled.AttachMoney,
                    tipoTeclado = KeyboardType.Number, modifier = Modifier.weight(1f), ayuda = "Precio normal (CLP)"
                )
                CampoValidado(
                    estado.precioOferta, viewModel::onPrecioOfertaChange, "Oferta", Icons.Filled.LocalOffer,
                    tipoTeclado = KeyboardType.Number, modifier = Modifier.weight(1f), ayuda = "Precio rebajado (CLP)"
                )
            }
            estado.descuento?.let {
                Text("Descuento aplicado: $it%", color = SuccessGreen, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CampoValidado(
                    estado.stock, viewModel::onStockChange, "Stock", Icons.Filled.Inventory,
                    tipoTeclado = KeyboardType.Number, modifier = Modifier.weight(1f)
                )
                CampoValidado(
                    estado.vigenciaHoras, viewModel::onVigenciaChange, "Vigencia (horas)", Icons.Filled.Timer,
                    tipoTeclado = KeyboardType.Number, modifier = Modifier.weight(1f), ayuda = "1 a 720 h"
                )
            }

            // ---------- Punto de retiro ----------
            Text("Punto de retiro", fontWeight = FontWeight.Bold)
            BuscadorDireccionGoogleMaps(
                valorDireccion = estado.direccion.valor,
                onDireccionChange = viewModel::onDireccionChange,
                onComunaSeleccionada = viewModel::onComunaChange,
                etiqueta = "Dirección"
            )
            SelectorValidado(estado.comuna, Catalogos.nombresComunas, viewModel::onComunaChange, "Comuna (V Región)", Icons.Filled.LocationCity)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        permisoUbicacion.launch(
                            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                        )
                    },
                    enabled = !estado.ubicando,
                    modifier = Modifier.weight(1f)
                ) {
                    if (estado.ubicando) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Icon(Icons.Filled.MyLocation, null, tint = PrimaryOrange)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("GPS", color = PrimaryOrange)
                }

                var mostrarMapaDialog by remember { mutableStateOf(false) }
                OutlinedButton(
                    onClick = { mostrarMapaDialog = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Map, null, tint = PrimaryOrange)
                    Text(" Señalar en mapa", color = PrimaryOrange)
                }

                if (mostrarMapaDialog) {
                    cl.costostock.app.view.components.MapaSelectorDialog(
                        ubicacionInicial = estado.ubicacionGps,
                        onUbicacionSeleccionada = { coord, dir, com ->
                            viewModel.setUbicacionMapa(coord, dir, com)
                        },
                        onCerrar = { mostrarMapaDialog = false }
                    )
                }
            }

            Text(
                estado.ubicacionGps?.let { " Coordenadas GPS: %.5f, %.5f".format(it.latitud, it.longitud) }
                    ?: "Puedes escribir, elegir una sugerencia, usar el GPS o señalar directamente en el mapa.",
                fontSize = 12.sp,
                color = if (estado.ubicacionGps != null) EcoGreen else TextSecondary
            )

            BotonPrincipal(
                texto = "Publicar producto",
                onClick = viewModel::publicar,
                cargando = estado.publicando,
                habilitado = estado.proveedorAprobado,
                icono = Icons.Filled.Publish
            )
            Text(
                "Tu oferta se publicará de inmediato y aparecerá en el mapa de ofertas cercanas.",
                fontSize = 12.sp, color = TextSecondary
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
