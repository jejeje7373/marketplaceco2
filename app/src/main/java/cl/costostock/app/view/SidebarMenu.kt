package cl.costostock.app.view

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.costostock.app.model.Categoria
import cl.costostock.app.view.theme.PrimaryOrange
import cl.costostock.app.view.theme.TextPrimary
import cl.costostock.app.view.theme.TextSecondary

@Composable
fun SidebarMenu(
    categorias: List<Categoria>,
    categoriaSeleccionada: String,
    onCategoriaClick: (String) -> Unit,
    onCloseDrawer: () -> Unit
) {
    ModalDrawerSheet(
        modifier = Modifier.fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = "Menú",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))

            // Section Explorar
            Text(
                text = "EXPLORAR",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextSecondary,
                modifier = Modifier.padding(start = 12.dp, bottom = 4.dp)
            )

            NavigationDrawerItem(
                label = { Text("🏠 Inicio") },
                selected = false,
                onClick = onCloseDrawer
            )
            NavigationDrawerItem(
                label = { Text("🏷️ Últimas ofertas") },
                selected = false,
                onClick = onCloseDrawer
            )
            NavigationDrawerItem(
                label = { Text("🏪 Vende con nosotros") },
                selected = false,
                onClick = onCloseDrawer
            )
            NavigationDrawerItem(
                label = { Text("❓ Centro de ayuda") },
                selected = false,
                onClick = onCloseDrawer
            )
            NavigationDrawerItem(
                label = { Text("📦 Consulta tu pedido") },
                selected = false,
                onClick = onCloseDrawer
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Section Compra
            Text(
                text = "COMPRA",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextSecondary,
                modifier = Modifier.padding(start = 12.dp, bottom = 4.dp)
            )
            NavigationDrawerItem(
                label = { Text("🛒 Carrito") },
                selected = false,
                onClick = onCloseDrawer
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Section Panel
            Text(
                text = "PANEL",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextSecondary,
                modifier = Modifier.padding(start = 12.dp, bottom = 4.dp)
            )
            NavigationDrawerItem(
                label = { Text("🔑 Iniciar sesión") },
                selected = false,
                onClick = onCloseDrawer
            )

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))

            // Section Categorías
            Text(
                text = "CATEGORÍAS",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextSecondary,
                modifier = Modifier.padding(start = 12.dp, bottom = 4.dp)
            )

            categorias.forEach { cat ->
                val isSelected = cat.nombre == categoriaSeleccionada
                NavigationDrawerItem(
                    label = { Text(cat.nombre) },
                    selected = isSelected,
                    onClick = {
                        onCategoriaClick(cat.nombre)
                        onCloseDrawer()
                    },
                    colors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = PrimaryOrange.copy(alpha = 0.1f),
                        selectedTextColor = PrimaryOrange
                    )
                )
            }
        }
    }
}
