package com.example.animecharwidget.data.repository

import android.content.Context
import com.example.animecharwidget.data.local.AppDatabase
import com.example.animecharwidget.data.local.CharacterEntity
import com.example.animecharwidget.data.prefs.SettingsRepository
import com.example.animecharwidget.data.remote.AniListClient
import com.example.animecharwidget.data.remote.ImageDownloader
import com.example.animecharwidget.data.remote.TextTranslator
import com.example.animecharwidget.worker.WorkScheduler
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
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
        val keepPaths = dao.getAllImagePaths().toSet()

        val remote = api.fetchRandomCharacter(
            genres = userSettings.selectedGenres,
            excludedIds = recentIds
        ) ?: return null

        val localPath = downloader.downloadAndCompress(
            imageUrl = remote.imageUrl,
            anilistId = remote.anilistId,
            keepPaths = keepPaths
        ) ?: return null

        val (translatedName, translatedDesc) = coroutineScope {
            val nameDeferred = async { TextTranslator.translate(remote.name, userSettings.targetLanguage) }
            val descDeferred = async { TextTranslator.translate(remote.description, userSettings.targetLanguage) }
            nameDeferred.await() to descDeferred.await()
        }

        val existing = dao.getByAnilistId(remote.anilistId)
        val entity = CharacterEntity(
            id = existing?.id ?: 0,
            anilistId = remote.anilistId,
            name = translatedName,
            animeTitle = remote.animeTitle,
            description = translatedDesc,
            localImagePath = localPath,
            siteUrl = remote.siteUrl,
            imageUrl = remote.imageUrl,
            isFavorite = existing?.isFavorite ?: false,
            timestamp = System.currentTimeMillis()
        )
        dao.insert(entity)
        settings.setCurrentCharacterId(entity.anilistId)
        return entity
    }

    suspend fun pinToWidget(character: CharacterEntity) {
        WorkScheduler.cancelAll(appContext)
        delay(400)
        settings.setCurrentCharacterId(character.anilistId)
    }

    suspend fun toggleFavorite(character: CharacterEntity) {
        dao.setFavorite(character.anilistId, !character.isFavorite)
    }

    suspend fun clearHistoryKeepFavorites() {
        dao.clearNonFavorites()
    }
}
