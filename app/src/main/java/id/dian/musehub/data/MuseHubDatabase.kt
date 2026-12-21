package id.dian.musehub.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [AccountEntity::class, ConversationEntity::class, TaskEntity::class], version = 3, exportSchema = false)
abstract class MuseHubDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun conversationDao(): ConversationDao
    abstract fun taskDao(): TaskDao

    companion object {
        @Volatile
        private var instance: MuseHubDatabase? = null

        fun get(context: Context): MuseHubDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MuseHubDatabase::class.java,
                    "musehub.db"
                ).fallbackToDestructiveMigration().build().also { instance = it }
            }
    }
}
