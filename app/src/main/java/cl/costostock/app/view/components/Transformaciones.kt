package cl.costostock.app.view.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/** Muestra "4242424242424242" como "4242 4242 4242 4242" sin cambiar el valor real. */
object TarjetaTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val conEspacios = text.text.chunked(4).joinToString(" ")
        val mapeo = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = offset + (offset - 1).coerceAtLeast(0) / 4
            override fun transformedToOriginal(offset: Int): Int = (offset - offset / 5).coerceIn(0, text.length)
        }
        return TransformedText(AnnotatedString(conEspacios), mapeo)
    }
}

/** Muestra "1228" como "12/28" sin cambiar el valor real. */
object VencimientoTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val t = text.text
        val formateado = if (t.length > 2) t.take(2) + "/" + t.drop(2) else t
        val mapeo = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = if (offset > 2) offset + 1 else offset
            override fun transformedToOriginal(offset: Int): Int = (if (offset > 2) offset - 1 else offset).coerceIn(0, t.length)
        }
        return TransformedText(AnnotatedString(formateado), mapeo)
    }
}
