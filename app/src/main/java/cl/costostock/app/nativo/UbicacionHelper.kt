package cl.costostock.app.nativo

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import cl.costostock.app.model.Coordenada
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Recurso nativo 1: GPS del dispositivo.
 * La ubicación solo se usa en memoria para calcular distancias; nunca se guarda
 * ni se envía a ningún servidor (Ley 19.628 / 21.719).
 */
class UbicacionHelper(private val context: Context) {

    private val locationManager =
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    fun tienePermiso(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun gpsActivado(): Boolean =
        locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)

    /** Devuelve la ubicación actual o null si no hay permiso, GPS apagado o se agota el tiempo. */
    @SuppressLint("MissingPermission") // el permiso se verifica en tienePermiso()
    suspend fun obtenerUbicacion(): Coordenada? {
        if (!tienePermiso() || !gpsActivado()) return null
        val proveedor = if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            LocationManager.GPS_PROVIDER
        } else {
            LocationManager.NETWORK_PROVIDER
        }
        val actual: Location? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            withTimeoutOrNull(8_000) {
                suspendCancellableCoroutine { cont ->
                    val signal = android.os.CancellationSignal()
                    cont.invokeOnCancellation { signal.cancel() }
                    locationManager.getCurrentLocation(
                        proveedor, signal, ContextCompat.getMainExecutor(context)
                    ) { location -> if (cont.isActive) cont.resume(location) }
                }
            }
        } else null

        val ubicacion = actual ?: ultimaConocida()
        return ubicacion?.let { Coordenada(it.latitude, it.longitude) }
            ?.also { ultimaUbicacion = it }
    }

    /** Última ubicación obtenida en esta sesión (solo en memoria) para mostrar distancias. */
    @Volatile
    var ultimaUbicacion: Coordenada? = null
        private set

    @SuppressLint("MissingPermission")
    private fun ultimaConocida(): Location? =
        locationManager.getProviders(true)
            .mapNotNull { runCatching { locationManager.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
}
