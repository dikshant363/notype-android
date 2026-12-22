package so.notype.android.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration

@Database(
    entities = [
        TranscriptHistoryEntity::class,
        DictionaryEntity::class,
        VocabularyEntryEntity::class,
        InstalledModelEntity::class,
    ],
    version = NotypeDatabase.SCHEMA_VERSION,
    exportSchema = false,
)
abstract class NotypeDatabase : RoomDatabase() {
    abstract fun transcriptHistoryDao(): TranscriptHistoryDao
    abstract fun vocabularyDao(): VocabularyDao
    abstract fun installedModelDao(): InstalledModelDao

    companion object {
        const val DATABASE_NAME = "notype_offline.db"
        const val SCHEMA_VERSION = 1

        /** Register explicit, tested [Migration] objects here before bumping [SCHEMA_VERSION]. */
        val MIGRATIONS: Array<Migration> = emptyArray()

        @Volatile
        private var instance: NotypeDatabase? = null

        fun getInstance(context: Context): NotypeDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    NotypeDatabase::class.java,
                    DATABASE_NAME,
                )
                    .addMigrations(*MIGRATIONS)
                    .build()
                    .also { instance = it }
            }
    }
}
