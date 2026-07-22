package com.sourav.downloader.admin.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

class AdminRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {

    // 1. Update App Branding
    suspend fun updateAppBranding(
        appName: String,
        headline: String,
        subtitle: String,
        primaryColor: String,
        noticeBanner: String
    ): Result<Unit> = runCatching {
        val data = mapOf(
            "app_name" to appName,
            "home_headline" to headline,
            "subtitle" to subtitle,
            "primary_color" to primaryColor,
            "notice_banner" to noticeBanner,
            "is_enabled" to true
        )
        firestore.collection("config").document("app").set(data, SetOptions.merge()).await()
        logAdminAction("Update App Branding", "AppName=$appName")
    }

    // 2. Toggle Maintenance Mode
    suspend fun updateMaintenanceMode(
        isMaintenance: Boolean,
        title: String,
        message: String,
        countdownTime: String
    ): Result<Unit> = runCatching {
        val data = mapOf(
            "is_maintenance" to isMaintenance,
            "title" to title,
            "message" to message,
            "countdown_time" to countdownTime
        )
        firestore.collection("maintenance").document("status").set(data, SetOptions.merge()).await()
        logAdminAction("Toggle Maintenance", "enabled=$isMaintenance")
    }

    // 3. Update Popup Notification
    suspend fun updatePopupNotification(
        isActive: Boolean,
        title: String,
        message: String,
        buttonText: String,
        buttonUrl: String,
        cancellable: Boolean
    ): Result<Unit> = runCatching {
        val data = mapOf(
            "is_active" to isActive,
            "title" to title,
            "message" to message,
            "button_text" to buttonText,
            "button_url" to buttonUrl,
            "cancellable" to cancellable
        )
        firestore.collection("popup").document("current").set(data, SetOptions.merge()).await()
        logAdminAction("Update Popup", "active=$isActive, title=$title")
    }

    // 4. Publish Release Version
    suspend fun updateLatestRelease(
        latestVersion: String,
        forceUpdate: Boolean,
        downloadUrl: String,
        whatsNew: String
    ): Result<Unit> = runCatching {
        val data = mapOf(
            "latest_version" to latestVersion,
            "force_update" to forceUpdate,
            "download_url" to downloadUrl,
            "whats_new" to whatsNew,
            "min_supported_version" to "2.0.0"
        )
        firestore.collection("update").document("latest").set(data, SetOptions.merge()).await()
        logAdminAction("Publish Release", "version=$latestVersion, force=$forceUpdate")
    }

    // 5. Update Ads Settings
    suspend fun updateAdsSettings(
        enableAds: Boolean,
        bannerId: String,
        interstitialId: String,
        rewardedId: String
    ): Result<Unit> = runCatching {
        val data = mapOf(
            "enable_ads" to enableAds,
            "banner_id" to bannerId,
            "interstitial_id" to interstitialId,
            "rewarded_id" to rewardedId,
            "ad_frequency" to 3
        )
        firestore.collection("ads").document("settings").set(data, SetOptions.merge()).await()
        logAdminAction("Update Ads", "enabled=$enableAds")
    }

    // 6. Ban or Unban User
    suspend fun updateUserStatus(uid: String, status: String, banReason: String): Result<Unit> =
        runCatching {
            val data = mapOf(
                "status" to status,
                "ban_reason" to banReason
            )
            firestore.collection("users").document(uid).set(data, SetOptions.merge()).await()
            logAdminAction("User Status", "uid=$uid, status=$status")
        }

    // 7. Broadcast Announcement
    suspend fun sendAnnouncement(title: String, message: String): Result<Unit> = runCatching {
        val data = mapOf(
            "title" to title,
            "message" to message,
            "timestamp" to System.currentTimeMillis(),
            "sent_by" to (auth.currentUser?.email ?: "admin")
        )
        firestore.collection("announcements").add(data).await()
        logAdminAction("Broadcast", "title=$title")
    }

    // ─── Audit Log ────────────────────────────────────────────────────────────
    private suspend fun logAdminAction(action: String, details: String) {
        runCatching {
            val log = mapOf(
                "adminUid" to (auth.currentUser?.uid ?: "unknown"),
                "adminEmail" to (auth.currentUser?.email ?: "unknown"),
                "action" to action,
                "details" to details,
                "timestamp" to System.currentTimeMillis()
            )
            firestore.collection("admin_logs").add(log).await()
        }
    }
}
