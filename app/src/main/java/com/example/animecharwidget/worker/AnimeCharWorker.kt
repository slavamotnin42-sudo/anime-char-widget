package com.example.animecharwidget.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.animecharwidget.data.repository.CharacterRepository
import com.example.animecharwidget.widget.AnimeCharWidgetProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class AnimeCharWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        private val workMutex = Mutex()
    }

    override suspend fun doWork(): Result = workMutex.withLock {
        Log.d("AnimeChar", "Worker: start")
        val repo = CharacterRepository(applicationContext)
        return try {
            val latest = repo.getCurrentWidgetCharacter()
            val recent = latest != null && (System.currentTimeMillis() - latest.timestamp) < 2000L
            if (recent) {
                Log.d("AnimeChar", "Worker: skip, recent update (${latest?.name})")
                return@withLock Result.success()
            }

            val saved = repo.fetchAndSaveNewCharacter()
            Log.d("AnimeChar", "Worker: saved=${saved?.name}")

            if (isStopped) {
                Log.d("AnimeChar", "Worker: stopped before update, skip widget update")
                return@withLock Result.failure()
            }

            if (saved == null) {
                Log.w("AnimeChar", "Worker: saved=null (AniList down / VPN?)")
                return@withLock Result.failure()
            }

            delay(50)

            AnimeCharWidgetProvider.updateAllWidgets(applicationContext)
            Log.d("AnimeChar", "Worker: widgets updated")

            Result.success()
        } catch (e: Exception) {
            Log.e("AnimeChar", "Worker: exception", e)
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }
}
