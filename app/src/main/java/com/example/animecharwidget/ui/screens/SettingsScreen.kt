package com.example.animecharwidget.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.animecharwidget.data.prefs.AvailableGenres
import com.example.animecharwidget.data.prefs.AvailableLanguages
import com.example.animecharwidget.data.prefs.UpdateIntervals
import com.example.animecharwidget.data.prefs.UserSettings
import com.example.animecharwidget.data.prefs.WidgetOpacity
import com.example.animecharwidget.data.prefs.WidgetTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    onApplyAndRefresh: (
        genres: Set<String>,
        intervalMinutes: Long,
        language: String,
        theme: WidgetTheme,
        opacity: WidgetOpacity
    ) -> Unit
) {
    var selectedGenres by remember(settings.selectedGenres) {
        mutableStateOf(settings.selectedGenres)
    }
    var selectedInterval by remember(settings.updateIntervalMinutes) {
        mutableLongStateOf(settings.updateIntervalMinutes)
    }
    var selectedLanguage by remember(settings.targetLanguage) {
        mutableStateOf(settings.targetLanguage)
    }
    var selectedTheme by remember(settings.theme) {
        mutableStateOf(settings.theme)
    }
    var selectedOpacity by remember(settings.opacity) {
        mutableStateOf(settings.opacity)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(text = "Жанры аниме", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AvailableGenres.ALL.forEach { genre ->
                val isSelected = genre in selectedGenres
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        selectedGenres = if (isSelected) {
                            (selectedGenres - genre).ifEmpty { setOf(genre) }
                        } else {
                            selectedGenres + genre
                        }
                    },
                    label = { Text(genre) }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(text = "Язык описания", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AvailableLanguages.ALL.forEach { (code, label) ->
                FilterChip(
                    selected = selectedLanguage == code,
                    onClick = { selectedLanguage = code },
                    label = { Text(label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(text = "Тема виджета", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedTheme == WidgetTheme.DARK,
                onClick = { selectedTheme = WidgetTheme.DARK },
                label = { Text("Тёмная") }
            )
            FilterChip(
                selected = selectedTheme == WidgetTheme.LIGHT,
                onClick = { selectedTheme = WidgetTheme.LIGHT },
                label = { Text("Светлая") }
            )
            FilterChip(
                selected = selectedTheme == WidgetTheme.AMOLED,
                onClick = { selectedTheme = WidgetTheme.AMOLED },
                label = { Text("AMOLED") }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(text = "Прозрачность фона", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WidgetOpacity.entries.forEach { op ->
                FilterChip(
                    selected = selectedOpacity == op,
                    onClick = { selectedOpacity = op },
                    label = { Text("${op.percent}%") }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(text = "Интервал автообновления", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            UpdateIntervals.OPTIONS_MINUTES.forEach { minutes ->
                FilterChip(
                    selected = selectedInterval == minutes,
                    onClick = { selectedInterval = minutes },
                    label = { Text(UpdateIntervals.format(minutes)) }
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = {
                onApplyAndRefresh(
                    selectedGenres,
                    selectedInterval,
                    selectedLanguage,
                    selectedTheme,
                    selectedOpacity
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Применить и обновить виджет")
        }
    }
}
