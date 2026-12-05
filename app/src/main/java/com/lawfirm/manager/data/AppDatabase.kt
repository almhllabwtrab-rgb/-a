package com.lawfirm.manager.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [CaseEntity::class, SessionEntity::class, PaymentEntity::class, DocumentEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun caseDao(): CaseDao
    abstract fun sessionDao(): SessionDao
    abstract fun paymentDao(): PaymentDao
    abstract fun documentDao(): DocumentDao

    companion object {
        const val NAME = "lawfirm.db"

        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, NAME)
                .build().also { instance = it }
        }

        /** Closes the DB (used before restoring a backup). */
        fun closeInstance() = synchronized(this) {
            instance?.close()
            instance = null
        }
    }
}
