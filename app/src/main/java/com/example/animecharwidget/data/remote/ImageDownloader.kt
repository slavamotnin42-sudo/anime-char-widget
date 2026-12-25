package com.example.animecharwidget.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class ImageDownloader(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val avatarsDir: File
        get() = File(context.filesDir, "avatars").apply { if (!exists()) mkdirs() }

    suspend fun downloadAndCompress(
        imageUrl: String,
        anilistId: Int,
        keepPaths: Set<String> = emptySet()
    ): String? = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(imageUrl).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@withContext null
            val bytes = response.body?.bytes() ?: return@withContext null

            val original = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: return@withContext null

            val targetWidth = 400
            val scaled = if (original.width > targetWidth) {
                val ratio = targetWidth.toFloat() / original.width.toFloat()
                val targetHeight = (original.height * ratio).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(original, targetWidth, targetHeight, true).also {
                    if (it !== original) original.recycle()
                }
            } else {
                original
            }

            val outFile = File(avatarsDir, "char_${anilistId}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 65, fos)
            }
            scaled.recycle()

            cleanupOldFiles(maxFiles = 200, keepPaths = keepPaths)
            outFile.absolutePath
        }
    }

    private fun cleanupOldFiles(maxFiles: Int, keepPaths: Set<String>) {
        val files = avatarsDir.listFiles()?.sortedByDescending { it.lastModified() } ?: return
        val toDelete = files.drop(maxFiles).filter { it.absolutePath !in keepPaths }
        toDelete.forEach { runCatching { it.delete() } }
    }
}
