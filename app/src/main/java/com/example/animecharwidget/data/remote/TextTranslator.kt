package com.example.animecharwidget.data.remote

import android.util.Log
import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object TextTranslator {

    private const val SOURCE_LANG = TranslateLanguage.ENGLISH
    private const val MAX_DESC_CHARS = 600

    private val translators = ConcurrentHashMap<String, Translator>()

    private fun getTranslator(targetLang: String): Translator? {
        val target = when (targetLang.lowercase()) {
            "ru" -> TranslateLanguage.RUSSIAN
            "uk" -> TranslateLanguage.UKRAINIAN
            "de" -> TranslateLanguage.GERMAN
            "fr" -> TranslateLanguage.FRENCH
            "es" -> TranslateLanguage.SPANISH
            "ja" -> TranslateLanguage.JAPANESE
            "zh" -> TranslateLanguage.CHINESE
            else -> return null
        }
        return translators.getOrPut(target) {
            val options = TranslatorOptions.Builder()
                .setSourceLanguage(SOURCE_LANG)
                .setTargetLanguage(target)
                .build()
            Translation.getClient(options)
        }
    }

    suspend fun translate(text: String, targetLang: String): String {
        if (text.isBlank()) return text
        if (targetLang.isBlank() || targetLang.equals("en", ignoreCase = true)) return text

        val clipped = if (text.length > MAX_DESC_CHARS) text.substring(0, MAX_DESC_CHARS) else text
        val translator = getTranslator(targetLang) ?: return clipped

        return try {
            val conditions = DownloadConditions.Builder().requireWifi().build()
            translator.downloadModelIfNeeded(conditions).await()
            translator.translate(clipped).await()
        } catch (e: Exception) {
            Log.w("AnimeChar", "translate failed: ${e.message}")
            clipped
        }
    }

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { cont.resume(it) }
        addOnFailureListener { cont.resumeWithException(it) }
        addOnCanceledListener { cont.cancel() }
    }
}
