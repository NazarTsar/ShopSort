package com.shopsort.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [HistoryEntity::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao

    companion object {
        const val NAME = "shopsort.db"

        /** v1 (лаба 4) -> v2 (лаба 6): статус результату, альтернативи, вибір користувача. Дані зберігаються. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE history ADD COLUMN result_status TEXT NOT NULL DEFAULT 'ok'")
                db.execSQL("ALTER TABLE history ADD COLUMN alternatives TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE history ADD COLUMN user_category TEXT")
                db.execSQL("ALTER TABLE history ADD COLUMN user_category_label TEXT")
                db.execSQL("ALTER TABLE history ADD COLUMN is_fallback INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, NAME)
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
