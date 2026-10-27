package cl.costostock.app.nativo

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import cl.costostock.app.MainActivity
import cl.costostock.app.R
import cl.costostock.app.model.formatoKg

/**
 * Recurso nativo 3: notificaciones del sistema y vibración.
 * Avisa cuando se emite un voucher y cuando una oferta del carrito está por vencer.
 */
class NotificacionHelper(private val context: Context) {

    init {
        crearCanales()
    }

    private fun crearCanales() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CANAL_COMPRAS, "Compras y vouchers", NotificationManager.IMPORTANCE_HIGH)
                .apply { description = "Confirmación de compras y vouchers de retiro" }
        )
        manager.createNotificationChannel(
            NotificationChannel(CANAL_OFERTAS, "Ofertas por vencer", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "Alertas de contadores regresivos" }
        )
    }

    fun tienePermiso(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun notificarVoucher(compraId: Long, codigo: String, co2Kg: Double) {
        val texto = "Voucher $codigo listo para retiro. Evitaste ${co2Kg.formatoKg()} de CO₂"
        mostrar(CANAL_COMPRAS, compraId.toInt(), "¡Compra confirmada!", texto)
    }

    fun notificarOfertaPorVencer(productoId: Long, nombre: String, minutos: Long) {
        mostrar(
            CANAL_OFERTAS, 10_000 + productoId.toInt(),
            "Oferta por vencer ⏰",
            "$nombre en tu carrito vence en $minutos minutos"
        )
    }

    private fun mostrar(canal: String, id: Int, titulo: String, texto: String) {
        if (!tienePermiso()) return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context, id, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notificacion = NotificationCompat.Builder(context, canal)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, notificacion)
        } catch (e: SecurityException) {
            // el usuario revocó el permiso: no se muestra la notificación
        }
    }

    /** Vibración corta como retroalimentación háptica de una acción exitosa. */
    fun vibrar() {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator?.hasVibrator() != true) return
        vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 60, 80, 120), -1))
    }

    private companion object {
        const val CANAL_COMPRAS = "compras"
        const val CANAL_OFERTAS = "ofertas"
    }
}
