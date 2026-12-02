package cl.costostock.app.domain.validation

import cl.costostock.app.domain.RegionValparaiso
import cl.costostock.app.model.Catalogos
import cl.costostock.app.model.Coordenada
import java.time.YearMonth

/** Resultado de validar un campo: si es válido o el mensaje que verá el usuario. */
data class ValidationResult(val esValido: Boolean, val error: String? = null) {
    companion object {
        val OK = ValidationResult(true)
        fun error(mensaje: String) = ValidationResult(false, mensaje)
    }
}

/**
 * Reglas de validación centralizadas. No dependen de Android ni de Compose,
 * así que los ViewModels las reutilizan y se pueden probar con tests unitarios.
 */
object Validators {

    const val MAX_PREGUNTAS_POR_PRODUCTO = 2

    private val regexEmail = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val regexNombre = Regex("^[A-Za-zÁÉÍÓÚáéíóúÑñÜü' ]+$")
    private val regexTelefonoCl = Regex("^(\\+?56)?9\\d{8}$")

    // ---------- Usuarios ----------

    fun nombre(valor: String): ValidationResult {
        val v = valor.trim()
        return when {
            v.isEmpty() -> ValidationResult.error("Ingresa tu nombre")
            v.length < 3 -> ValidationResult.error("Debe tener al menos 3 caracteres")
            v.length > 80 -> ValidationResult.error("Máximo 80 caracteres")
            !regexNombre.matches(v) -> ValidationResult.error("Solo se permiten letras y espacios")
            else -> ValidationResult.OK
        }
    }

    fun email(valor: String): ValidationResult {
        val v = valor.trim()
        return when {
            v.isEmpty() -> ValidationResult.error("Ingresa tu correo")
            v.length > 120 -> ValidationResult.error("Máximo 120 caracteres")
            !regexEmail.matches(v) -> ValidationResult.error("Formato de correo inválido (ej: nombre@correo.cl)")
            else -> ValidationResult.OK
        }
    }

    /** Para el login solo exigimos que no esté vacía. */
    fun passwordLogin(valor: String): ValidationResult =
        if (valor.isEmpty()) ValidationResult.error("Ingresa tu contraseña") else ValidationResult.OK

    fun password(valor: String): ValidationResult = when {
        valor.isEmpty() -> ValidationResult.error("Ingresa una contraseña")
        valor.length < 8 -> ValidationResult.error("Mínimo 8 caracteres")
        valor.length > 64 -> ValidationResult.error("Máximo 64 caracteres")
        valor.toByteArray(Charsets.UTF_8).size > 72 ->
            ValidationResult.error("Máximo 72 bytes UTF-8")
        valor.none { it.isUpperCase() } -> ValidationResult.error("Debe incluir al menos una mayúscula")
        valor.none { it.isDigit() } -> ValidationResult.error("Debe incluir al menos un número")
        else -> ValidationResult.OK
    }

    fun confirmarPassword(password: String, confirmacion: String): ValidationResult = when {
        confirmacion.isEmpty() -> ValidationResult.error("Repite la contraseña")
        password != confirmacion -> ValidationResult.error("Las contraseñas no coinciden")
        else -> ValidationResult.OK
    }

    fun telefono(valor: String): ValidationResult {
        val limpio = valor.replace(" ", "").replace("-", "")
        return when {
            limpio.isEmpty() -> ValidationResult.error("Ingresa tu teléfono")
            !regexTelefonoCl.matches(limpio) -> ValidationResult.error("Formato chileno: +56 9 1234 5678")
            else -> ValidationResult.OK
        }
    }

    /** Valida un RUT chileno con su dígito verificador (módulo 11). */
    fun rut(valor: String): ValidationResult {
        val limpio = valor.replace(".", "").replace("-", "").trim().uppercase()
        if (limpio.isEmpty()) return ValidationResult.error("Ingresa el RUT de la empresa")
        if (limpio.length < 8 || limpio.length > 9) return ValidationResult.error("RUT inválido (ej: 76.123.456-7)")
        val cuerpo = limpio.dropLast(1)
        val dv = limpio.last()
        if (!cuerpo.all { it.isDigit() }) return ValidationResult.error("RUT inválido (ej: 76.123.456-7)")
        return if (calcularDv(cuerpo) == dv) ValidationResult.OK
        else ValidationResult.error("El dígito verificador no corresponde")
    }

    fun calcularDv(cuerpo: String): Char {
        var suma = 0
        var multiplicador = 2
        for (digito in cuerpo.reversed()) {
            suma += digito.digitToInt() * multiplicador
            multiplicador = if (multiplicador == 7) 2 else multiplicador + 1
        }
        return when (val resto = 11 - (suma % 11)) {
            11 -> '0'
            10 -> 'K'
            else -> resto.digitToChar()
        }
    }

    fun nombreComercial(valor: String): ValidationResult {
        val v = valor.trim()
        return when {
            v.isEmpty() -> ValidationResult.error("Ingresa el nombre de tu comercio")
            v.length < 3 -> ValidationResult.error("Debe tener al menos 3 caracteres")
            v.length > 80 -> ValidationResult.error("Máximo 80 caracteres")
            else -> ValidationResult.OK
        }
    }

    fun terminos(aceptados: Boolean): ValidationResult =
        if (aceptados) ValidationResult.OK
        else ValidationResult.error("Debes aceptar el tratamiento de datos (Ley 19.628)")

    // ---------- Publicación de productos ----------

    fun nombreProducto(valor: String): ValidationResult {
        val v = valor.trim()
        return when {
            v.isEmpty() -> ValidationResult.error("Ingresa el nombre del producto")
            v.length < 3 -> ValidationResult.error("Debe tener al menos 3 caracteres")
            v.length > 60 -> ValidationResult.error("Máximo 60 caracteres")
            else -> ValidationResult.OK
        }
    }

    fun descripcion(valor: String): ValidationResult {
        val v = valor.trim()
        return when {
            v.isEmpty() -> ValidationResult.error("Describe el producto")
            v.length < 10 -> ValidationResult.error("Mínimo 10 caracteres")
            v.length > 300 -> ValidationResult.error("Máximo 300 caracteres")
            else -> ValidationResult.OK
        }
    }

    fun seleccion(valor: String, campo: String): ValidationResult =
        if (valor.isBlank()) ValidationResult.error("Selecciona $campo") else ValidationResult.OK

    /** El proyecto opera solo en la V Región: la comuna debe ser de la Región de Valparaíso. */
    fun comunaRegion(valor: String): ValidationResult = when {
        valor.isBlank() -> ValidationResult.error("Selecciona una comuna")
        !Catalogos.esComunaDeLaRegion(valor) ->
            ValidationResult.error("Solo operamos en comunas de la ${RegionValparaiso.NOMBRE}")
        else -> ValidationResult.OK
    }

    /** El punto de retiro tomado por GPS debe quedar dentro de la Región de Valparaíso. */
    fun ubicacionEnRegion(coordenada: Coordenada): ValidationResult =
        if (RegionValparaiso.contiene(coordenada)) ValidationResult.OK
        else ValidationResult.error("Tu ubicación está fuera de la ${RegionValparaiso.NOMBRE}")

    fun calificacion(estrellas: Int): ValidationResult =
        if (estrellas in 1..5) ValidationResult.OK else ValidationResult.error("Elige de 1 a 5 estrellas")

    fun precio(valor: String, campo: String = "el precio"): ValidationResult {
        val numero = valor.trim().toIntOrNull()
        return when {
            valor.isBlank() -> ValidationResult.error("Ingresa $campo")
            numero == null -> ValidationResult.error("Solo números enteros, sin puntos")
            numero < 100 -> ValidationResult.error("Debe ser al menos $100")
            numero > 10_000_000 -> ValidationResult.error("Monto demasiado alto")
            else -> ValidationResult.OK
        }
    }

    /** Regla de negocio: el precio de oferta debe ser menor al original. */
    fun precioOferta(oferta: String, original: String): ValidationResult {
        val base = precio(oferta, "el precio de oferta")
        if (!base.esValido) return base
        val o = oferta.trim().toInt()
        val p = original.trim().toIntOrNull() ?: return ValidationResult.OK
        return if (o >= p) ValidationResult.error("Debe ser menor al precio original")
        else ValidationResult.OK
    }

    fun stock(valor: String): ValidationResult {
        val numero = valor.trim().toIntOrNull()
        return when {
            valor.isBlank() -> ValidationResult.error("Ingresa el stock disponible")
            numero == null -> ValidationResult.error("Solo números enteros")
            numero < 1 -> ValidationResult.error("Debe haber al menos 1 unidad")
            numero > 9_999 -> ValidationResult.error("Máximo 9.999 unidades")
            else -> ValidationResult.OK
        }
    }

    /** Ventana temporal de la oferta, en horas (1 hora a 30 días). */
    fun vigenciaHoras(valor: String): ValidationResult {
        val numero = valor.trim().toIntOrNull()
        return when {
            valor.isBlank() -> ValidationResult.error("Ingresa la duración de la oferta")
            numero == null -> ValidationResult.error("Solo números enteros")
            numero < 1 -> ValidationResult.error("Mínimo 1 hora")
            numero > 720 -> ValidationResult.error("Máximo 720 horas (30 días)")
            else -> ValidationResult.OK
        }
    }

    fun direccion(valor: String): ValidationResult {
        val v = valor.trim()
        return when {
            v.isEmpty() -> ValidationResult.error("Ingresa la dirección del punto de retiro")
            v.length < 5 -> ValidationResult.error("Dirección demasiado corta")
            v.length > 100 -> ValidationResult.error("Máximo 100 caracteres")
            !v.any { it.isDigit() } -> ValidationResult.error("Incluye la numeración (ej: Av. Libertad 1234)")
            else -> ValidationResult.OK
        }
    }

    // ---------- Compra ----------

    fun cantidad(cantidad: Int, stockDisponible: Int): ValidationResult = when {
        cantidad < 1 -> ValidationResult.error("La cantidad mínima es 1")
        cantidad > stockDisponible -> ValidationResult.error("Solo quedan $stockDisponible unidades")
        else -> ValidationResult.OK
    }

    /** Regla del caso: máximo 2 preguntas por producto y comprador. */
    fun pregunta(texto: String, preguntasRealizadas: Int): ValidationResult {
        val v = texto.trim()
        return when {
            preguntasRealizadas >= MAX_PREGUNTAS_POR_PRODUCTO ->
                ValidationResult.error("Ya hiciste las $MAX_PREGUNTAS_POR_PRODUCTO preguntas permitidas")
            v.isEmpty() -> ValidationResult.error("Escribe tu pregunta")
            v.length < 5 -> ValidationResult.error("Mínimo 5 caracteres")
            v.length > 200 -> ValidationResult.error("Máximo 200 caracteres")
            else -> ValidationResult.OK
        }
    }

    fun respuesta(texto: String): ValidationResult {
        val v = texto.trim()
        return when {
            v.isEmpty() -> ValidationResult.error("Escribe una respuesta")
            v.length < 2 -> ValidationResult.error("Respuesta demasiado corta")
            v.length > 300 -> ValidationResult.error("Máximo 300 caracteres")
            else -> ValidationResult.OK
        }
    }

    fun titularTarjeta(valor: String): ValidationResult {
        val v = valor.trim()
        return when {
            v.isEmpty() -> ValidationResult.error("Ingresa el nombre del titular")
            v.length < 3 -> ValidationResult.error("Nombre demasiado corto")
            !regexNombre.matches(v) -> ValidationResult.error("Solo letras y espacios")
            else -> ValidationResult.OK
        }
    }

    /** Número de tarjeta de prueba: 16 dígitos y algoritmo de Luhn. */
    fun numeroTarjeta(valor: String): ValidationResult {
        val digitos = valor.filter { !it.isWhitespace() }
        return when {
            digitos.isEmpty() -> ValidationResult.error("Ingresa el número de la tarjeta")
            !digitos.all { it.isDigit() } -> ValidationResult.error("Solo números")
            digitos.length != 16 -> ValidationResult.error("Debe tener 16 dígitos")
            !pasaLuhn(digitos) -> ValidationResult.error("Número de tarjeta inválido")
            else -> ValidationResult.OK
        }
    }

    fun pasaLuhn(digitos: String): Boolean {
        var suma = 0
        digitos.reversed().forEachIndexed { indice, c ->
            var d = c.digitToInt()
            if (indice % 2 == 1) {
                d *= 2
                if (d > 9) d -= 9
            }
            suma += d
        }
        return suma % 10 == 0
    }

    /** Vencimiento en formato MM/AA, no puede estar vencida. */
    fun vencimiento(valor: String, hoy: YearMonth = YearMonth.now()): ValidationResult {
        val partes = valor.trim().split("/")
        if (valor.isBlank()) return ValidationResult.error("Ingresa el vencimiento")
        if (partes.size != 2 || partes[0].length != 2 || partes[1].length != 2) {
            return ValidationResult.error("Formato MM/AA")
        }
        val mes = partes[0].toIntOrNull()
        val anio = partes[1].toIntOrNull()
        if (mes == null || anio == null || mes !in 1..12) return ValidationResult.error("Mes inválido")
        val fecha = YearMonth.of(2000 + anio, mes)
        return if (fecha.isBefore(hoy)) ValidationResult.error("La tarjeta está vencida")
        else ValidationResult.OK
    }

    fun cvv(valor: String): ValidationResult = when {
        valor.isBlank() -> ValidationResult.error("Ingresa el CVV")
        !valor.all { it.isDigit() } -> ValidationResult.error("Solo números")
        valor.length != 3 -> ValidationResult.error("Debe tener 3 dígitos")
        else -> ValidationResult.OK
    }
}
