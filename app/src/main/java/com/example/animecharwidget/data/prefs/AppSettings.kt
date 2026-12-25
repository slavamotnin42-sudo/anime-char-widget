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

enum class WidgetTheme(
    val bgColorHex: Long,
    val titleColorHex: Long,
    val subtitleColorHex: Long,
    val descriptionColorHex: Long,
    val buttonBgColorHex: Long,
    val buttonIconColorHex: Long
) {
    DARK(
        bgColorHex = 0xFF1E1E1E,
        titleColorHex = 0xFFF2F2F2,
        subtitleColorHex = 0xFF90CAF9,
        descriptionColorHex = 0xFFB0B0B0,
        buttonBgColorHex = 0x33FFFFFF,
        buttonIconColorHex = 0xFFF2F2F2
    ),
    LIGHT(
        bgColorHex = 0xFFF5F5F5,
        titleColorHex = 0xFF1A1A1A,
        subtitleColorHex = 0xFF1565C0,
        descriptionColorHex = 0xFF424242,
        buttonBgColorHex = 0x33000000,
        buttonIconColorHex = 0xFF1A1A1A
    ),
    AMOLED(
        bgColorHex = 0xFF000000,
        titleColorHex = 0xFFFFFFFF,
        subtitleColorHex = 0xFF64B5F6,
        descriptionColorHex = 0xFFB0B0B0,
        buttonBgColorHex = 0x33FFFFFF,
        buttonIconColorHex = 0xFFFFFFFF
    );

    companion object {
        fun fromName(name: String?): WidgetTheme =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: DARK
    }
}

enum class WidgetOpacity(val percent: Int, val alphaHex: String) {
    P100(100, "FF"),
    P85(85, "D9"),
    P70(70, "B3"),
    P50(50, "80");

    companion object {
        fun fromPercent(p: Int): WidgetOpacity =
            entries.firstOrNull { it.percent == p } ?: P100
    }
}

data class UserSettings(
    val selectedGenres: Set<String> = setOf("Action", "Adventure", "Drama", "Fantasy", "Sci-Fi"),
    val updateIntervalMinutes: Long = 60L,
    val currentCharacterAnilistId: Int = -1,
    val isRefreshing: Boolean = false,
    val targetLanguage: String = "ru",
    val theme: WidgetTheme = WidgetTheme.DARK,
    val opacity: WidgetOpacity = WidgetOpacity.P100
)

object AvailableGenres {
    val ALL = listOf(
        "Action", "Adventure", "Comedy", "Drama", "Fantasy",
        "Horror", "Mecha", "Mystery", "Psychological", "Romance",
        "Sci-Fi", "Slice of Life", "Sports", "Supernatural", "Thriller"
    )
}

object AvailableLanguages {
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
        val THEME = stringPreferencesKey("widget_theme")
        val OPACITY = intPreferencesKey("widget_opacity")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            selectedGenres = prefs[Keys.GENRES] ?: UserSettings().selectedGenres,
            updateIntervalMinutes = prefs[Keys.INTERVAL] ?: 60L,
            currentCharacterAnilistId = prefs[Keys.CURRENT_CHAR_ID] ?: -1,
            isRefreshing = prefs[Keys.IS_REFRESHING] ?: false,
            targetLanguage = prefs[Keys.TARGET_LANG] ?: "ru",
            theme = WidgetTheme.fromName(prefs[Keys.THEME]),
            opacity = WidgetOpacity.fromPercent(prefs[Keys.OPACITY] ?: 100)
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

    suspend fun saveTheme(theme: WidgetTheme) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME] = theme.name
        }
    }

    suspend fun saveOpacity(opacity: WidgetOpacity) {
        context.dataStore.edit { prefs ->
            prefs[Keys.OPACITY] = opacity.percent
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
