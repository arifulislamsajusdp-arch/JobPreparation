package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        QuestionEntity::class,
        FormulaEntity::class,
        AttemptedQuestionEntity::class,
        ReadQuestionEntity::class,
        BookmarkEntity::class,
        ExamAttemptEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class NetVivaDatabase : RoomDatabase() {
    abstract fun netVivaDao(): NetVivaDao

    companion object {
        @Volatile
        private var INSTANCE: NetVivaDatabase? = null

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE attempted_questions ADD COLUMN syncState TEXT NOT NULL DEFAULT 'SYNCED'"
                )
                db.execSQL(
                    "ALTER TABLE read_questions ADD COLUMN syncState TEXT NOT NULL DEFAULT 'SYNCED'"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS bookmarked_questions (
                        userId TEXT NOT NULL,
                        questionId TEXT NOT NULL,
                        topic TEXT NOT NULL,
                        createdAtMs INTEGER NOT NULL,
                        syncState TEXT NOT NULL DEFAULT 'SYNCED',
                        PRIMARY KEY(userId, questionId)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_bookmarked_questions_userId ON bookmarked_questions(userId)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS exam_attempts (
                        id TEXT NOT NULL,
                        userId TEXT NOT NULL,
                        topicFilter TEXT NOT NULL,
                        difficultyFilter TEXT NOT NULL,
                        examMode TEXT NOT NULL,
                        totalQuestions INTEGER NOT NULL,
                        correctCount INTEGER NOT NULL,
                        scorePercent INTEGER NOT NULL,
                        durationSeconds INTEGER NOT NULL,
                        topicBreakdownEncoded TEXT NOT NULL,
                        completedAtMs INTEGER NOT NULL,
                        syncState TEXT NOT NULL DEFAULT 'PENDING_UPSERT',
                        PRIMARY KEY(id)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_exam_attempts_userId ON exam_attempts(userId)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_exam_attempts_userId_completedAtMs ON exam_attempts(userId, completedAtMs)"
                )
            }
        }

        fun getInstance(context: Context): NetVivaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NetVivaDatabase::class.java,
                    "netviva_pro_database"
                )
                    .addMigrations(MIGRATION_4_5)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
