package com.rarekeyboard.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "clipboard_entries")
data class ClipboardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val pinned: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "text_shortcuts")
data class TextShortcutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val abbreviation: String,
    val expansion: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "emoji_usage")
data class EmojiUsageEntity(
    @PrimaryKey val emoji: String,
    val category: String,
    val isFavorite: Boolean = false,
    val useCount: Int = 0,
    val lastUsedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_themes")
data class CachedThemeEntity(
    @PrimaryKey val themeId: String,
    val themeName: String,
    val description: String,
    val imageUrl: String,
    val localImagePath: String? = null,
    val category: String,
    val creatorId: String,
    val creatorName: String,
    val isPublic: Boolean,
    val isPublished: Boolean,
    val isAdRequired: Boolean,
    val bgColorHex: String,
    val keyColorHex: String,
    val textColorHex: String,
    val keyShape: String,
    val borderEnabled: Boolean,
    val keyTransparency: Float,
    val cachedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_themes")
data class CustomThemeEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0,
    val remoteThemeId: String? = null,
    val themeName: String,
    val description: String = "",
    val localPhotoPath: String? = null,
    val cloudinaryUrl: String? = null,
    val bgColorHex: String,
    val keyColorHex: String,
    val textColorHex: String,
    val keyShape: String,
    val borderEnabled: Boolean,
    val keyTransparency: Float,
    val isPublic: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface ClipboardDao {
    @Query("SELECT * FROM clipboard_entries ORDER BY pinned DESC, timestamp DESC LIMIT 100")
    fun observeAll(): Flow<List<ClipboardEntity>>

    @Query("SELECT * FROM clipboard_entries ORDER BY pinned DESC, timestamp DESC LIMIT 40")
    suspend fun getRecentSnapshot(): List<ClipboardEntity>

    @Query("SELECT * FROM clipboard_entries WHERE text = :text LIMIT 1")
    suspend fun findByText(text: String): ClipboardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: ClipboardEntity): Long

    @Query("UPDATE clipboard_entries SET pinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("DELETE FROM clipboard_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM clipboard_entries WHERE pinned = 0")
    suspend fun clearUnpinned()

    @Query("DELETE FROM clipboard_entries")
    suspend fun clearAll()
}

@Dao
interface TextShortcutDao {
    @Query("SELECT * FROM text_shortcuts ORDER BY abbreviation ASC")
    fun observeAll(): Flow<List<TextShortcutEntity>>

    @Query("SELECT * FROM text_shortcuts")
    suspend fun getAllSnapshot(): List<TextShortcutEntity>

    @Query("SELECT * FROM text_shortcuts WHERE LOWER(abbreviation) = LOWER(:abbr) LIMIT 1")
    suspend fun findByAbbreviation(abbr: String): TextShortcutEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(shortcut: TextShortcutEntity): Long

    @Query("DELETE FROM text_shortcuts WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface EmojiUsageDao {
    @Query("SELECT * FROM emoji_usage WHERE useCount > 0 ORDER BY lastUsedAt DESC LIMIT 36")
    fun observeRecent(): Flow<List<EmojiUsageEntity>>

    @Query("SELECT * FROM emoji_usage WHERE isFavorite = 1 ORDER BY lastUsedAt DESC")
    fun observeFavorites(): Flow<List<EmojiUsageEntity>>

    @Query("SELECT * FROM emoji_usage WHERE useCount > 0 ORDER BY lastUsedAt DESC LIMIT 30")
    suspend fun getRecentSnapshot(): List<EmojiUsageEntity>

    @Query("SELECT * FROM emoji_usage WHERE isFavorite = 1 ORDER BY lastUsedAt DESC")
    suspend fun getFavoritesSnapshot(): List<EmojiUsageEntity>

    @Query("SELECT * FROM emoji_usage WHERE emoji = :emoji LIMIT 1")
    suspend fun find(emoji: String): EmojiUsageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: EmojiUsageEntity)
}

@Dao
interface CachedThemeDao {
    @Query("SELECT * FROM cached_themes ORDER BY cachedAtMillis DESC")
    fun observeAll(): Flow<List<CachedThemeEntity>>

    @Query("SELECT * FROM cached_themes WHERE themeId = :themeId LIMIT 1")
    suspend fun getById(themeId: String): CachedThemeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(themes: List<CachedThemeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(theme: CachedThemeEntity)

    @Query("UPDATE cached_themes SET localImagePath = :path WHERE themeId = :themeId")
    suspend fun updateLocalImagePath(themeId: String, path: String)
}

@Dao
interface CustomThemeDao {
    @Query("SELECT * FROM custom_themes ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<CustomThemeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(theme: CustomThemeEntity): Long

    @Query("DELETE FROM custom_themes WHERE localId = :localId")
    suspend fun deleteById(localId: Long)
}
