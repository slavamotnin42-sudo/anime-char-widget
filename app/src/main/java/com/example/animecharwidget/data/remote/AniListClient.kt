package com.example.animecharwidget.data.remote

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.random.Random

data class RemoteCharacter(
    val anilistId: Int,
    val name: String,
    val animeTitle: String,
    val description: String,
    val imageUrl: String,
    val siteUrl: String
)

class AniListClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val endpoint = "https://graphql.anilist.co"
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun fetchRandomCharacter(
        genres: Set<String>,
        excludedIds: Set<Int>
    ): RemoteCharacter? = withContext(Dispatchers.IO) {
        val dollar = "$"
        val query = """
            query (${dollar}page: Int, ${dollar}perPage: Int, ${dollar}genres: [String]) {
              Page(page: ${dollar}page, perPage: ${dollar}perPage) {
                media(type: ANIME, sort: POPULARITY_DESC, genre_in: ${dollar}genres, isAdult: false) {
                  title {
                    romaji
                    english
                  }
                  characters(sort: [ROLE, FAVOURITES_DESC], perPage: 12) {
                    edges {
                      role
                      node {
                        id
                        name { full }
                        description
                        image { large }
                        siteUrl
                      }
                    }
                  }
                }
              }
            }
        """.trimIndent()

        repeat(4) { attempt ->
            val maxPage = if (attempt < 2) 15 else 5
            val randomPage = Random.nextInt(1, maxPage + 1)

            val variables = JSONObject().apply {
                put("page", randomPage)
                put("perPage", 10)
                if (genres.isNotEmpty()) {
                    put("genres", JSONArray(genres.toList()))
                }
            }

            val payload = JSONObject().apply {
                put("query", query)
                put("variables", variables)
            }

            val request = Request.Builder()
                .url(endpoint)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.w("AnimeChar", "AniList HTTP ${response.code} (genres=${genres.size}, page=$randomPage)")
                    return@use
                }
                val body = response.body?.string() ?: return@use
                val candidates = parseCandidates(body, excludedIds)
                if (candidates.isNotEmpty()) {
                    return@withContext candidates.random()
                }
            }
        }
        null
    }

    private fun parseCandidates(jsonStr: String, excludedIds: Set<Int>): List<RemoteCharacter> {
        val result = mutableListOf<RemoteCharacter>()
        val root = JSONObject(jsonStr)
        val mediaArray = root.optJSONObject("data")
            ?.optJSONObject("Page")
            ?.optJSONArray("media") ?: return emptyList()

        for (i in 0 until mediaArray.length()) {
            val media = mediaArray.optJSONObject(i) ?: continue
            val titleObj = media.optJSONObject("title")
            val animeTitle = titleObj?.optString("english")?.takeIf { it.isNotBlank() && it != "null" }
                ?: titleObj?.optString("romaji")?.takeIf { it.isNotBlank() && it != "null" }
                ?: continue

            val edges = media.optJSONObject("characters")?.optJSONArray("edges") ?: continue
            for (j in 0 until edges.length()) {
                val edge = edges.optJSONObject(j) ?: continue
                val role = edge.optString("role")
                if (role != "MAIN" && role != "SUPPORTING") continue

                val node = edge.optJSONObject("node") ?: continue
                val id = node.optInt("id", -1)
                if (id <= 0 || id in excludedIds) continue

                val name = node.optJSONObject("name")?.optString("full")?.trim().orEmpty()
                val rawDesc = node.optString("description", "")
                val cleanDesc = TextCleaner.clean(if (rawDesc == "null") "" else rawDesc)
                val imageUrl = node.optJSONObject("image")?.optString("large").orEmpty()
                val siteUrl = node.optString("siteUrl", "https://anilist.co/character/$id")

                if (name.isBlank() || imageUrl.isBlank() || imageUrl == "null" || cleanDesc.length < 30) {
                    continue
                }

                result.add(
                    RemoteCharacter(
                        anilistId = id,
                        name = name,
                        animeTitle = animeTitle,
                        description = cleanDesc,
                        imageUrl = imageUrl,
                        siteUrl = siteUrl
                    )
                )
            }
        }
        return result
    }
}
