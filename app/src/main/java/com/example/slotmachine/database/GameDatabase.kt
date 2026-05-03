package com.example.slotmachine.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [UserEntity::class, GameHistory::class, PlayerStats::class],
    version = 4,  // Увеличиваем с 3 до 4
    exportSchema = false
)
abstract class GameDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun gameDao(): GameDao

    companion object {
        @Volatile
        private var INSTANCE: GameDatabase? = null

        // Миграция с версии 1 на 2 (создание таблицы users)
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS `users` (
                        `email` TEXT NOT NULL,
                        `nickname` TEXT NOT NULL,
                        `passwordHash` TEXT NOT NULL,
                        `avatarUri` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`email`)
                    )
                """.trimIndent())
            }
        }

        // Миграция с версии 2 на 3 - добавляем колонку userEmail
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE game_history ADD COLUMN userEmail TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE player_stats ADD COLUMN userEmail TEXT NOT NULL DEFAULT ''")
            }
        }

        //  НОВАЯ МИГРАЦИЯ с версии 3 на 4 - добавляем поле currentBalance
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Добавляем колонку currentBalance в таблицу player_stats
                database.execSQL("ALTER TABLE player_stats ADD COLUMN currentBalance INTEGER NOT NULL DEFAULT 5000")
            }
        }

        fun getInstance(context: Context): GameDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    GameDatabase::class.java,
                    "slot_machine_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)  // Добавляем все миграции
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}