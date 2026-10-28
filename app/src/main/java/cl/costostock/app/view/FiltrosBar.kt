package cl.costostock.app.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FilterAltOff
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.costostock.app.view.theme.BorderGray
import cl.costostock.app.view.theme.PrimaryOrange
import cl.costostock.app.viewmodel.FiltrosHome

/** Filtros de categorías en franja horizontal deslizable (estilo píldora) idéntico al de la referencia. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FiltrosBar(
    filtros: FiltrosHome,
    cercaniaActiva: Boolean,
    categorias: List<String>,
    ubicando: Boolean,
    onCategoriaChange: (String) -> Unit,
    onOrdenarCercania: () -> Unit,
    onLimpiarFiltros: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        // Franja horizontal deslizable de categorías (estilo píldora)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(categorias) { categoria ->
                val seleccionada = filtros.categoria == categoria
                FilterChip(
                    selected = seleccionada,
                    onClick = { onCategoriaChange(categoria) },
                    label = {
                        Text(
                            categoria,
                            fontSize = 13.sp,
                            fontWeight = if (seleccionada) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Color.White,
                        labelColor = Color.DarkGray,
                        selectedContainerColor = PrimaryOrange,
                        selectedLabelColor = Color.White
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = seleccionada,
                        borderColor = BorderGray,
                        selectedBorderColor = PrimaryOrange
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            FilterChip(
                selected = cercaniaActiva,
                onClick = onOrdenarCercania,
                enabled = !ubicando,
                label = { Text("Más cercanos a mí", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                shape = RoundedCornerShape(20.dp),
                leadingIcon = {
                    when {
                        ubicando -> CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        cercaniaActiva -> Icon(Icons.Filled.Check, null, modifier = Modifier.size(16.dp))
                        else -> Icon(Icons.Filled.MyLocation, null, modifier = Modifier.size(16.dp))
                    }
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = PrimaryOrange,
                    selectedLabelColor = Color.White,
                    selectedLeadingIconColor = Color.White,
                    containerColor = Color.White
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = cercaniaActiva,
                    borderColor = BorderGray,
                    selectedBorderColor = PrimaryOrange
                )
            )
            Spacer(Modifier.width(8.dp))
            if (filtros.activos) {
                OutlinedButton(
                    onClick = onLimpiarFiltros,
                    border = BorderStroke(1.dp, PrimaryOrange),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Icon(Icons.Filled.FilterAltOff, null, tint = PrimaryOrange, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Limpiar", color = PrimaryOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
