package com.sourav.downloader.data.worker

import android.app.DownloadManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.delay

class DownloadWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    companion object {
        const val CHANNEL_ID = "sourav_downloader_channel"
        const val NOTIFICATION_ID = 2001
        const val KEY_URL = "DOWNLOAD_URL"
        const val KEY_FILENAME = "DOWNLOAD_FILENAME"
        const val KEY_PLATFORM = "DOWNLOAD_PLATFORM"
        const val KEY_THUMBNAIL = "DOWNLOAD_THUMBNAIL"
        const val OUT_FILE_PATH = "FILE_PATH"
        const val OUT_DM_ID = "DOWNLOAD_MANAGER_ID"
    }

    override suspend fun doWork(): Result {
        val downloadUrl = inputData.getString(KEY_URL)
            ?.takeIf { it.isNotBlank() }
            ?: return Result.failure(workDataOf("ERROR" to "Download URL is empty"))

        val fileName = inputData.getString(KEY_FILENAME)
            ?: "video_${System.currentTimeMillis()}.mp4"
        val platform = inputData.getString(KEY_PLATFORM) ?: "Social Media"

        createNotificationChannel()

        // setForeground() requires POST_NOTIFICATIONS on Android 13+.
        // Wrap in try-catch so a missing runtime permission doesn't kill the worker.
        try {
            setForeground(createForegroundInfo("Starting download…"))
        } catch (_: Exception) {
            // Continue without foreground promotion; DownloadManager handles its own notification.
        }

        return try {
            val downloadManager =
                context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager

            val request = DownloadManager.Request(Uri.parse(downloadUrl))
                .setTitle("$platform – $fileName")
                .setDescription("Downloading via Sourav Multi Downloader")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)
                .addRequestHeader("User-Agent", "Mozilla/5.0 (Linux; Android 13)")

            val downloadId = downloadManager.enqueue(request)

            // Poll progress
            var lastProgress = 0
            var isCompleted = false
            var failed = false

            while (!isCompleted && !isStopped) {
                val query = DownloadManager.Query().setFilterById(downloadId)
                val cursor = downloadManager.query(query)
                if (cursor != null && cursor.moveToFirst()) {
                    val statusCol   = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                    val downloadedCol = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                    val totalCol    = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)

                    val status     = if (statusCol >= 0)     cursor.getInt(statusCol)  else -1
                    val downloaded = if (downloadedCol >= 0) cursor.getLong(downloadedCol) else 0L
                    val total      = if (totalCol >= 0)      cursor.getLong(totalCol)  else -1L

                    when (status) {
                        DownloadManager.STATUS_SUCCESSFUL -> {
                            isCompleted = true
                            setProgress(workDataOf("PROGRESS" to 100))
                            try {
                                notificationManager.notify(
                                    NOTIFICATION_ID + 1,
                                    buildNotification("✅ Download complete: $fileName").build()
                                )
                            } catch (_: Exception) { /* notification permission not granted */ }
                        }
                        DownloadManager.STATUS_FAILED -> {
                            failed = true
                            isCompleted = true
                        }
                        DownloadManager.STATUS_RUNNING -> {
                            if (total > 0) {
                                val progress = ((downloaded * 100L) / total).toInt()
                                if (progress != lastProgress) {
                                    lastProgress = progress
                                    setProgress(workDataOf("PROGRESS" to progress))
                                    try {
                                        notificationManager.notify(
                                            NOTIFICATION_ID,
                                            buildNotification("Downloading… $progress%")
                                                .setProgress(100, progress, false).build()
                                        )
                                    } catch (_: Exception) { /* notification permission not granted */ }
                                }
                            }
                        }
                        else -> { /* PENDING / PAUSED – wait */ }
                    }
                    cursor.close()
                }
                if (!isCompleted) delay(500)
            }

            if (isStopped) {
                downloadManager.remove(downloadId)
                return Result.failure()
            }

            if (failed) {
                return Result.failure(workDataOf("ERROR" to "Download failed via DownloadManager"))
            }

            val destPath = "${Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS).absolutePath}/$fileName"
            Result.success(workDataOf(OUT_FILE_PATH to destPath, OUT_DM_ID to downloadId))
        } catch (e: Exception) {
            Result.failure(workDataOf("ERROR" to (e.message ?: "Unknown error")))
        }
    }

    private fun createForegroundInfo(text: String): ForegroundInfo =
        ForegroundInfo(NOTIFICATION_ID, buildNotification(text).build())

    private fun buildNotification(text: String): NotificationCompat.Builder =
        NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("Sourav Multi Downloader")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOnlyAlertOnce(true)

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "Media Downloads", NotificationManager.IMPORTANCE_LOW
            ).apply { description = "Background video download progress" }
            notificationManager.createNotificationChannel(channel)
        }
    }
}
