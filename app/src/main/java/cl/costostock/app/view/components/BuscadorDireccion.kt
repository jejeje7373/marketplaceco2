package cl.costostock.app.view.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.costostock.app.model.Catalogos
import cl.costostock.app.model.DireccionSugerida
import cl.costostock.app.view.theme.BorderGray
import cl.costostock.app.view.theme.PrimaryOrange
import cl.costostock.app.view.theme.TextSecondary

/**
 * Campo de dirección con sugerencias. Busca en la lista local Catalogos.direccionesSugeridas,
 * no usa internet. Para otra dirección se puede escribir a mano o elegir el punto en el mapa.
 */
@Composable
fun BuscadorDireccion(
    valorDireccion: String,
    onDireccionChange: (String) -> Unit,
    onSugerenciaElegida: (DireccionSugerida) -> Unit,
    etiqueta: String = "Dirección",
    modifier: Modifier = Modifier
) {
    var expandido by remember { mutableStateOf(false) }

    val sugerenciasFiltradas = remember(valorDireccion) {
        if (valorDireccion.isBlank()) emptyList()
        else Catalogos.direccionesSugeridas.filter {
            it.direccion.contains(valorDireccion, ignoreCase = true) ||
                it.comuna.contains(valorDireccion, ignoreCase = true)
        }
    }

    Box(modifier = modifier) {
        Column(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = valorDireccion,
                onValueChange = { nuevo ->
                    onDireccionChange(nuevo)
                    expandido = true
                },
                label = { Text(etiqueta) },
                placeholder = { Text("Ej: Av. Libertad 1150", color = TextSecondary) },
                leadingIcon = { Icon(Icons.Filled.LocationOn, null, tint = PrimaryOrange) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryOrange,
                    unfocusedBorderColor = BorderGray,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Sugerencias debajo del campo
            if (expandido && sugerenciasFiltradas.isNotEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(8.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        sugerenciasFiltradas.forEach { sug ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSugerenciaElegida(sug)
                                        expandido = false
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = buildAnnotatedString {
                                            withStyle(style = SpanStyle(fontWeight = FontWeight.Bold, color = Color.Black)) {
                                                append(sug.direccion)
                                            }
                                            withStyle(style = SpanStyle(fontWeight = FontWeight.Normal, color = TextSecondary)) {
                                                append(" ${sug.comuna}")
                                            }
                                        },
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
