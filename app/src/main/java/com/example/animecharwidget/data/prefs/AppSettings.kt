package com.example.animecharwidget.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "anime_widget_settings")

data class WidgetPalette(
    val backgroundColorHex: Long = 0xEB1E1E1E,
    val titleColorHex: Long = 0xFFF2F2F2,
    val subtitleColorHex: Long = 0xFF90CAF9,
    val descriptionColorHex: Long = 0xFFB0B0B0,
    val buttonBgColorHex: Long = 0x33FFFFFF,
    val buttonIconColorHex: Long = 0xFFF2F2F2
)

data class UserSettings(
    val selectedGenres: Set<String> = setOf("Action", "Adventure", "Drama", "Fantasy", "Sci-Fi"),
    val updateIntervalMinutes: Long = 60L,
    val currentCharacterAnilistId: Int = -1,
    val isRefreshing: Boolean = false,
    val targetLanguage: String = "ru", // "en" = без перевода
    val palette: WidgetPalette = WidgetPalette()
)

object AvailableGenres {
    val ALL = listOf(
        "Action", "Adventure", "Comedy", "Drama", "Fantasy",
        "Horror", "Mecha", "Mystery", "Psychological", "Romance",
        "Sci-Fi", "Slice of Life", "Sports", "Supernatural", "Thriller"
    )
}

object AvailableLanguages {
    // code -> отображаемое имя
    val ALL: List<Pair<String, String>> = listOf(
        "ru" to "Русский",
        "en" to "English (без перевода)",
        "de" to "Deutsch",
        "fr" to "Français",
        "es" to "Español",
        "ja" to "日本語",
        "zh" to "中文"
    )
}

object UpdateIntervals {
    val OPTIONS_MINUTES = listOf(15L, 30L, 60L, 180L, 360L, 1440L)

    fun format(minutes: Long): String = when (minutes) {
        15L -> "15 мин"
        30L -> "30 мин"
        60L -> "1 ч"
        180L -> "3 ч"
        360L -> "6 ч"
        1440L -> "24 ч"
        else -> "$minutes мин"
    }
}

class SettingsRepository(private val context: Context) {

    private object Keys {
        val GENRES = stringSetPreferencesKey("selected_genres")
        val INTERVAL = longPreferencesKey("update_interval_minutes")
        val CURRENT_CHAR_ID = intPreferencesKey("current_char_anilist_id")
        val IS_REFRESHING = booleanPreferencesKey("is_refreshing")
        val TARGET_LANG = stringPreferencesKey("target_language")
        val BG_COLOR = stringPreferencesKey("palette_bg_color")
        val TITLE_COLOR = stringPreferencesKey("palette_title_color")
        val SUBTITLE_COLOR = stringPreferencesKey("palette_subtitle_color")
        val DESC_COLOR = stringPreferencesKey("palette_desc_color")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val defaultPalette = WidgetPalette()
        UserSettings(
            selectedGenres = prefs[Keys.GENRES] ?: UserSettings().selectedGenres,
            updateIntervalMinutes = prefs[Keys.INTERVAL] ?: 60L,
            currentCharacterAnilistId = prefs[Keys.CURRENT_CHAR_ID] ?: -1,
            isRefreshing = prefs[Keys.IS_REFRESHING] ?: false,
            targetLanguage = prefs[Keys.TARGET_LANG] ?: "ru",
            palette = WidgetPalette(
                backgroundColorHex = prefs[Keys.BG_COLOR]?.toLongOrNull(16) ?: defaultPalette.backgroundColorHex,
                titleColorHex = prefs[Keys.TITLE_COLOR]?.toLongOrNull(16) ?: defaultPalette.titleColorHex,
                subtitleColorHex = prefs[Keys.SUBTITLE_COLOR]?.toLongOrNull(16) ?: defaultPalette.subtitleColorHex,
                descriptionColorHex = prefs[Keys.DESC_COLOR]?.toLongOrNull(16) ?: defaultPalette.descriptionColorHex
            )
        )
    }

    suspend fun getSettings(): UserSettings = settingsFlow.first()

    suspend fun saveGenresAndInterval(genres: Set<String>, intervalMinutes: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.GENRES] = genres
            prefs[Keys.INTERVAL] = intervalMinutes.coerceAtLeast(15L)
        }
    }

    suspend fun saveTargetLanguage(lang: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.TARGET_LANG] = lang
        }
    }

    suspend fun setCurrentCharacterId(anilistId: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CURRENT_CHAR_ID] = anilistId
        }
    }

    suspend fun setRefreshing(refreshing: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_REFRESHING] = refreshing
        }
    }
}
