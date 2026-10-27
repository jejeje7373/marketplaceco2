package cl.costostock.app.domain.validation

/**
 * Estado de un campo de formulario. El error solo se muestra cuando el usuario
 * ya interactuó con el campo (tocado) o intentó enviar el formulario.
 */
data class CampoForm(
    val valor: String = "",
    val error: String? = null,
    val tocado: Boolean = false
) {
    val mostrarError: Boolean get() = tocado && error != null
    val esValido: Boolean get() = tocado && error == null

    /** Actualiza el valor y vuelve a validar con la regla entregada. */
    fun conValor(nuevo: String, regla: (String) -> ValidationResult): CampoForm =
        copy(valor = nuevo, error = regla(nuevo).error, tocado = true)

    /** Marca el campo como tocado y aplica la regla (se usa al presionar Enviar). */
    fun validar(regla: (String) -> ValidationResult): CampoForm =
        copy(error = regla(valor).error, tocado = true)
}
