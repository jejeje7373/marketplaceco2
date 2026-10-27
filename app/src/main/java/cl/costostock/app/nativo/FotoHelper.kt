package cl.costostock.app.nativo

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.util.UUID

/**
 * Recurso nativo 2: cámara y galería.
 * Las fotos se guardan en el almacenamiento interno privado de la app,
 * compartido con la cámara solo mediante un FileProvider.
 */
object FotoHelper {

    private const val CARPETA = "fotos_productos"

    private fun carpeta(context: Context): File =
        File(context.filesDir, CARPETA).apply { if (!exists()) mkdirs() }

    /** Crea un archivo vacío y su Uri segura para que la cámara escriba la foto. */
    fun nuevaFoto(context: Context): Pair<File, Uri> {
        val archivo = File(carpeta(context), "foto_${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
        return archivo to uri
    }

    /** Copia una imagen elegida desde la galería al almacenamiento interno. */
    fun copiarDesdeGaleria(context: Context, origen: Uri): File? = runCatching {
        val destino = File(carpeta(context), "galeria_${UUID.randomUUID()}.jpg")
        context.contentResolver.openInputStream(origen)?.use { entrada ->
            destino.outputStream().use { salida -> entrada.copyTo(salida) }
        }
        destino.takeIf { it.length() > 0 }
    }.getOrNull()
}
