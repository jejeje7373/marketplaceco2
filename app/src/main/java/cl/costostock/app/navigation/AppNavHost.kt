package cl.costostock.app.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import cl.costostock.app.view.components.AnimatedCartIcon
import cl.costostock.app.view.components.AnimatedMarketIcon
import cl.costostock.app.view.components.AnimatedUserIcon
import cl.costostock.app.view.components.AnimatedVoucherIcon
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cl.costostock.app.model.Usuario
import cl.costostock.app.view.screens.AdminScreen
import cl.costostock.app.view.screens.CarritoScreen
import cl.costostock.app.view.screens.CheckoutScreen
import cl.costostock.app.view.screens.DetalleProductoScreen
import cl.costostock.app.view.screens.HomeScreen
import cl.costostock.app.view.screens.LoginScreen
import cl.costostock.app.view.screens.MisComprasScreen
import cl.costostock.app.view.screens.PanelProveedorScreen
import cl.costostock.app.view.screens.PerfilScreen
import cl.costostock.app.view.screens.PublicarProductoScreen
import cl.costostock.app.view.screens.RegistroScreen
import cl.costostock.app.view.screens.SplashScreen
import cl.costostock.app.view.screens.TiendaScreen
import cl.costostock.app.view.screens.VoucherScreen
import cl.costostock.app.view.theme.PrimaryOrange
import cl.costostock.app.viewmodel.AppViewModelProvider
import cl.costostock.app.viewmodel.EstadoSesion
import cl.costostock.app.viewmodel.SesionViewModel

private const val DURACION = 320

@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController(),
    sesionViewModel: SesionViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by sesionViewModel.estado.collectAsStateWithLifecycle()
    val cantidadCarrito by sesionViewModel.cantidadCarrito.collectAsStateWithLifecycle()
    val entradaActual by navController.currentBackStackEntryAsState()
    val rutaActual = entradaActual?.destination?.route

    val usuario: Usuario? = (estado as? EstadoSesion.Activa)?.usuario
    val pestanas = usuario?.let { pestanasPara(it.rol) }.orEmpty()
    val mostrarBarra = pestanas.any { it.ruta == rutaActual }

    // Si la sesión se cierra estando dentro de la app, se vuelve al login.
    // Solo reacciona al paso Activa -> SinSesion, para no interferir justo después del login.
    var estadoAnterior by remember { mutableStateOf<EstadoSesion>(EstadoSesion.Cargando) }
    LaunchedEffect(estado) {
        if (estadoAnterior is EstadoSesion.Activa && estado is EstadoSesion.SinSesion) {
            navController.navigate(Rutas.LOGIN) { popUpTo(0) { inclusive = true } }
        }
        estadoAnterior = estado
    }

    fun irAInicio(u: Usuario) {
        navController.navigate(Rutas.inicioPara(u.rol)) { popUpTo(0) { inclusive = true } }
    }

    fun irAPestana(ruta: String) {
        val inicio = usuario?.let { Rutas.inicioPara(it.rol) } ?: return
        navController.navigate(ruta) {
            popUpTo(inicio) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            AnimatedVisibility(
                visible = mostrarBarra,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(36.dp),
                        shadowElevation = 8.dp,
                        tonalElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            pestanas.forEach { pestana ->
                                val seleccionado = rutaActual == pestana.ruta
                                val colorFondo = if (seleccionado) PrimaryOrange else Color.Transparent
                                val colorIcono = if (seleccionado) Color.White else Color.Black
                                var disparo by remember { mutableIntStateOf(0) }

                                Surface(
                                    onClick = {
                                        disparo++
                                        irAPestana(pestana.ruta)
                                    },
                                    shape = CircleShape,
                                    color = colorFondo,
                                    modifier = Modifier.size(46.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (pestana.ruta == Rutas.CARRITO) {
                                            AnimatedCartIcon(
                                                size = 22.dp,
                                                tint = colorIcono,
                                                insignia = cantidadCarrito,
                                                disparoExterno = disparo
                                            )
                                        } else if (pestana.ruta == Rutas.HOME || pestana.ruta == Rutas.PANEL_PROVEEDOR) {
                                            AnimatedMarketIcon(
                                                size = 22.dp,
                                                tint = colorIcono,
                                                disparoExterno = disparo
                                            )
                                        } else if (pestana.ruta == Rutas.PERFIL) {
                                            AnimatedUserIcon(
                                                size = 22.dp,
                                                tint = colorIcono,
                                                disparoExterno = disparo
                                            )
                                        } else if (pestana.ruta == Rutas.COMPRAS) {
                                            AnimatedVoucherIcon(
                                                size = 22.dp,
                                                tint = colorIcono,
                                                disparoExterno = disparo
                                            )
                                        } else {
                                            Icon(pestana.icono, contentDescription = pestana.etiqueta, tint = colorIcono, modifier = Modifier.size(22.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Rutas.SPLASH,
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
            // Transiciones animadas entre pantallas
            enterTransition = {
                fadeIn(tween(DURACION)) + slideIntoContainer(
                    AnimatedContentTransitionScope.SlideDirection.Start, tween(DURACION), initialOffset = { it / 4 }
                )
            },
            exitTransition = { fadeOut(tween(DURACION / 2)) },
            popEnterTransition = { fadeIn(tween(DURACION)) },
            popExitTransition = {
                fadeOut(tween(DURACION)) + slideOutOfContainer(
                    AnimatedContentTransitionScope.SlideDirection.End, tween(DURACION), targetOffset = { it / 4 }
                )
            }
        ) {
            composable(Rutas.SPLASH) {
                SplashScreen(estado = estado) { final ->
                    if (final is EstadoSesion.Activa) irAInicio(final.usuario)
                    else navController.navigate(Rutas.LOGIN) { popUpTo(0) { inclusive = true } }
                }
            }
            composable(Rutas.LOGIN) {
                LoginScreen(
                    onIngresado = ::irAInicio,
                    onRegistrarse = { navController.navigate(Rutas.REGISTRO) }
                )
            }
            composable(Rutas.REGISTRO) {
                RegistroScreen(
                    onRegistrado = ::irAInicio,
                    onVolver = { navController.popBackStack() }
                )
            }
            composable(Rutas.HOME) {
                HomeScreen(
                    usuario = usuario,
                    cantidadCarrito = cantidadCarrito,
                    onProducto = { navController.navigate(Rutas.detalle(it)) },
                    onTienda = { navController.navigate(Rutas.tienda(it)) },
                    onNavegar = ::irAPestana,
                    onCerrarSesion = sesionViewModel::cerrarSesion
                )
            }
            composable(
                Rutas.DETALLE,
                arguments = listOf(navArgument("productoId") { type = NavType.LongType })
            ) {
                DetalleProductoScreen(
                    onVolver = { navController.popBackStack() },
                    onIrAlCarrito = { irAPestana(Rutas.CARRITO) },
                    onTienda = { navController.navigate(Rutas.tienda(it)) { launchSingleTop = true } }
                )
            }
            composable(
                Rutas.TIENDA,
                arguments = listOf(navArgument("proveedorId") { type = NavType.LongType })
            ) {
                TiendaScreen(
                    onVolver = { navController.popBackStack() },
                    onProducto = { navController.navigate(Rutas.detalle(it)) }
                )
            }
            composable(Rutas.CARRITO) {
                CarritoScreen(
                    onProducto = { navController.navigate(Rutas.detalle(it)) },
                    onPagar = { navController.navigate(Rutas.CHECKOUT) },
                    onExplorar = { irAPestana(Rutas.HOME) }
                )
            }
            composable(Rutas.CHECKOUT) {
                CheckoutScreen(
                    onVolver = { navController.popBackStack() },
                    onCompraExitosa = { compraId ->
                        navController.navigate(Rutas.voucher(compraId)) {
                            popUpTo(Rutas.CARRITO)
                        }
                    }
                )
            }
            composable(
                Rutas.VOUCHER,
                arguments = listOf(navArgument("compraId") { type = NavType.LongType })
            ) {
                VoucherScreen(
                    onVolver = { navController.popBackStack() },
                    onVerCompras = { irAPestana(Rutas.COMPRAS) }
                )
            }
            composable(Rutas.COMPRAS) {
                MisComprasScreen(
                    onVoucher = { navController.navigate(Rutas.voucher(it)) },
                    onExplorar = { irAPestana(Rutas.HOME) }
                )
            }
            composable(Rutas.PERFIL) {
                PerfilScreen(usuario = usuario, onCerrarSesion = sesionViewModel::cerrarSesion)
            }
            composable(Rutas.PANEL_PROVEEDOR) {
                PanelProveedorScreen(
                    onPublicar = { irAPestana(Rutas.PUBLICAR) },
                    onProducto = { navController.navigate(Rutas.detalle(it)) }
                )
            }
            composable(Rutas.PUBLICAR) {
                PublicarProductoScreen(onPublicado = { irAPestana(Rutas.PANEL_PROVEEDOR) })
            }
            composable(Rutas.ADMIN) {
                AdminScreen()
            }
        }
    }
}
