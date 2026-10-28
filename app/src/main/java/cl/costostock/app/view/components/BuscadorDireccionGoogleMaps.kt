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
import cl.costostock.app.view.theme.BorderGray
import cl.costostock.app.view.theme.PrimaryOrange
import cl.costostock.app.view.theme.TextSecondary

data class SugerenciaDireccion(val principal: String, val secundaria: String, val direccionCompleta: String, val comuna: String)

/** Componente de búsqueda de dirección con sugerencias desplegables idénticas a Google Maps (como en la imagen). */
@Composable
fun BuscadorDireccionGoogleMaps(
    valorDireccion: String,
    onDireccionChange: (String) -> Unit,
    onComunaSeleccionada: (String) -> Unit,
    etiqueta: String = "Dirección",
    modifier: Modifier = Modifier
) {
    var expandido by remember { mutableStateOf(false) }

    val baseSugerencias = listOf(
        SugerenciaDireccion("Libertad Copec", "Viña del Mar", "Av. Libertad Copec 1150", "Viña del Mar"),
        SugerenciaDireccion("Libertad", "Viña del Mar", "Av. Libertad 500", "Viña del Mar"),
        SugerenciaDireccion("Poniente Libertad", "Viña del Mar", "3 Poniente / Libertad", "Viña del Mar"),
        SugerenciaDireccion("LIBERTAD 549", "Avenida Libertad, Valparaíso", "Avenida Libertad 549", "Valparaíso"),
        SugerenciaDireccion("Avenida Libertad", "Viña del Mar", "Avenida Libertad", "Viña del Mar"),
        SugerenciaDireccion("Pedro Montt 2010", "Valparaíso", "Av. Pedro Montt 2010", "Valparaíso"),
        SugerenciaDireccion("Blanco 1131", "Valparaíso", "Blanco 1131", "Valparaíso"),
        SugerenciaDireccion("Av. Los Carrera 880", "Quilpué", "Av. Los Carrera 880", "Quilpué"),
        SugerenciaDireccion("Av. Borgoño 21300", "Concón", "Av. Borgoño 21300", "Concón"),
        SugerenciaDireccion("Av. Valparaíso 650", "Villa Alemana", "Av. Valparaíso 650", "Villa Alemana")
    )

    val sugerenciasFiltradas = remember(valorDireccion) {
        if (valorDireccion.isBlank()) emptyList()
        else baseSugerencias.filter {
            it.direccionCompleta.contains(valorDireccion, ignoreCase = true) ||
            it.principal.contains(valorDireccion, ignoreCase = true) ||
            it.secundaria.contains(valorDireccion, ignoreCase = true)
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

            // Dropdown de sugerencias estilo Google Maps justo abajito del input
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
                                        onDireccionChange(sug.principal)
                                        onComunaSeleccionada(sug.comuna)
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
                                                append(sug.principal)
                                            }
                                            withStyle(style = SpanStyle(fontWeight = FontWeight.Normal, color = TextSecondary)) {
                                                append(" ${sug.secundaria}")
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
