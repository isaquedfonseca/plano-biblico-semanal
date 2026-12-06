package com.leiturabiblica.jw.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ReadingPlanEntity::class, ReadingDayEntity::class, FetchedWorkbookWeekEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun readingDao(): ReadingDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE reading_plans ADD COLUMN cycleStartDayOfWeek INTEGER NOT NULL DEFAULT 3"
                )
                db.execSQL(
                    "ALTER TABLE reading_plans ADD COLUMN targetNextWeek INTEGER NOT NULL DEFAULT 1"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS fetched_workbook_weeks (" +
                        "weekStartEpochDay INTEGER NOT NULL PRIMARY KEY, " +
                        "bookNumber INTEGER NOT NULL, " +
                        "startChapter INTEGER NOT NULL, " +
                        "endChapter INTEGER NOT NULL, " +
                        "label TEXT, " +
                        "isSpecialWeek INTEGER NOT NULL)"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "leitura_biblica_jw.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
