package bf.alex.argent.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [Compte::class, Enveloppe::class, Operation::class, Objectif::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Convertisseurs::class)
abstract class ArgentDatabase : RoomDatabase() {

    abstract fun enveloppes(): EnveloppeDao
    abstract fun comptes(): CompteDao
    abstract fun operations(): OperationDao
    abstract fun objectifs(): ObjectifDao

    companion object {
        @Volatile private var instance: ArgentDatabase? = null

        fun obtenir(contexte: Context): ArgentDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    contexte.applicationContext,
                    ArgentDatabase::class.java,
                    "mon-argent.db"
                ).build().also { instance = it }
            }
    }
}
