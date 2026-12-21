package com.example.animecharwidget.data.remote

import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Офлайн-перевод через ML Kit. Никаких API-ключей и сетевых запросов на каждое слово:
 * языковая модель скачивается один раз (~30 MB) и дальше работает локально.
 *
 * Если модель не скачана и нет Wi-Fi (или любая другая ошибка) — возвращает оригинал,
 * чтобы виджет никогда не ломался из-за перевода.
 */
object TextTranslator {

    private const val SOURCE_LANG = TranslateLanguage.ENGLISH

    suspend fun translate(text: String, targetLang: String): String {
        if (text.isBlank()) return text
        if (targetLang.isBlank() || targetLang.equals("en", ignoreCase = true)) return text

        val target = when (targetLang.lowercase()) {
            "ru" -> TranslateLanguage.RUSSIAN
            "uk" -> TranslateLanguage.UKRAINIAN
            "de" -> TranslateLanguage.GERMAN
            "fr" -> TranslateLanguage.FRENCH
            "es" -> TranslateLanguage.SPANISH
            "ja" -> TranslateLanguage.JAPANESE
            "zh" -> TranslateLanguage.CHINESE
            else -> return text
        }

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(SOURCE_LANG)
            .setTargetLanguage(target)
            .build()
        val translator = Translation.getClient(options)

        return try {
            val conditions = DownloadConditions.Builder()
                .requireWifi()
                .build()
            translator.downloadModelIfNeeded(conditions).await()
            translator.translate(text).await()
        } catch (e: Exception) {
            text
        } finally {
            runCatching { translator.close() }
        }
    }

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { cont.resume(it) }
        addOnFailureListener { cont.resumeWithException(it) }
        addOnCanceledListener { cont.cancel() }
    }
}
