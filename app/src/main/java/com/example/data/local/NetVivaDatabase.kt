package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [QuestionEntity::class, FormulaEntity::class, AttemptedQuestionEntity::class],
    version = 3,
    exportSchema = false
)
abstract class NetVivaDatabase : RoomDatabase() {
    abstract fun netVivaDao(): NetVivaDao

    companion object {
        @Volatile
        private var INSTANCE: NetVivaDatabase? = null

        fun getInstance(context: Context): NetVivaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NetVivaDatabase::class.java,
                    "netviva_pro_database"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
