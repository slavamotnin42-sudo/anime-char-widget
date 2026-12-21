package com.example.animecharwidget.worker

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object WorkScheduler {
    private const val PERIODIC_NAME = "anime_char_periodic_update"
    private const val ONE_TIME_NAME = "anime_char_immediate_update"

    private val networkConstraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    fun schedulePeriodic(context: Context, intervalMinutes: Long) {
        val safeInterval = intervalMinutes.coerceAtLeast(15L)
        val request = PeriodicWorkRequestBuilder<AnimeCharWorker>(safeInterval, TimeUnit.MINUTES)
            .setConstraints(networkConstraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    /**
     * Запускает немедленное обновление.
     *
     * ВАЖНО: периодический Worker здесь НЕ отменяется и НЕ перепланируется —
     * иначе WorkManager иногда стартует новый периодический в ту же миллисекунду,
     * и получается два параллельных Worker'а (гонка). От гонки защищает
     * Mutex внутри AnimeCharWorker.
     */
    fun triggerImmediateUpdate(context: Context) {
        val wm = WorkManager.getInstance(context)

        val existing = runCatching {
            wm.getWorkInfosForUniqueWork(ONE_TIME_NAME).get()
        }.getOrDefault(emptyList())

        val isBusy = existing.any {
            it.state == WorkInfo.State.RUNNING || it.state == WorkInfo.State.ENQUEUED
        }
        if (isBusy) {
            Log.d("AnimeChar", "triggerImmediateUpdate: already busy, skip")
            return
        }

        val request = OneTimeWorkRequestBuilder<AnimeCharWorker>()
            .setConstraints(networkConstraints)
            .build()

        wm.enqueueUniqueWork(ONE_TIME_NAME, ExistingWorkPolicy.REPLACE, request)
        Log.d("AnimeChar", "triggerImmediateUpdate: enqueued")
    }

    /**
     * Полностью отменяет и ручной, и периодический Worker.
     * Используется в pinToWidget — чтобы выбранный в истории персонаж
     * не был перезаписан Worker'ом через секунду.
     */
    fun cancelAll(context: Context) {
        val wm = WorkManager.getInstance(context)
        runCatching { wm.cancelUniqueWork(ONE_TIME_NAME) }
        runCatching { wm.cancelUniqueWork(PERIODIC_NAME) }
    }
}
