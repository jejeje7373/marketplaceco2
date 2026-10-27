package cl.costostock.app.view.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import cl.costostock.app.domain.validation.CampoForm
import cl.costostock.app.view.theme.BadgeRed
import cl.costostock.app.view.theme.BorderGray
import cl.costostock.app.view.theme.PrimaryOrange
import cl.costostock.app.view.theme.SuccessGreen

/**
 * Campo de texto con retroalimentación visual por campo:
 * ícono descriptivo, borde rojo/verde, ícono de estado y mensaje de error animado.
 * La regla de validación NO vive aquí: el ViewModel entrega el [campo] ya validado.
 */
@Composable
fun CampoValidado(
    campo: CampoForm,
    onValorChange: (String) -> Unit,
    etiqueta: String,
    icono: ImageVector,
    modifier: Modifier = Modifier,
    ayuda: String? = null,
    tipoTeclado: KeyboardType = KeyboardType.Text,
    esPassword: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLength: Int? = null,
    habilitado: Boolean = true,
    transformacion: VisualTransformation = VisualTransformation.None
) {
    var mostrarPassword by remember { mutableStateOf(false) }
    val colorEstado = when {
        campo.mostrarError -> BadgeRed
        campo.esValido -> SuccessGreen
        else -> PrimaryOrange
    }

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = campo.valor,
            onValueChange = { nuevo ->
                if (maxLength == null || nuevo.length <= maxLength) onValorChange(nuevo)
            },
            label = { Text(etiqueta) },
            leadingIcon = {
                Icon(icono, contentDescription = null, tint = if (campo.mostrarError) BadgeRed else colorEstado)
            },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (esPassword) {
                        IconButton(onClick = { mostrarPassword = !mostrarPassword }) {
                            Icon(
                                if (mostrarPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (mostrarPassword) "Ocultar contraseña" else "Mostrar contraseña"
                            )
                        }
                    }
                    // Ícono de estado con transición suave entre error / válido
                    Crossfade(
                        targetState = when {
                            campo.mostrarError -> 1
                            campo.esValido -> 2
                            else -> 0
                        },
                        label = "iconoEstado"
                    ) { estado ->
                        when (estado) {
                            1 -> Icon(Icons.Filled.Error, "Campo con error", tint = BadgeRed, modifier = Modifier.padding(end = 8.dp))
                            2 -> Icon(Icons.Filled.CheckCircle, "Campo válido", tint = SuccessGreen, modifier = Modifier.padding(end = 8.dp))
                            else -> Spacer(Modifier.width(0.dp))
                        }
                    }
                }
            },
            isError = campo.mostrarError,
            singleLine = singleLine,
            minLines = minLines,
            enabled = habilitado,
            visualTransformation = if (esPassword && !mostrarPassword) PasswordVisualTransformation() else transformacion,
            keyboardOptions = KeyboardOptions(keyboardType = tipoTeclado),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colorEstado,
                unfocusedBorderColor = if (campo.esValido) SuccessGreen else BorderGray,
                focusedLabelColor = colorEstado
            ),
            modifier = Modifier.fillMaxWidth()
        )
        MensajeCampo(campo = campo, ayuda = ayuda)
    }
}

/** Mensaje bajo el campo: error animado o texto de ayuda. */
@Composable
fun MensajeCampo(campo: CampoForm, ayuda: String? = null) {
    AnimatedVisibility(
        visible = campo.mostrarError,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 12.dp, top = 4.dp)
        ) {
            Icon(Icons.Filled.Error, contentDescription = null, tint = BadgeRed, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(campo.error.orEmpty(), color = BadgeRed, style = MaterialTheme.typography.bodySmall)
        }
    }
    if (!campo.mostrarError && ayuda != null) {
        Text(
            ayuda,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 12.dp, top = 4.dp)
        )
    }
}

/** Lista desplegable con la misma retroalimentación visual que los campos de texto. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectorValidado(
    campo: CampoForm,
    opciones: List<String>,
    onSeleccion: (String) -> Unit,
    etiqueta: String,
    icono: ImageVector,
    modifier: Modifier = Modifier
) {
    var expandido by remember { mutableStateOf(false) }
    val colorEstado = when {
        campo.mostrarError -> BadgeRed
        campo.esValido -> SuccessGreen
        else -> PrimaryOrange
    }
    Column(modifier = modifier.fillMaxWidth()) {
        ExposedDropdownMenuBox(expanded = expandido, onExpandedChange = { expandido = it }) {
            OutlinedTextField(
                value = campo.valor,
                onValueChange = {},
                readOnly = true,
                label = { Text(etiqueta) },
                placeholder = { Text("Selecciona una opción") },
                leadingIcon = { Icon(icono, contentDescription = null, tint = colorEstado) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandido) },
                isError = campo.mostrarError,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colorEstado,
                    unfocusedBorderColor = if (campo.esValido) SuccessGreen else BorderGray
                ),
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(expanded = expandido, onDismissRequest = { expandido = false }) {
                opciones.forEach { opcion ->
                    DropdownMenuItem(
                        text = { Text(opcion) },
                        onClick = {
                            onSeleccion(opcion)
                            expandido = false
                        }
                    )
                }
            }
        }
        MensajeCampo(campo = campo)
    }
}
