package com.sourav.downloader.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sourav.downloader.data.model.MaintenanceStatus
import com.sourav.downloader.data.model.PopupCurrent
import com.sourav.downloader.data.model.UpdateLatest
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

// ─── Countdown Model ──────────────────────────────────────────────────────────

data class CountdownTime(
    val days: Long = 0,
    val hours: Long = 0,
    val minutes: Long = 0,
    val seconds: Long = 0
)

fun calculateRemainingTime(countdownTimeStr: String): CountdownTime {
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        val target = sdf.parse(countdownTimeStr) ?: return CountdownTime()
        val diff = (target.time - System.currentTimeMillis()).coerceAtLeast(0L)
        CountdownTime(
            days = diff / 86_400_000L,
            hours = (diff % 86_400_000L) / 3_600_000L,
            minutes = (diff % 3_600_000L) / 60_000L,
            seconds = (diff % 60_000L) / 1_000L
        )
    } catch (_: Exception) {
        CountdownTime()
    }
}

// ─── Maintenance Overlay ──────────────────────────────────────────────────────

@Composable
fun MaintenanceOverlay(maintenance: MaintenanceStatus) {
    if (!maintenance.isMaintenance) return

    var remaining by remember(maintenance.countdownTime) {
        mutableStateOf(calculateRemainingTime(maintenance.countdownTime))
    }

    LaunchedEffect(maintenance.countdownTime) {
        while (true) {
            remaining = calculateRemainingTime(maintenance.countdownTime)
            delay(1000L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090D16))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFFF59E0B).copy(alpha = 0.15f),
                modifier = Modifier.size(88.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Build, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(48.dp))
                }
            }

            Text(
                text = maintenance.title.ifEmpty { "App Under Maintenance" },
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(
                text = maintenance.message,
                fontSize = 14.sp,
                color = Color.LightGray,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(8.dp))
            Text("Estimated Service Restoration", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFFBBF24))
            Spacer(Modifier.height(4.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CountdownBox(number = remaining.days, label = "DAYS")
                Text(":", color = Color(0xFFFBBF24), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                CountdownBox(number = remaining.hours, label = "HRS")
                Text(":", color = Color(0xFFFBBF24), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                CountdownBox(number = remaining.minutes, label = "MIN")
                Text(":", color = Color(0xFFFBBF24), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                CountdownBox(number = remaining.seconds, label = "SEC")
            }
        }
    }
}

@Composable
fun CountdownBox(number: Long, label: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF1E293B),
        modifier = Modifier.size(width = 64.dp, height = 72.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                text = "%02d".format(number),
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFFBBF24)
            )
            Text(label, fontSize = 8.sp, color = Color.Gray, letterSpacing = 1.sp)
        }
    }
}

// ─── Force Update Dialog ──────────────────────────────────────────────────────

@Composable
fun UpdateDialog(update: UpdateLatest) {
    if (!update.forceUpdate && update.latestVersion.isEmpty()) return

    val context = LocalContext.current

    // Only show if current version is less than latest
    val currentVersion = "2.4.0"
    if (compareVersions(currentVersion, update.latestVersion) >= 0) return
    if (update.downloadUrl.isEmpty()) return

    AlertDialog(
        onDismissRequest = { /* not dismissible on force update */ },
        properties = DialogProperties(dismissOnClickOutside = !update.forceUpdate, dismissOnBackPress = !update.forceUpdate),
        containerColor = Color(0xFF1E293B),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = Color(0xFF10B981))
                Text("New Update Available", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF0F172A)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Current Version:", color = Color.Gray, fontSize = 12.sp)
                        Text(currentVersion, color = Color.White, fontSize = 12.sp)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF064E3B)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Latest Version:", color = Color(0xFF34D399), fontSize = 12.sp)
                        Text(update.latestVersion, color = Color(0xFF34D399), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (update.whatsNew.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text("What's New:", color = Color.Gray, fontSize = 12.sp)
                    Text(update.whatsNew, color = Color.LightGray, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(update.downloadUrl))
                    context.startActivity(intent)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Update Now")
            }
        }
    )
}

// ─── Popup Dialog ─────────────────────────────────────────────────────────────

@Composable
fun PopupDialog(popup: PopupCurrent, onDismiss: () -> Unit) {
    if (!popup.isActive) return

    val context = LocalContext.current

    Dialog(
        onDismissRequest = { if (popup.cancellable) onDismiss() },
        properties = DialogProperties(dismissOnClickOutside = popup.cancellable, dismissOnBackPress = popup.cancellable)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF1E293B)
        ) {
            Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Campaign, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(24.dp))
                    Text(popup.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                Text(popup.message, color = Color.LightGray, fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    if (popup.cancellable) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("Close", color = Color.Gray) }
                    }
                    if (popup.buttonUrl.isNotEmpty()) {
                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(popup.buttonUrl))
                                context.startActivity(intent)
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6366F1)),
                            shape = RoundedCornerShape(10.dp)
                        ) { Text(popup.buttonText.ifEmpty { "Open" }) }
                    }
                }
            }
        }
    }
}

// ─── Clipboard Detection Dialog ───────────────────────────────────────────────

@Composable
fun ClipboardDetectionDialog(url: String, onAccept: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1E293B),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.ContentPaste, contentDescription = null, tint = Color(0xFF60A5FA))
                Text("URL Detected", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("A supported video URL was detected in your clipboard:", color = Color.LightGray, fontSize = 13.sp)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF0F172A)
                ) {
                    Text(
                        text = url.take(80) + if (url.length > 80) "…" else "",
                        color = Color(0xFF60A5FA),
                        fontSize = 11.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Text("Would you like to download this video?", color = Color.LightGray, fontSize = 13.sp)
            }
        },
        confirmButton = {
            Button(
                onClick = onAccept,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6366F1)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Download")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Dismiss", color = Color.Gray) }
        }
    )
}

// ─── Helpers ──────────────────────────────────────────────────────────────────

fun compareVersions(v1: String, v2: String): Int {
    val parts1 = v1.split(".").map { it.toIntOrNull() ?: 0 }
    val parts2 = v2.split(".").map { it.toIntOrNull() ?: 0 }
    val maxLen = maxOf(parts1.size, parts2.size)
    for (i in 0 until maxLen) {
        val p1 = parts1.getOrElse(i) { 0 }
        val p2 = parts2.getOrElse(i) { 0 }
        if (p1 != p2) return p1 - p2
    }
    return 0
}
