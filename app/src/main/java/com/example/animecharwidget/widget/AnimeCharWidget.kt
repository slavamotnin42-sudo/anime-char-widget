package com.example.animecharwidget.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.animecharwidget.MainActivity
import com.example.animecharwidget.data.local.CharacterEntity
import com.example.animecharwidget.data.prefs.WidgetPalette
import com.example.animecharwidget.data.repository.CharacterRepository
import java.io.File

val CharacterIdKey = ActionParameters.Key<Int>(AnimeCharWidget.EXTRA_CHARACTER_ANILIST_ID)

class RefreshWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val repo = CharacterRepository(context)
        repo.settings.setRefreshing(true)
        AnimeCharWidget.forceUpdateAll(context)
        try {
            repo.fetchAndSaveNewCharacter()
        } finally {
            repo.settings.setRefreshing(false)
            AnimeCharWidget.forceUpdateAll(context)
        }
    }
}

class OpenCharacterAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val charId = parameters[CharacterIdKey] ?: -1
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (charId > 0) {
                putExtra(AnimeCharWidget.EXTRA_CHARACTER_ANILIST_ID, charId)
            }
        }
        context.startActivity(intent)
    }
}

class AnimeCharWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            DpSize(140.dp, 140.dp), // 2x2
            DpSize(260.dp, 120.dp), // 4x2
            DpSize(420.dp, 220.dp)  // tablet wide/tall
        )
    )

    companion object {
        const val EXTRA_CHARACTER_ANILIST_ID = "extra_character_anilist_id"

        suspend fun forceUpdateAll(context: Context) {
            val widget = AnimeCharWidget()
            val manager = GlanceAppWidgetManager(context)
            val ids = manager.getGlanceIds(AnimeCharWidget::class.java)
            ids.forEach { id -> widget.update(context, id) }
            widget.updateAll(context)
        }
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = CharacterRepository(context)
        val settings = repo.settings.getSettings()
        val character = repo.getCurrentWidgetCharacter()

        provideContent {
            val size = LocalSize.current
            WidgetContent(
                size = size,
                character = character,
                isRefreshing = settings.isRefreshing,
                palette = settings.palette
            )
        }
    }

    @Composable
    private fun WidgetContent(
        size: DpSize,
        character: CharacterEntity?,
        isRefreshing: Boolean,
        palette: WidgetPalette
    ) {
        val bg = ColorProvider(Color(palette.backgroundColorHex))
        val titleColor = ColorProvider(Color(palette.titleColorHex))
        val subtitleColor = ColorProvider(Color(palette.subtitleColorHex))
        val descColor = ColorProvider(Color(palette.descriptionColorHex))
        val btnBg = ColorProvider(Color(palette.buttonBgColorHex))

        val isCompact2x2 = size.width < 220.dp || size.height < 135.dp
        val isLarge = size.width >= 380.dp && size.height >= 190.dp

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(bg)
                .cornerRadius(24.dp)
                .clickable(
                    actionRunCallback<OpenCharacterAction>(
                        actionParametersOf(
                            CharacterIdKey to (character?.anilistId ?: -1)
                        )
                    )
                )
                .padding(12.dp)
        ) {
            if (character == null) {
                Column(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isRefreshing) "Загрузка..." else "Нажмите ↻ для загрузки",
                        style = TextStyle(color = titleColor, fontSize = 14.sp)
                    )
                    Spacer(modifier = GlanceModifier.height(8.dp))
                    RefreshButton(
                        isRefreshing = isRefreshing,
                        btnBg = btnBg,
                        titleColor = titleColor
                    )
                }
                return@Box
            }

            val bitmap = decodeSafeBitmap(character.localImagePath)

            if (isCompact2x2) {
                Column(modifier = GlanceModifier.fillMaxSize()) {
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .defaultWeight(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PortraitImage(
                            bitmap = bitmap,
                            name = character.name,
                            btnBg = btnBg,
                            titleColor = titleColor,
                            modifier = GlanceModifier
                                .width(76.dp)
                                .fillMaxHeight()
                        )
                        Spacer(modifier = GlanceModifier.width(10.dp))
                        Column(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .fillMaxHeight()
                        ) {
                            Row(
                                modifier = GlanceModifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = character.name,
                                    maxLines = 2,
                                    style = TextStyle(
                                        color = titleColor,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = GlanceModifier.defaultWeight()
                                )
                                Spacer(modifier = GlanceModifier.width(4.dp))
                                RefreshButton(
                                    isRefreshing = isRefreshing,
                                    btnBg = btnBg,
                                    titleColor = titleColor
                                )
                            }
                            Spacer(modifier = GlanceModifier.height(4.dp))
                            Text(
                                text = character.animeTitle,
                                maxLines = 2,
                                style = TextStyle(
                                    color = subtitleColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        }
                    }
                }
            } else {
                val portraitWidth = if (isLarge) 128.dp else 96.dp
                val descMaxLines = if (isLarge) 9 else 4

                Row(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PortraitImage(
                        bitmap = bitmap,
                        name = character.name,
                        btnBg = btnBg,
                        titleColor = titleColor,
                        modifier = GlanceModifier
                            .width(portraitWidth)
                            .height((size.height - 24.dp).coerceIn(96.dp, 260.dp))
                    )

                    Spacer(modifier = GlanceModifier.width(12.dp))

                    Column(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .fillMaxHeight()
                    ) {
                        Row(
                            modifier = GlanceModifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = character.name,
                                maxLines = 1,
                                style = TextStyle(
                                    color = titleColor,
                                    fontSize = if (isLarge) 18.sp else 15.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = GlanceModifier.defaultWeight()
                            )
                            Spacer(modifier = GlanceModifier.width(6.dp))
                            RefreshButton(
                                isRefreshing = isRefreshing,
                                btnBg = btnBg,
                                titleColor = titleColor
                            )
                        }

                        Text(
                            text = character.animeTitle,
                            maxLines = 1,
                            style = TextStyle(
                                color = subtitleColor,
                                fontSize = if (isLarge) 14.sp else 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )

                        Spacer(modifier = GlanceModifier.height(6.dp))

                        Text(
                            text = character.description,
                            maxLines = descMaxLines,
                            style = TextStyle(
                                color = descColor,
                                fontSize = if (isLarge) 14.sp else 13.sp
                            )
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun RefreshButton(
        isRefreshing: Boolean,
        btnBg: ColorProvider,
        titleColor: ColorProvider
    ) {
        Box(
            modifier = GlanceModifier
                .size(28.dp)
                .background(btnBg)
                .cornerRadius(14.dp)
                .clickable(actionRunCallback<RefreshWidgetAction>()),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isRefreshing) "…" else "↻",
                style = TextStyle(
                    color = titleColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }

    @Composable
    private fun PortraitImage(
        bitmap: Bitmap?,
        name: String,
        btnBg: ColorProvider,
        titleColor: ColorProvider,
        modifier: GlanceModifier
    ) {
        if (bitmap != null) {
            Image(
                provider = ImageProvider(bitmap),
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = modifier.cornerRadius(16.dp)
            )
        } else {
            Box(
                modifier = modifier
                    .background(btnBg)
                    .cornerRadius(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "?", style = TextStyle(color = titleColor, fontSize = 24.sp))
            }
        }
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
