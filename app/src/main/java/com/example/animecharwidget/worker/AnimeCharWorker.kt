package com.example.animecharwidget.worker

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.animecharwidget.data.repository.CharacterRepository
import com.example.animecharwidget.widget.AnimeCharWidget

class AnimeCharWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val repo = CharacterRepository(applicationContext)
            val saved = repo.fetchAndSaveNewCharacter()
            if (saved != null) {
                AnimeCharWidget().updateAll(applicationContext)
                Result.success()
            } else {
                Result.retry()
            }
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
