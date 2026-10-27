package cl.costostock.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import cl.costostock.app.data.local.dao.CarritoDao
import cl.costostock.app.data.local.dao.CompraDao
import cl.costostock.app.data.local.dao.PreguntaDao
import cl.costostock.app.data.local.dao.ProductoDao
import cl.costostock.app.data.local.dao.TiendaDao
import cl.costostock.app.data.local.dao.UsuarioDao
import cl.costostock.app.data.local.entity.CarritoItemEntity
import cl.costostock.app.data.local.entity.CompraEntity
import cl.costostock.app.data.local.entity.CompraItemEntity
import cl.costostock.app.data.local.entity.PreguntaEntity
import cl.costostock.app.data.local.entity.ProductoEntity
import cl.costostock.app.data.local.entity.ResenaEntity
import cl.costostock.app.data.local.entity.UsuarioEntity

@Database(
    entities = [
        UsuarioEntity::class,
        ProductoEntity::class,
        CarritoItemEntity::class,
        CompraEntity::class,
        CompraItemEntity::class,
        PreguntaEntity::class,
        ResenaEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun usuarioDao(): UsuarioDao
    abstract fun productoDao(): ProductoDao
    abstract fun carritoDao(): CarritoDao
    abstract fun compraDao(): CompraDao
    abstract fun preguntaDao(): PreguntaDao
    abstract fun tiendaDao(): TiendaDao

    companion object {
        private const val NOMBRE_BD = "costostock.db"

        fun crear(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, NOMBRE_BD)
                // Prototipo con datos de prueba: al cambiar el esquema se recrea la base
                // y se vuelven a cargar los datos ficticios.
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
