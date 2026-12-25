package com.example.animecharwidget

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import androidx.work.WorkManager
import com.example.animecharwidget.data.local.CharacterEntity
import com.example.animecharwidget.data.prefs.UserSettings
import com.example.animecharwidget.data.repository.CharacterRepository
import com.example.animecharwidget.ui.screens.HistoryScreen
import com.example.animecharwidget.ui.screens.SettingsScreen
import com.example.animecharwidget.ui.theme.AnimeCharTheme
import com.example.animecharwidget.widget.AnimeCharWidgetProvider
import com.example.animecharwidget.worker.WorkScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class MainActivity : ComponentActivity() {

    private val pendingCharacterId = mutableStateOf<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        extractCharacterId(intent)

        val repo = CharacterRepository(applicationContext)

        lifecycleScope.launch {
            val s = repo.settings.getSettings()
            WorkScheduler.schedulePeriodic(applicationContext, s.updateIntervalMinutes)
        }

        setContent {
            AnimeCharTheme {
                val scope = rememberCoroutineScope()
                val settings by repo.settings.settingsFlow.collectAsState(initial = UserSettings())
                val history by repo.observeAll().collectAsState(initial = emptyList())

                var selectedTab by remember { mutableIntStateOf(0) }
                var sheetCharacter by remember { mutableStateOf<CharacterEntity?>(null) }

                val targetId = pendingCharacterId.value
                LaunchedEffect(targetId, history) {
                    if (targetId != null && targetId > 0 && history.isNotEmpty()) {
                        val found = history.firstOrNull { it.anilistId == targetId }
                        if (found != null) {
                            selectedTab = 1
                            sheetCharacter = found
                            pendingCharacterId.value = null
                        }
                    }
                }

                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            NavigationBarItem(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                icon = { Icon(Icons.Default.Settings, contentDescription = "Настройки") },
                                label = { Text("Настройки") }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                icon = { Icon(Icons.Default.History, contentDescription = "История") },
                                label = { Text("История") }
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        when (selectedTab) {
                            0 -> SettingsScreen(
                                settings = settings,
                                onApplyAndRefresh = { genres, interval, language, theme, opacity ->
                                    scope.launch {
                                        repo.settings.saveGenresAndInterval(genres, interval)
                                        repo.settings.saveTargetLanguage(language)
                                        repo.settings.saveTheme(theme)
                                        repo.settings.saveOpacity(opacity)
                                        WorkScheduler.schedulePeriodic(applicationContext, interval)
                                        WorkScheduler.triggerImmediateUpdate(applicationContext)

                                        Toast.makeText(
                                            this@MainActivity,
                                            "Сохранено! Обновление виджета запущено...",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            )

                            1 -> HistoryScreen(
                                characters = history,
                                selectedCharacter = sheetCharacter,
                                onSelectCharacter = { sheetCharacter = it },
                                onToggleFavorite = { char ->
                                    scope.launch { repo.toggleFavorite(char) }
                                },
                                onClearHistory = {
                                    scope.launch {
                                        repo.clearHistoryKeepFavorites()
                                        Toast.makeText(
                                            this@MainActivity,
                                            "История очищена (избранное сохранено)",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                onPinToWidget = { char ->
                                    scope.launch {
                                        val interval = repo.settings.getSettings().updateIntervalMinutes
                                        repo.pinToWidget(char)
                                        delay(100)
                                        AnimeCharWidgetProvider.updateAllWidgets(applicationContext)
                                        WorkScheduler.schedulePeriodic(applicationContext, interval)
                                        Toast.makeText(
                                            this@MainActivity,
                                            "${char.name} отправлен на виджет",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractCharacterId(intent)
    }

    private fun extractCharacterId(intent: Intent?) {
        val id = intent?.getIntExtra(AnimeCharWidgetProvider.EXTRA_CHARACTER_ANILIST_ID, -1) ?: -1
        if (id > 0) {
            pendingCharacterId.value = id
        }
    }
}
