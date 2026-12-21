package com.example.animecharwidget.data.repository

import android.content.Context
import com.example.animecharwidget.data.local.AppDatabase
import com.example.animecharwidget.data.local.CharacterEntity
import com.example.animecharwidget.data.prefs.SettingsRepository
import com.example.animecharwidget.data.remote.AniListClient
import com.example.animecharwidget.data.remote.ImageDownloader
import kotlinx.coroutines.flow.Flow

class CharacterRepository(context: Context) {

    private val db = AppDatabase.getInstance(context)
    private val dao = db.characterDao()
    val settings = SettingsRepository(context)
    private val api = AniListClient()
    private val downloader = ImageDownloader(context)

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

        val existing = dao.getByAnilistId(remote.anilistId)
        val entity = CharacterEntity(
            id = existing?.id ?: 0,
            anilistId = remote.anilistId,
            name = remote.name,
            animeTitle = remote.animeTitle,
            description = remote.description,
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
        settings.setCurrentCharacterId(character.anilistId)
    }

    suspend fun toggleFavorite(character: CharacterEntity) {
        dao.setFavorite(character.anilistId, !character.isFavorite)
    }

    suspend fun clearHistoryKeepFavorites() {
        dao.clearNonFavorites()
    }
}
