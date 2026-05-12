package com.example.kittymoodtracker.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Каждый аккаунт получает СВОЮ Room-базу (отдельный файл kitty_mood_<accountId>.db).
 * Это даёт сильную изоляцию: при смене аккаунта мы просто закрываем текущий
 * экземпляр и открываем другой файл; запросы DAO остаются прежними.
 *
 * Старая версия имела статический singleton, что несовместимо с переключением
 * аккаунтов: теперь жизненным циклом экземпляра управляет AccountSessionManager.
 */
@Database(
    entities = [EntryEntity::class, AttachmentEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun entryDao(): EntryDao

    companion object {
        /** Имя файла БД для конкретного аккаунта. */
        fun fileName(accountId: String): String = "kitty_mood_$accountId.db"

        /** Имя БД, использовавшееся в старой (one-DB-for-all) версии приложения. */
        const val LEGACY_FILE_NAME: String = "kitty_mood.db"

        fun create(context: Context, accountId: String): AppDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                fileName(accountId)
            )
                .fallbackToDestructiveMigration()
                .build()
    }
}
