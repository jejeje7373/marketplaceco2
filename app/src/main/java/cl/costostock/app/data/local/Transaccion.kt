package cl.costostock.app.data.local

import androidx.room.withTransaction

/**
 * Ejecuta varias operaciones de Room como una sola transacción (todo o nada).
 * Es una interfaz para que en las pruebas unitarias se pueda reemplazar sin una base de datos real.
 */
interface Transaccion {
    suspend fun <R> ejecutar(bloque: suspend () -> R): R
}

class TransaccionRoom(private val db: AppDatabase) : Transaccion {
    override suspend fun <R> ejecutar(bloque: suspend () -> R): R = db.withTransaction { bloque() }
}
