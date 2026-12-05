package com.rarekeyboard.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        ClipboardEntity::class,
        TextShortcutEntity::class,
        EmojiUsageEntity::class,
        CachedThemeEntity::class,
        CustomThemeEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class RareKeyboardDatabase : RoomDatabase() {
    abstract fun clipboardDao(): ClipboardDao
    abstract fun textShortcutDao(): TextShortcutDao
    abstract fun emojiUsageDao(): EmojiUsageDao
    abstract fun cachedThemeDao(): CachedThemeDao
    abstract fun customThemeDao(): CustomThemeDao

    companion object {
        @Volatile
        private var INSTANCE: RareKeyboardDatabase? = null

        fun getInstance(context: Context): RareKeyboardDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RareKeyboardDatabase::class.java,
                    "rare_keyboard.db"
                ).addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedDefaults(getInstance(context))
                        }
                    }
                }).build().also { INSTANCE = it }
            }
        }

        private suspend fun seedDefaults(database: RareKeyboardDatabase) {
            val shortcutDao = database.textShortcutDao()
            if (shortcutDao.getAllSnapshot().isEmpty()) {
                val defaults = listOf(
                    TextShortcutEntity(abbreviation = "gm", expansion = "Good Morning!"),
                    TextShortcutEntity(abbreviation = "gn", expansion = "Good Night!"),
                    TextShortcutEntity(abbreviation = "omw", expansion = "On my way!"),
                    TextShortcutEntity(abbreviation = "ty", expansion = "Thank you so much!"),
                    TextShortcutEntity(abbreviation = "brb", expansion = "Be right back")
                )
                defaults.forEach { shortcutDao.upsert(it) }
            }
        }
    }
}
