package com.sourav.downloader.data.repository

import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializer
import com.sourav.downloader.data.model.ApiResponse
import com.sourav.downloader.data.model.MediaItem
import com.sourav.downloader.data.model.VideoMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.net.URLEncoder

interface VercelApiService {
    @GET("api/video/download")
    suspend fun downloadVideo(
        @Query(value = "url", encoded = true) encodedUrl: String
    ): ApiResponse
}

class VideoRepository {

    private val api: VercelApiService by lazy {
        // Lenient Gson: silently returns null when the API sends a non-numeric
        // string (e.g. "SUCCESS_CACHED") for a field that is typed as Int/Long.
        val lenientGson = GsonBuilder()
            .registerTypeAdapter(Int::class.javaObjectType, JsonDeserializer { json, _, _ ->
                try { json?.asInt } catch (_: Exception) { null }
            })
            .registerTypeAdapter(Long::class.javaObjectType, JsonDeserializer { json, _, _ ->
                try { json?.asLong } catch (_: Exception) { null }
            })
            .create()

        Retrofit.Builder()
            .baseUrl("https://r-gengpt-api.vercel.app/")
            .addConverterFactory(GsonConverterFactory.create(lenientGson))
            .build()
            .create(VercelApiService::class.java)
    }

    suspend fun fetchVideoMetadata(videoUrl: String): Result<VideoMetadata> =
        withContext(Dispatchers.IO) {
            try {
                val encodedUrl = URLEncoder.encode(videoUrl.trim(), "UTF-8")
                val response = api.downloadVideo(encodedUrl)

                val data = response.data
                    ?: return@withContext Result.failure(Exception("No data returned from API"))

                val medias: List<MediaItem> = data.medias?.filter {
                    !it.url.isNullOrEmpty()
                } ?: emptyList()

                if (medias.isEmpty()) {
                    return@withContext Result.failure(Exception("No downloadable formats found"))
                }

                val metadata = VideoMetadata(
                    id = System.currentTimeMillis().toString(),
                    platform = detectPlatform(videoUrl),
                    title = data.title?.ifEmpty { "Video from ${detectPlatform(videoUrl)}" }
                        ?: "Video from ${detectPlatform(videoUrl)}",
                    thumbnailUrl = data.thumbnail ?: "",
                    durationSeconds = parseDuration(data.duration),
                    medias = medias
                )

                Result.success(metadata)
            } catch (e: Exception) {
                Result.failure(Exception(formatError(e)))
            }
        }

    private fun parseDuration(duration: Int?): Int = duration ?: 0

    private fun formatError(e: Exception): String {
        val msg = e.message ?: "Unknown error"
        return when {
            msg.contains("Unable to resolve host") -> "No internet connection"
            msg.contains("timeout") -> "Request timed out. Try again."
            msg.contains("404") -> "Video not found or link expired"
            msg.contains("403") -> "Access denied. Link may be private."
            else -> "Failed to fetch video: $msg"
        }
    }

    fun detectPlatform(url: String): String {
        val lower = url.lowercase()
        return when {
            lower.contains("instagram.com") || lower.contains("instagr.am") -> "Instagram"
            lower.contains("youtube.com") || lower.contains("youtu.be") -> "YouTube"
            lower.contains("facebook.com") || lower.contains("fb.watch") || lower.contains("fb.com") -> "Facebook"
            lower.contains("tiktok.com") -> "TikTok"
            lower.contains("twitter.com") || lower.contains("x.com") -> "Twitter/X"
            else -> "Social Media"
        }
    }

    fun isSupportedUrl(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains("instagram.com") || lower.contains("instagr.am") ||
                lower.contains("youtube.com") || lower.contains("youtu.be") ||
                lower.contains("facebook.com") || lower.contains("fb.watch") ||
                lower.contains("fb.com")
    }
}
