package cl.costostock.app.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.costostock.app.model.Producto
import cl.costostock.app.view.components.Co2Chip
import cl.costostock.app.view.components.ContadorRegresivo
import cl.costostock.app.view.components.ImagenProducto
import cl.costostock.app.view.components.PrecioConDescuento
import cl.costostock.app.view.theme.BadgeRed
import cl.costostock.app.view.theme.BorderGray
import cl.costostock.app.view.theme.CardWhite
import cl.costostock.app.view.theme.TextPrimary
import cl.costostock.app.view.theme.TextSecondary
import java.util.Locale

@Composable
fun ProductoCard(
    producto: Producto,
    distanciaKm: Double?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        border = BorderStroke(1.dp, BorderGray.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box {
                ImagenProducto(
                    imagen = producto.imagen,
                    descripcion = producto.nombre,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                )
                ContadorRegresivo(
                    vigenciaHasta = producto.vigenciaHasta,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .background(Color.White.copy(alpha = 0.9f), RoundedCornerShape(8.dp))
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = producto.nombre,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    minLines = 2
                )
                PrecioConDescuento(producto.precioOriginal, producto.precioOferta, producto.descuentoPorcentaje)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Inventory2, contentDescription = "Stock", tint = TextSecondary, modifier = Modifier.size(13.dp))
                    Text(
                        text = " Quedan ${producto.stock}",
                        fontSize = 12.sp,
                        color = if (producto.stock <= 5) BadgeRed else TextSecondary,
                        fontWeight = if (producto.stock <= 5) FontWeight.Bold else FontWeight.Normal
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.LocationOn, contentDescription = "Ubicación", tint = TextSecondary, modifier = Modifier.size(13.dp))
                    val distancia = distanciaKm?.let { String.format(Locale.US, " · %.1f km", it) }.orEmpty()
                    Text(
                        text = " ${producto.comuna}$distancia",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(2.dp))
                Co2Chip(kg = producto.co2PorUnidadKg)
            }
        }
    }
}
