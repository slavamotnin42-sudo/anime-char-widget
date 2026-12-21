package com.example.animecharwidget.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Log
import android.widget.RemoteViews
import com.example.animecharwidget.MainActivity
import com.example.animecharwidget.R
import com.example.animecharwidget.data.repository.CharacterRepository
import com.example.animecharwidget.worker.WorkScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

class AnimeCharWidgetProvider : AppWidgetProvider() {

    companion object {
        const val EXTRA_CHARACTER_ANILIST_ID = "extra_character_anilist_id"
        const val ACTION_REFRESH = "com.example.animecharwidget.ACTION_REFRESH_WIDGET"

        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun updateAllWidgets(context: Context) {
            scope.launch {
                val manager = AppWidgetManager.getInstance(context)
                val component = ComponentName(context, AnimeCharWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                Log.d("AnimeChar", "updateAllWidgets: ids=${ids.size}")
                ids.forEach { id ->
                    updateWidget(context, manager, id)
                }
                Log.d("AnimeChar", "updateAllWidgets: done")
            }
        }

        private suspend fun updateWidget(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int
        ) {
            val repo = CharacterRepository(context)
            val character = runCatching { repo.getCurrentWidgetCharacter() }.getOrNull()

            val options = manager.getAppWidgetOptions(widgetId)
            val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
            val minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
            val isCompact = minWidth < 230
            Log.d("AnimeChar", "updateWidget: id=$widgetId, minWidth=$minWidth, minHeight=$minHeight, compact=$isCompact")

            val layoutId = if (isCompact) R.layout.widget_compact else R.layout.widget_wide
            val views = RemoteViews(context.packageName, layoutId)

            if (character == null) {
                views.setTextViewText(R.id.widget_name, "Нажмите ↻")
                views.setTextViewText(R.id.widget_title, "")
                if (!isCompact) {
                    views.setTextViewText(R.id.widget_desc, "")
                }
                views.setImageViewBitmap(R.id.widget_image, null)
            } else {
                views.setTextViewText(R.id.widget_name, character.name)
                views.setTextViewText(R.id.widget_title, character.animeTitle)
                if (!isCompact) {
                    views.setTextViewText(R.id.widget_desc, character.description)
                }
                val bitmap = decodeSafeBitmap(character.localImagePath)
                views.setImageViewBitmap(R.id.widget_image, bitmap)
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (character != null) {
                    putExtra(EXTRA_CHARACTER_ANILIST_ID, character.anilistId)
                }
            }
            val openPending = PendingIntent.getActivity(
                context,
                widgetId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPending)

            val refreshIntent = Intent(context, AnimeCharWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                widgetId + 10000,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_refresh, refreshPending)

            manager.updateAppWidget(widgetId, views)
        }

        private fun decodeSafeBitmap(path: String): Bitmap? {
            val file = File(path)
            if (!file.exists()) return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 512) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            return BitmapFactory.decodeFile(file.absolutePath, opts)
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        Log.d("AnimeChar", "onUpdate: ids=${appWidgetIds.size}")
        scope.launch {
            appWidgetIds.forEach { id ->
                updateWidget(context, appWidgetManager, id)
            }
            val repo = CharacterRepository(context)
            val s = repo.settings.getSettings()
            WorkScheduler.schedulePeriodic(context, s.updateIntervalMinutes)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        Log.d("AnimeChar", "onAppWidgetOptionsChanged: id=$appWidgetId")
        scope.launch {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            Log.d("AnimeChar", "onReceive: ACTION_REFRESH")
            WorkScheduler.triggerImmediateUpdate(context)
        }
    }
}
