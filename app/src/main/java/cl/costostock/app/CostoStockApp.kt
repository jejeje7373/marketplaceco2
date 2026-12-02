package cl.costostock.app

import android.app.Application
import android.content.Context
import cl.costostock.app.data.local.AppDatabase
import cl.costostock.app.data.local.DatosDePrueba
import cl.costostock.app.data.local.TransaccionRoom
import cl.costostock.app.data.remote.RetrofitClient
import cl.costostock.app.data.repository.ClimaRepository
import cl.costostock.app.data.repository.AuthRepository
import cl.costostock.app.data.repository.CompraRepository
import cl.costostock.app.data.repository.ProductoRepository
import cl.costostock.app.data.repository.TiendaRepository
import cl.costostock.app.data.session.SessionManager
import cl.costostock.app.nativo.NotificacionHelper
import cl.costostock.app.nativo.UbicacionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CostoStockApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.poblarDatosIniciales()
    }
}

/** Contenedor simple de dependencias: crea una sola instancia de cada repositorio. */
class AppContainer(context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val database = AppDatabase.crear(context)
    private val session = SessionManager(context)
    private val retrofit = RetrofitClient(session)

    val authRepository = AuthRepository(database.usuarioDao(), session, retrofit.usuarios)
    // Repositorios que combinan Room (local) con Retrofit (microservicios y API externa)
    val productoRepository = ProductoRepository(
        database.productoDao(), database.preguntaDao(), retrofit.ofertas, retrofit.usuarios
    )
    val compraRepository = CompraRepository(
        database.carritoDao(), database.compraDao(), database.productoDao(),
        retrofit.vouchers, TransaccionRoom(database)
    )
    val climaRepository = ClimaRepository(retrofit.clima)
    val tiendaRepository = TiendaRepository(database.tiendaDao(), database.usuarioDao(), retrofit.usuarios)
    val ubicacionHelper = UbicacionHelper(context)
    val notificacionHelper = NotificacionHelper(context)

    fun poblarDatosIniciales() {
        scope.launch { DatosDePrueba.poblarSiVacia(database) }
    }
}
