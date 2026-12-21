package com.example.animecharwidget.data.repository

import android.content.Context
import com.example.animecharwidget.data.local.AppDatabase
import com.example.animecharwidget.data.local.CharacterEntity
import com.example.animecharwidget.data.prefs.SettingsRepository
import com.example.animecharwidget.data.remote.AniListClient
import com.example.animecharwidget.data.remote.ImageDownloader
import com.example.animecharwidget.data.remote.TextTranslator
import com.example.animecharwidget.worker.WorkScheduler
import kotlinx.coroutines.flow.Flow

class CharacterRepository(context: Context) {

    private val appContext = context.applicationContext
    private val db = AppDatabase.getInstance(appContext)
    private val dao = db.characterDao()
    val settings = SettingsRepository(appContext)
    private val api = AniListClient()
    private val downloader = ImageDownloader(appContext)

    fun observeAll(): Flow<List<CharacterEntity>> = dao.observeAll()
    fun observeFavorites(): Flow<List<CharacterEntity>> = dao.observeFavorites()

    suspend fun getCurrentWidgetCharacter(): CharacterEntity? {
        val id = settings.getSettings().currentCharacterAnilistId
        return if (id > 0) dao.getByAnilistId(id) ?: dao.getLatest() else dao.getLatest()
    }

    suspend fun fetchAndSaveNewCharacter(): CharacterEntity? {
        val userSettings = settings.getSettings()
        val recentIds = dao.getLastFiftyAnilistIds().toSet()

        val remote = api.fetchRandomCharacter(
            genres = userSettings.selectedGenres,
            excludedIds = recentIds
        ) ?: return null

        val localPath = downloader.downloadAndCompress(remote.imageUrl, remote.anilistId)
            ?: return null

        val translatedName = TextTranslator.translate(remote.name, userSettings.targetLanguage)
        val translatedDesc = TextTranslator.translate(remote.description, userSettings.targetLanguage)

        val existing = dao.getByAnilistId(remote.anilistId)
        val entity = CharacterEntity(
            id = existing?.id ?: 0,
            anilistId = remote.anilistId,
            name = translatedName,
            animeTitle = remote.animeTitle,
            description = translatedDesc,
            localImagePath = localPath,
            siteUrl = remote.siteUrl,
            isFavorite = existing?.isFavorite ?: false,
            timestamp = System.currentTimeMillis()
        )
        dao.insert(entity)
        settings.setCurrentCharacterId(entity.anilistId)
        return entity
    }

    suspend fun pinToWidget(character: CharacterEntity) {
        // Отменяем все Worker'ы, чтобы выбранный персонаж не был перезаписан
        // через секунду после "На виджет".
        WorkScheduler.cancelAll(appContext)
        settings.setCurrentCharacterId(character.anilistId)
    }

    suspend fun toggleFavorite(character: CharacterEntity) {
        dao.setFavorite(character.anilistId, !character.isFavorite)
    }

    suspend fun clearHistoryKeepFavorites() {
        dao.clearNonFavorites()
    }
}
