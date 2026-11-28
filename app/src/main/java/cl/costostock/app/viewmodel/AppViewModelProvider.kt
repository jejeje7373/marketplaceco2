package cl.costostock.app.viewmodel

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.costostock.app.AppContainer
import cl.costostock.app.CostoStockApp

/** Fábrica única de ViewModels: inyecta los repositorios desde el AppContainer. */
object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer { SesionViewModel(container().authRepository, container().compraRepository) }
        initializer { LoginViewModel(container().authRepository) }
        initializer { RegistroViewModel(container().authRepository) }
        initializer {
            HomeViewModel(container().productoRepository, container().tiendaRepository, container().ubicacionHelper)
        }
        initializer {
            DetalleProductoViewModel(
                createSavedStateHandle(),
                container().productoRepository,
                container().compraRepository,
                container().authRepository,
                container().tiendaRepository,
                container().climaRepository
            )
        }
        initializer {
            TiendaViewModel(
                createSavedStateHandle(),
                container().tiendaRepository,
                container().productoRepository,
                container().ubicacionHelper
            )
        }
        initializer {
            CarritoViewModel(container().compraRepository, container().authRepository, container().notificacionHelper)
        }
        initializer {
            CheckoutViewModel(container().compraRepository, container().authRepository, container().notificacionHelper, container().ubicacionHelper)
        }
        initializer {
            VoucherViewModel(
                createSavedStateHandle(), container().compraRepository,
                container().tiendaRepository, container().authRepository
            )
        }
        initializer { ComprasViewModel(container().compraRepository, container().authRepository) }
        initializer {
            PanelProveedorViewModel(container().productoRepository, container().compraRepository, container().authRepository)
        }
        initializer {
            PublicarProductoViewModel(container().productoRepository, container().authRepository, container().ubicacionHelper)
        }
        initializer { AdminViewModel(container().productoRepository) }
    }
}

private fun CreationExtras.container(): AppContainer =
    (this[APPLICATION_KEY] as CostoStockApp).container
