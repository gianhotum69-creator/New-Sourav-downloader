package com.sourav.downloader

import android.Manifest
import android.app.DownloadManager
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.sourav.downloader.ui.screens.ClipboardDetectionDialog
import com.sourav.downloader.ui.screens.HomeScreen
import com.sourav.downloader.ui.screens.MaintenanceOverlay
import com.sourav.downloader.ui.screens.PopupDialog
import com.sourav.downloader.ui.screens.UpdateDialog
import com.sourav.downloader.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    // Runtime permission launcher for POST_NOTIFICATIONS (Android 13+)
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* granted or denied – DownloadManager handles both gracefully */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Request POST_NOTIFICATIONS at startup on Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this, Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        handleIncomingIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsState()
            var showPopup by remember { mutableStateOf(true) }

            Box(modifier = Modifier.fillMaxSize()) {

                HomeScreen(
                    viewModel = viewModel,
                    uiState = uiState,
                    onStartDownload = { url, fileName, platform ->
                        startDownload(url, fileName, platform)
                    }
                )

                MaintenanceOverlay(maintenance = uiState.maintenanceStatus)
                UpdateDialog(update = uiState.updateLatest)

                if (showPopup) {
                    PopupDialog(
                        popup = uiState.popupCurrent,
                        onDismiss = { showPopup = false }
                    )
                }

                uiState.detectedClipboardUrl?.let { url ->
                    ClipboardDetectionDialog(
                        url = url,
                        onAccept = { viewModel.acceptClipboardUrl() },
                        onDismiss = { viewModel.dismissClipboardUrl() }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        if (_uiState().appSettings.clipboardDetectionEnabled) {
            checkClipboardForMediaUrl()
        }
    }

    private fun _uiState() = viewModel.uiState.value

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (Intent.ACTION_SEND == intent.action && "text/plain" == intent.type) {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
            val url = extractUrlFromText(sharedText)
            if (url.isNotEmpty()) {
                viewModel.onUrlInputChanged(url)
                viewModel.extractMedia()
            }
        }
    }

    private fun checkClipboardForMediaUrl() {
        try {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            if (clipboard != null && clipboard.hasPrimaryClip()) {
                val text = clipboard.primaryClip?.getItemAt(0)?.text?.toString() ?: ""
                val url = extractUrlFromText(text)
                if (url.isNotEmpty()) viewModel.onClipboardUrlDetected(url)
            }
        } catch (_: Exception) {}
    }

    private fun extractUrlFromText(text: String): String =
        text.split("\\s+".toRegex())
            .firstOrNull { it.startsWith("http://") || it.startsWith("https://") }
            ?: ""

    /**
     * Enqueues the download directly with Android's DownloadManager.
     * No WorkManager / foreground service involved — DownloadManager runs in
     * the system process and shows its own progress notification, so there are
     * no foreground-service permission issues on any Android version.
     */
    private fun startDownload(url: String, fileName: String, platform: String) {
        if (url.isBlank()) return
        try {
            val dm = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val request = DownloadManager.Request(Uri.parse(url))
                .setTitle("$platform – $fileName")
                .setDescription("Downloading via Sourav Multi Downloader")
                .setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                )
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)
                .addRequestHeader("User-Agent", "Mozilla/5.0 (Linux; Android 13)")
            dm.enqueue(request)
        } catch (e: Exception) {
            // Surface the error back to the UI so the user knows why it failed
            viewModel.showError("Download failed: ${e.message}")
        }
    }
}
