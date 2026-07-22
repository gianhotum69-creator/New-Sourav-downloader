package com.sourav.downloader.data.model

import com.google.firebase.firestore.PropertyName
import com.google.gson.annotations.SerializedName

// ─── Firebase Remote Config Models ───────────────────────────────────────────

data class ConfigApp(
    @get:PropertyName("app_name") @set:PropertyName("app_name") var appName: String = "Sourav Downloader",
    @get:PropertyName("home_headline") @set:PropertyName("home_headline") var homeHeadline: String = "Sourav Multi Downloader",
    @get:PropertyName("subtitle") @set:PropertyName("subtitle") var subtitle: String = "Download High Quality Videos from Social Media",
    @get:PropertyName("logo_url") @set:PropertyName("logo_url") var logoUrl: String = "",
    @get:PropertyName("banner_url") @set:PropertyName("banner_url") var bannerUrl: String = "",
    @get:PropertyName("banner_click_url") @set:PropertyName("banner_click_url") var bannerClickUrl: String = "",
    @get:PropertyName("splash_text") @set:PropertyName("splash_text") var splashText: String = "",
    @get:PropertyName("primary_color") @set:PropertyName("primary_color") var primaryColor: String = "#6366F1",
    @get:PropertyName("accent_color") @set:PropertyName("accent_color") var accentColor: String = "#EC4899",
    @get:PropertyName("bg_gradient_start") @set:PropertyName("bg_gradient_start") var bgGradientStart: String = "#090D16",
    @get:PropertyName("bg_gradient_end") @set:PropertyName("bg_gradient_end") var bgGradientEnd: String = "#111827",
    @get:PropertyName("notice_banner") @set:PropertyName("notice_banner") var noticeBanner: String = "",
    @get:PropertyName("is_enabled") @set:PropertyName("is_enabled") var isEnabled: Boolean = true
)

data class MaintenanceStatus(
    @get:PropertyName("is_maintenance") @set:PropertyName("is_maintenance") var isMaintenance: Boolean = false,
    @get:PropertyName("title") @set:PropertyName("title") var title: String = "Under Scheduled Maintenance",
    @get:PropertyName("message") @set:PropertyName("message") var message: String = "We are performing system upgrades.",
    @get:PropertyName("countdown_time") @set:PropertyName("countdown_time") var countdownTime: String = "2026-07-25 12:00:00"
)

data class PopupCurrent(
    @get:PropertyName("is_active") @set:PropertyName("is_active") var isActive: Boolean = false,
    @get:PropertyName("title") @set:PropertyName("title") var title: String = "",
    @get:PropertyName("message") @set:PropertyName("message") var message: String = "",
    @get:PropertyName("image_url") @set:PropertyName("image_url") var imageUrl: String = "",
    @get:PropertyName("button_text") @set:PropertyName("button_text") var buttonText: String = "Learn More",
    @get:PropertyName("button_url") @set:PropertyName("button_url") var buttonUrl: String = "",
    @get:PropertyName("cancellable") @set:PropertyName("cancellable") var cancellable: Boolean = true
)

data class UpdateLatest(
    @get:PropertyName("latest_version") @set:PropertyName("latest_version") var latestVersion: String = "2.4.0",
    @get:PropertyName("force_update") @set:PropertyName("force_update") var forceUpdate: Boolean = false,
    @get:PropertyName("download_url") @set:PropertyName("download_url") var downloadUrl: String = "",
    @get:PropertyName("whats_new") @set:PropertyName("whats_new") var whatsNew: String = "",
    @get:PropertyName("min_supported_version") @set:PropertyName("min_supported_version") var minSupportedVersion: String = "2.0.0"
)

data class AdsSettings(
    @get:PropertyName("enable_ads") @set:PropertyName("enable_ads") var enableAds: Boolean = true,
    @get:PropertyName("banner_id") @set:PropertyName("banner_id") var bannerId: String = "",
    @get:PropertyName("interstitial_id") @set:PropertyName("interstitial_id") var interstitialId: String = "",
    @get:PropertyName("native_id") @set:PropertyName("native_id") var nativeId: String = "",
    @get:PropertyName("rewarded_id") @set:PropertyName("rewarded_id") var rewardedId: String = "",
    @get:PropertyName("ad_frequency") @set:PropertyName("ad_frequency") var adFrequency: Int = 3
)

data class UserProfile(
    @get:PropertyName("uid") @set:PropertyName("uid") var uid: String = "",
    @get:PropertyName("name") @set:PropertyName("name") var name: String = "Anonymous User",
    @get:PropertyName("email") @set:PropertyName("email") var email: String = "",
    @get:PropertyName("role") @set:PropertyName("role") var role: String = "user",
    @get:PropertyName("status") @set:PropertyName("status") var status: String = "active",
    @get:PropertyName("join_date") @set:PropertyName("join_date") var joinDate: Long = System.currentTimeMillis(),
    @get:PropertyName("last_login") @set:PropertyName("last_login") var lastLogin: Long = System.currentTimeMillis(),
    @get:PropertyName("device") @set:PropertyName("device") var device: String = "Android Device",
    @get:PropertyName("app_version") @set:PropertyName("app_version") var appVersion: String = "2.4.0",
    @get:PropertyName("downloads_enabled") @set:PropertyName("downloads_enabled") var downloadsEnabled: Boolean = true,
    @get:PropertyName("ban_reason") @set:PropertyName("ban_reason") var banReason: String = ""
)

// ─── API Response Models (r-gengpt-api.vercel.app) ───────────────────────────

data class ApiResponse(
    val status: Boolean?,
    val code: Int?,
    val meta: Any?,
    val request: Any?,
    val data: ApiVideoData?
)

data class ApiVideoData(
    val title: String?,
    val thumbnail: String?,
    val duration: String?,
    val url: String?,
    val medias: List<MediaItem>?
)

data class MediaItem(
    val label: String?,
    val quality: String?,
    val extension: String?,
    val width: Int?,
    val height: Int?,
    val fps: Int?,
    val bitrate: Long?,
    @SerializedName("mimeType") val mimeType: String?,
    val url: String?
) {
    fun isVideo(): Boolean = mimeType?.startsWith("video") == true ||
            extension?.lowercase() == "mp4" || extension?.lowercase() == "webm"

    fun isMp4(): Boolean = extension?.lowercase() == "mp4" ||
            mimeType?.contains("mp4") == true

    fun isAudio(): Boolean = mimeType?.startsWith("audio") == true ||
            extension?.lowercase() == "mp3" || extension?.lowercase() == "m4a"

    fun resolutionLabel(): String = when {
        width != null && height != null -> "${width}x${height}"
        quality != null -> quality
        label != null -> label
        else -> "Unknown"
    }

    fun qualitySortKey(): Int {
        val h = height ?: 0
        if (h > 0) return h
        val q = quality ?: label ?: ""
        return q.filter { it.isDigit() }.toIntOrNull() ?: 0
    }
}

// ─── Download Models ──────────────────────────────────────────────────────────

data class VideoMetadata(
    val id: String,
    val platform: String,
    val title: String,
    val thumbnailUrl: String,
    val durationSeconds: Int,
    val medias: List<MediaItem>
) {
    fun mp4Medias(): List<MediaItem> =
        medias.filter { it.isMp4() && it.url?.isNotEmpty() == true }
            .sortedByDescending { it.qualitySortKey() }

    fun allValidMedias(): List<MediaItem> =
        medias.filter { it.url?.isNotEmpty() == true }
            .sortedByDescending { it.qualitySortKey() }
}

data class DownloadTask(
    val id: String = System.currentTimeMillis().toString(),
    val fileName: String,
    val url: String,
    val platform: String = "Social Media",
    val thumbnailUrl: String = "",
    val progress: Int = 0,
    val status: DownloadStatus = DownloadStatus.PENDING,
    val totalSizeMb: Double = 0.0,
    val downloadedSizeMb: Double = 0.0,
    val speedKbps: Double = 0.0,
    val remainingSeconds: Int = 0,
    val filePath: String = "",
    val downloadManagerId: Long = -1L
)

enum class DownloadStatus { PENDING, DOWNLOADING, PAUSED, COMPLETED, FAILED, CANCELLED }

data class DownloadHistoryItem(
    val id: String = System.currentTimeMillis().toString(),
    val title: String,
    val platform: String,
    val thumbnailUrl: String,
    val dateAdded: Long = System.currentTimeMillis(),
    val fileSizeMb: Double,
    val filePath: String,
    val fileType: String
)

data class LocalFileItem(
    val name: String,
    val path: String,
    val sizeBytes: Long,
    val fileType: String,
    val lastModified: Long,
    val extension: String
)

data class AppSettings(
    val isDarkMode: Boolean = true,
    val language: String = "English",
    val autoUpdateCheck: Boolean = true,
    val downloadLocation: String = "Downloads",
    val notificationsEnabled: Boolean = true,
    val clipboardDetectionEnabled: Boolean = true,
    val showAllFormats: Boolean = false,
    val themeColorHex: String = "#6366F1"
)
