package cl.costostock.app.view

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.costostock.app.R
import cl.costostock.app.model.Usuario
import cl.costostock.app.navigation.Rutas
import cl.costostock.app.navigation.pestanasPara
import cl.costostock.app.view.theme.PrimaryOrange
import cl.costostock.app.view.theme.TextPrimary
import cl.costostock.app.view.theme.TextSecondary
import kotlinx.coroutines.launch

/** Menú lateral: accesos según el perfil y filtro rápido por categoría. */
@Composable
fun SidebarMenu(
    usuario: Usuario?,
    categorias: List<String>,
    categoriaSeleccionada: String,
    onCategoriaClick: (String) -> Unit,
    onNavegar: (String) -> Unit,
    onCerrarSesion: () -> Unit,
    onCloseDrawer: () -> Unit
) {
    ModalDrawerSheet(modifier = Modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(text = "Hola, ${usuario?.nombre?.substringBefore(" ") ?: "invitado"} 👋", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            usuario?.let {
                Text(it.rol.etiqueta, color = TextSecondary, fontSize = 13.sp)
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))

            Seccion("EXPLORAR")
            usuario?.let { u ->
                pestanasPara(u.rol).forEach { pestana ->
                    if (pestana.ruta == Rutas.PERFIL) {
                        val scale = remember { Animatable(1f) }
                        val scope = rememberCoroutineScope()
                        NavigationDrawerItem(
                            label = { Text(pestana.etiqueta) },
                            icon = {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_user_custom),
                                    contentDescription = null,
                                    tint = TextPrimary,
                                    modifier = Modifier.scale(scale.value)
                                )
                            },
                            selected = false,
                            onClick = {
                                scope.launch {
                                    scale.animateTo(1.35f, tween(120))
                                    scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                                    onCloseDrawer()
                                    onNavegar(pestana.ruta)
                                }
                            }
                        )
                    } else {
                        NavigationDrawerItem(
                            label = { Text(pestana.etiqueta) },
                            icon = { Icon(pestana.icono, contentDescription = null) },
                            selected = false,
                            onClick = {
                                onCloseDrawer()
                                onNavegar(pestana.ruta)
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))

            Seccion("CATEGORÍAS")
            categorias.forEach { cat ->
                NavigationDrawerItem(
                    label = { Text(cat) },
                    selected = cat == categoriaSeleccionada,
                    onClick = {
                        onCategoriaClick(cat)
                        onCloseDrawer()
                    },
                    colors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = PrimaryOrange.copy(alpha = 0.1f),
                        selectedTextColor = PrimaryOrange
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            NavigationDrawerItem(
                label = { Text("Cerrar sesión") },
                icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onCerrarSesion()
                }
            )
        }
    }
}

@Composable
private fun Seccion(texto: String) {
    Text(
        text = texto,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = TextSecondary,
        modifier = Modifier.padding(start = 12.dp, bottom = 4.dp)
    )
}
