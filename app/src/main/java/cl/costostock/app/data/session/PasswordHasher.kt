package cl.costostock.app.data.session

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/** Hash SHA-256 con salt aleatorio para no guardar contraseñas en texto plano. */
object PasswordHasher {

    fun nuevoSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.getEncoder().encodeToString(bytes)
    }

    fun hash(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val resultado = digest.digest((salt + password).toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(resultado)
    }

    fun verificar(password: String, salt: String, hashGuardado: String): Boolean =
        MessageDigest.isEqual(hash(password, salt).toByteArray(), hashGuardado.toByteArray())
}
