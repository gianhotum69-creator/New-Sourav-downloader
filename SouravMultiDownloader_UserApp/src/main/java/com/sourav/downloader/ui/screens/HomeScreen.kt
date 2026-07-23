@file:OptIn(ExperimentalMaterial3Api::class)

package com.sourav.downloader.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.sourav.downloader.data.model.*
import com.sourav.downloader.ui.viewmodel.*
import java.text.SimpleDateFormat
import java.util.*

// ─── Color helpers ────────────────────────────────────────────────────────────

fun parseColor(hex: String, fallback: Color): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (_: Exception) { fallback }

private val DarkBg = Color(0xFF090D16)
private val SurfaceDark = Color(0xFF0F172A)
private val CardDark = Color(0xFF1E293B)
private val NeonBlue = Color(0xFF60A5FA)
private val NeonPurple = Color(0xFFA78BFA)
private val TextGray = Color(0xFF9CA3AF)

// ─── LED Marquee Header ───────────────────────────────────────────────────────

@Composable
fun MarqueeHeader(text: String, modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "marquee")
    val offsetX by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "marqueeX"
    )

    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color(0xFF080C14),
        shadowElevation = 8.dp
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF0D1225), Color(0xFF080C14))
                    )
                )
                .padding(vertical = 14.dp)
        ) {
            // Neon glow underline
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                NeonBlue.copy(alpha = glowAlpha),
                                NeonPurple.copy(alpha = glowAlpha),
                                Color.Transparent
                            )
                        )
                    )
            )

            // Scrolling text
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .clipToBounds()
                    .padding(horizontal = 16.dp)
            ) {
                val containerWidthPx = constraints.maxWidth.toFloat()
                Text(
                    text = text,
                    style = TextStyle(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 3.sp,
                        brush = Brush.horizontalGradient(
                            colors = listOf(NeonBlue, NeonPurple, NeonBlue)
                        )
                    ),
                    modifier = Modifier.graphicsLayer {
                        // Move from right side to left side continuously
                        val totalTravel = containerWidthPx * 2f + size.width
                        translationX = containerWidthPx + offsetX * totalTravel
                    }
                )
            }
        }
    }
}

// ─── Platform Badge ───────────────────────────────────────────────────────────

@Composable
fun PlatformIcon(platform: String, modifier: Modifier = Modifier) {
    val (icon, color) = when (platform.lowercase()) {
        "instagram" -> Icons.Default.PhotoCamera to Color(0xFFE1306C)
        "youtube" -> Icons.Default.PlayCircle to Color(0xFFFF0000)
        "facebook" -> Icons.Default.Facebook to Color(0xFF1877F2)
        "tiktok" -> Icons.Default.MusicVideo to Color(0xFF010101)
        else -> Icons.Default.Link to Color(0xFF6366F1)
    }
    Icon(icon, contentDescription = platform, tint = color, modifier = modifier)
}

// ─── Home Screen Root ─────────────────────────────────────────────────────────

@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    uiState: MainUiState,
    onStartDownload: (url: String, fileName: String, platform: String) -> Unit
) {
    val primaryColor = parseColor(uiState.configApp.primaryColor, Color(0xFF6366F1))
    val bgStart = parseColor(uiState.configApp.bgGradientStart, DarkBg)
    val bgEnd = parseColor(uiState.configApp.bgGradientEnd, Color(0xFF111827))

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            BottomNavBar(
                selectedTab = uiState.selectedTab,
                activeDownloadCount = uiState.activeDownloads.size,
                primaryColor = primaryColor,
                onTabSelected = viewModel::setSelectedTab
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(colors = listOf(bgStart, bgEnd)))
                .padding(paddingValues)
        ) {
            when (uiState.selectedTab) {
                0 -> HomeTab(viewModel, uiState, primaryColor, onStartDownload)
                1 -> DownloadsTab(uiState, primaryColor, onCancelDownload = { viewModel.removeDownloadTask(it) })
                2 -> HistoryTab(uiState, primaryColor, viewModel)
                3 -> SettingsTab(uiState, primaryColor, viewModel)
            }
        }
    }
}

// ─── Bottom Navigation Bar ────────────────────────────────────────────────────

@Composable
fun BottomNavBar(
    selectedTab: Int,
    activeDownloadCount: Int,
    primaryColor: Color,
    onTabSelected: (Int) -> Unit
) {
    NavigationBar(
        containerColor = SurfaceDark,
        contentColor = Color.White,
        tonalElevation = 0.dp
    ) {
        val items = listOf(
            Triple(Icons.Default.Home, "Home", 0),
            Triple(Icons.Default.Download, "Downloads", 1),
            Triple(Icons.Default.Folder, "History", 2),
            Triple(Icons.Default.Settings, "Settings", 3)
        )
        items.forEach { (icon, label, index) ->
            NavigationBarItem(
                selected = selectedTab == index,
                onClick = { onTabSelected(index) },
                icon = {
                    if (index == 1 && activeDownloadCount > 0) {
                        BadgedBox(badge = { Badge { Text(activeDownloadCount.toString()) } }) {
                            Icon(icon, contentDescription = label)
                        }
                    } else {
                        Icon(icon, contentDescription = label)
                    }
                },
                label = { Text(label, fontSize = 10.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = primaryColor,
                    selectedTextColor = primaryColor,
                    unselectedIconColor = TextGray,
                    unselectedTextColor = TextGray,
                    indicatorColor = primaryColor.copy(alpha = 0.15f)
                )
            )
        }
    }
}

// ─── Tab 0: Home ──────────────────────────────────────────────────────────────

@Composable
fun HomeTab(
    viewModel: MainViewModel,
    uiState: MainUiState,
    primaryColor: Color,
    onStartDownload: (String, String, String) -> Unit
) {
    val headline = uiState.configApp.homeHeadline.ifEmpty { "Sourav Multi Downloader" }

    Column(modifier = Modifier.fillMaxSize()) {
        MarqueeHeader(text = headline)

        if (uiState.currentExtractedVideo != null) {
            // Show preview screen when video is extracted
            VideoPreviewContent(
                metadata = uiState.currentExtractedVideo,
                primaryColor = primaryColor,
                appSettings = uiState.appSettings,
                onBack = { viewModel.clearExtractedVideo() },
                onDownload = { media ->
                    val ext = media.extension?.lowercase() ?: "mp4"
                    val safeName = uiState.currentExtractedVideo.title
                        .replace("[^a-zA-Z0-9_\\-]".toRegex(), "_")
                        .take(40)
                    val fileName = "${safeName}_${media.quality ?: "HD"}.$ext"
                    val mediaUrl = media.url ?: ""
                    if (mediaUrl.isNotBlank()) {
                        onStartDownload(mediaUrl, fileName, uiState.currentExtractedVideo.platform)
                        viewModel.addDownloadTask(
                            DownloadTask(
                                fileName = fileName,
                                url = mediaUrl,
                                platform = uiState.currentExtractedVideo.platform,
                                thumbnailUrl = uiState.currentExtractedVideo.thumbnailUrl,
                                status = DownloadStatus.PENDING
                            )
                        )
                        viewModel.addToHistory(
                            DownloadHistoryItem(
                                title = uiState.currentExtractedVideo.title,
                                platform = uiState.currentExtractedVideo.platform,
                                thumbnailUrl = uiState.currentExtractedVideo.thumbnailUrl,
                                fileSizeMb = 0.0,
                                filePath = "/storage/emulated/0/Download/$fileName",
                                fileType = "video"
                            )
                        )
                        // Single atomic update: clear preview + switch to Downloads tab.
                        // Two separate calls would cause Compose to briefly flash the
                        // URL-input screen between recompositions ("forced back" effect).
                        viewModel.onDownloadStarted()
                    }
                }
            )
        } else {
            // URL input + platform selector
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Notice banner
                if (uiState.configApp.noticeBanner.isNotEmpty()) {
                    item {
                        NoticeBannerCard(text = uiState.configApp.noticeBanner, primaryColor = primaryColor)
                    }
                }

                // URL Input Card
                item {
                    UrlInputCard(
                        urlInput = uiState.downloadUrlInput,
                        isLoading = uiState.isLoading,
                        primaryColor = primaryColor,
                        onUrlChange = viewModel::onUrlInputChanged,
                        onExtract = viewModel::extractMedia
                    )
                }

                // Error message
                if (uiState.errorMessage != null) {
                    item {
                        ErrorCard(message = uiState.errorMessage, onDismiss = viewModel::clearError)
                    }
                }

                // Supported Platforms
                item { SupportedPlatformsCard(primaryColor) }

                // Tips
                item { UsageTipsCard(primaryColor) }
            }
        }
    }
}

@Composable
fun NoticeBannerCard(text: String, primaryColor: Color) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = primaryColor.copy(alpha = 0.15f)),
        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.Info, contentDescription = null, tint = primaryColor, modifier = Modifier.size(18.dp))
            Text(text, color = Color.White, fontSize = 13.sp)
        }
    }
}

@Composable
fun UrlInputCard(
    urlInput: String,
    isLoading: Boolean,
    primaryColor: Color,
    onUrlChange: (String) -> Unit,
    onExtract: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardDark),
        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.2f))
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                "Paste Video URL",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )

            OutlinedTextField(
                value = urlInput,
                onValueChange = onUrlChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Instagram / YouTube / Facebook URL…", color = TextGray, fontSize = 13.sp) },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Link, contentDescription = null, tint = TextGray) },
                trailingIcon = {
                    if (urlInput.isNotEmpty()) {
                        IconButton(onClick = { onUrlChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear", tint = TextGray)
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = primaryColor,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    cursorColor = primaryColor,
                    focusedContainerColor = Color(0xFF111827),
                    unfocusedContainerColor = Color(0xFF111827)
                ),
                shape = RoundedCornerShape(12.dp)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // Paste button
                OutlinedButton(
                    onClick = {
                        val text = clipboardManager.getText()?.text ?: ""
                        if (text.isNotEmpty()) onUrlChange(text)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.5f))
                ) {
                    Icon(Icons.Default.ContentPaste, contentDescription = null, tint = primaryColor, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Paste", color = primaryColor, fontSize = 13.sp)
                }

                // Download / Extract button
                Button(
                    onClick = onExtract,
                    modifier = Modifier.weight(1.5f),
                    enabled = !isLoading && urlInput.isNotEmpty(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = primaryColor)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Fetching…", color = Color.White, fontSize = 13.sp)
                    } else {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Fetch Video", fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun ErrorCard(message: String, onDismiss: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF7F1D1D).copy(alpha = 0.5f)),
        border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(18.dp))
                Text(message, color = Color(0xFFFCA5A5), fontSize = 13.sp)
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = Color(0xFFFCA5A5), modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun SupportedPlatformsCard(primaryColor: Color) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardDark)
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Supported Platforms", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf(
                    Triple("Instagram", Icons.Default.PhotoCamera, Color(0xFFE1306C)),
                    Triple("YouTube", Icons.Default.PlayCircle, Color(0xFFFF0000)),
                    Triple("Facebook", Icons.Default.Facebook, Color(0xFF1877F2))
                ).forEach { (name, icon, color) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = color.copy(alpha = 0.15f),
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(icon, contentDescription = name, tint = color, modifier = Modifier.size(28.dp))
                            }
                        }
                        Text(name, color = TextGray, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun UsageTipsCard(primaryColor: Color) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardDark)
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("How to Download", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            listOf(
                "1. Copy the video URL from Instagram, YouTube or Facebook",
                "2. Paste it in the field above and tap Fetch Video",
                "3. Select your preferred quality and tap Download",
                "4. Find your video in Downloads or History tab"
            ).forEach { tip ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("•", color = primaryColor, fontWeight = FontWeight.Bold)
                    Text(tip, color = TextGray, fontSize = 13.sp)
                }
            }
        }
    }
}

// ─── Video Preview Content ────────────────────────────────────────────────────

@Composable
fun VideoPreviewContent(
    metadata: VideoMetadata,
    primaryColor: Color,
    appSettings: AppSettings,
    onBack: () -> Unit,
    onDownload: (MediaItem) -> Unit
) {
    var showAllFormats by remember { mutableStateOf(appSettings.showAllFormats) }
    val context = LocalContext.current

    val displayMedias = remember(metadata, showAllFormats) {
        if (showAllFormats) metadata.allValidMedias()
        else metadata.mp4Medias()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Back button header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text("Video Preview", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Thumbnail
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CardDark)
                ) {
                    Box {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(metadata.thumbnailUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = metadata.title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentScale = ContentScale.Crop,
                            error = null,
                            placeholder = null
                        )
                        // Gradient overlay
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, Color(0xCC000000))
                                    )
                                )
                        )
                        // Platform badge
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = Color.Black.copy(alpha = 0.7f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PlatformIcon(metadata.platform, modifier = Modifier.size(14.dp))
                                Text(metadata.platform, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // Title + duration
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CardDark)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            metadata.title,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (metadata.durationSeconds > 0) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Timer, contentDescription = null, tint = TextGray, modifier = Modifier.size(14.dp))
                                Text(formatDuration(metadata.durationSeconds), color = TextGray, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // Format toggle + quality selector
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        if (showAllFormats) "All Formats (${displayMedias.size})" else "MP4 Formats (${displayMedias.size})",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Show All", color = TextGray, fontSize = 12.sp)
                        Switch(
                            checked = showAllFormats,
                            onCheckedChange = { showAllFormats = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = primaryColor
                            )
                        )
                    }
                }
            }

            if (displayMedias.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = TextGray, modifier = Modifier.size(36.dp))
                            Text("No downloadable formats found", color = TextGray, fontSize = 13.sp)
                            if (!showAllFormats) {
                                TextButton(onClick = { showAllFormats = true }) {
                                    Text("Try showing all formats", color = primaryColor)
                                }
                            }
                        }
                    }
                }
            }

            items(displayMedias) { media ->
                MediaQualityCard(
                    media = media,
                    primaryColor = primaryColor,
                    onDownload = { onDownload(media) }
                )
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
fun MediaQualityCard(media: MediaItem, primaryColor: Color, onDownload: () -> Unit) {
    val isAudio = media.isAudio()
    val ext = media.extension?.uppercase() ?: "MP4"
    val quality = media.quality ?: media.label ?: ext
    val resolution = if (media.width != null && media.height != null) "${media.width}×${media.height}" else ""

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardDark),
        border = BorderStroke(1.dp, if (isAudio) NeonPurple.copy(alpha = 0.2f) else NeonBlue.copy(alpha = 0.15f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Format icon
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isAudio) NeonPurple.copy(alpha = 0.15f) else NeonBlue.copy(alpha = 0.15f),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        if (isAudio) Icons.Default.MusicNote else Icons.Default.VideoLibrary,
                        contentDescription = null,
                        tint = if (isAudio) NeonPurple else NeonBlue,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Info
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(quality, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                if (resolution.isNotEmpty()) {
                    Text(resolution, color = TextGray, fontSize = 11.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(ext, color = if (isAudio) NeonPurple else NeonBlue, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    if (media.fps != null && media.fps > 0) {
                        Text("${media.fps}fps", color = TextGray, fontSize = 10.sp)
                    }
                }
            }

            // Download button
            Button(
                onClick = onDownload,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isAudio) NeonPurple.copy(alpha = 0.8f) else primaryColor
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("DL", fontSize = 12.sp)
            }
        }
    }
}

// ─── Tab 1: Downloads ─────────────────────────────────────────────────────────

@Composable
fun DownloadsTab(
    uiState: MainUiState,
    primaryColor: Color,
    onCancelDownload: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        MarqueeHeader(text = "Sourav Multi Downloader")

        if (uiState.activeDownloads.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Default.Download, contentDescription = null, tint = TextGray, modifier = Modifier.size(64.dp))
                    Text("No Active Downloads", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("Downloads will appear here when in progress", color = TextGray, fontSize = 13.sp, textAlign = TextAlign.Center)
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(uiState.activeDownloads, key = { it.id }) { task ->
                    DownloadTaskCard(task, primaryColor, onCancelDownload)
                }
            }
        }
    }
}

@Composable
fun DownloadTaskCard(task: DownloadTask, primaryColor: Color, onCancel: (String) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardDark)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(task.fileName, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(task.platform, color = TextGray, fontSize = 11.sp)
                }
                IconButton(onClick = { onCancel(task.id) }) {
                    Icon(Icons.Default.Close, contentDescription = "Cancel", tint = Color(0xFFEF4444), modifier = Modifier.size(20.dp))
                }
            }
            LinearProgressIndicator(
                progress = { task.progress / 100f },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = primaryColor,
                trackColor = Color.White.copy(alpha = 0.1f)
            )
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("${task.progress}%", color = primaryColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(task.status.name, color = TextGray, fontSize = 11.sp)
            }
        }
    }
}

// ─── Tab 2: History ───────────────────────────────────────────────────────────

@Composable
fun HistoryTab(
    uiState: MainUiState,
    primaryColor: Color,
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }

    val filteredHistory = remember(uiState.downloadHistory, searchQuery) {
        if (searchQuery.isEmpty()) uiState.downloadHistory
        else uiState.downloadHistory.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                    it.platform.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        MarqueeHeader(text = "Sourav Multi Downloader")

        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(12.dp))

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search history…", color = TextGray, fontSize = 13.sp) },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextGray) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = null, tint = TextGray)
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = primaryColor,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    cursorColor = primaryColor,
                    focusedContainerColor = CardDark,
                    unfocusedContainerColor = CardDark
                ),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(Modifier.height(8.dp))

            // Header row
            if (filteredHistory.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${filteredHistory.size} videos", color = TextGray, fontSize = 12.sp)
                    TextButton(onClick = { viewModel.clearAllHistory() }) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clear All", color = Color(0xFFEF4444), fontSize = 12.sp)
                    }
                }
            }

            if (filteredHistory.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Default.History, contentDescription = null, tint = TextGray, modifier = Modifier.size(64.dp))
                        Text("No Download History", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Videos you download will appear here", color = TextGray, fontSize = 13.sp)
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(filteredHistory, key = { it.id }) { item ->
                        HistoryItemCard(
                            item = item,
                            primaryColor = primaryColor,
                            onDelete = { viewModel.deleteHistoryItem(item.id) },
                            onShare = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, item.filePath)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share via"))
                            },
                            onOpen = {
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(Uri.parse(item.filePath), "video/*")
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                }
                                try { context.startActivity(intent) } catch (_: Exception) {}
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryItemCard(
    item: DownloadHistoryItem,
    primaryColor: Color,
    onDelete: () -> Unit,
    onShare: () -> Unit,
    onOpen: () -> Unit
) {
    val sdf = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardDark)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Thumbnail placeholder
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SurfaceDark,
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    PlatformIcon(item.platform, modifier = Modifier.size(24.dp))
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(item.platform, color = primaryColor, fontSize = 11.sp)
                Text(sdf.format(Date(item.dateAdded)), color = TextGray, fontSize = 10.sp)
                if (item.fileSizeMb > 0) {
                    Text("%.1f MB".format(item.fileSizeMb), color = TextGray, fontSize = 10.sp)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onOpen, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Open", tint = primaryColor, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onShare, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Share, contentDescription = "Share", tint = NeonBlue, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

// ─── Tab 3: Settings ──────────────────────────────────────────────────────────

@Composable
fun SettingsTab(
    uiState: MainUiState,
    primaryColor: Color,
    viewModel: MainViewModel
) {
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize()) {
        MarqueeHeader(text = "Sourav Multi Downloader")

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Settings", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Spacer(Modifier.height(4.dp))
                Text("Configure your download preferences", color = TextGray, fontSize = 13.sp)
            }

            // Download Settings
            item {
                SettingsSectionCard(title = "Download Settings", primaryColor = primaryColor) {
                    SettingsToggleRow(
                        icon = Icons.Default.Folder,
                        title = "Download to Public Downloads",
                        subtitle = "Save to /sdcard/Download",
                        checked = true,
                        onCheckedChange = {},
                        primaryColor = primaryColor
                    )
                    Divider(color = Color.White.copy(alpha = 0.05f))
                    SettingsToggleRow(
                        icon = Icons.Default.Notifications,
                        title = "Download Notifications",
                        subtitle = "Show progress and completion",
                        checked = uiState.appSettings.notificationsEnabled,
                        onCheckedChange = { viewModel.updateSettings(uiState.appSettings.copy(notificationsEnabled = it)) },
                        primaryColor = primaryColor
                    )
                }
            }

            // Behaviour Settings
            item {
                SettingsSectionCard(title = "Behaviour", primaryColor = primaryColor) {
                    SettingsToggleRow(
                        icon = Icons.Default.ContentPaste,
                        title = "Clipboard Detection",
                        subtitle = "Auto-detect copied video URLs",
                        checked = uiState.appSettings.clipboardDetectionEnabled,
                        onCheckedChange = { viewModel.updateSettings(uiState.appSettings.copy(clipboardDetectionEnabled = it)) },
                        primaryColor = primaryColor
                    )
                    Divider(color = Color.White.copy(alpha = 0.05f))
                    SettingsToggleRow(
                        icon = Icons.Default.VideoLibrary,
                        title = "Show All Formats by Default",
                        subtitle = "Include WEBM, audio and other formats",
                        checked = uiState.appSettings.showAllFormats,
                        onCheckedChange = { viewModel.updateSettings(uiState.appSettings.copy(showAllFormats = it)) },
                        primaryColor = primaryColor
                    )
                }
            }

            // Account
            item {
                SettingsSectionCard(title = "Account", primaryColor = primaryColor) {
                    uiState.currentUserProfile?.let { profile ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(shape = CircleShape, color = primaryColor.copy(alpha = 0.2f), modifier = Modifier.size(44.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = primaryColor, modifier = Modifier.size(24.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(profile.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(profile.role.uppercase(), color = primaryColor, fontSize = 11.sp)
                            }
                            Button(
                                onClick = { viewModel.logout() },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            ) { Text("Logout", fontSize = 12.sp) }
                        }
                    } ?: run {
                        Column(modifier = Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Not signed in", color = TextGray, fontSize = 13.sp)
                            Button(
                                onClick = { viewModel.loginAnonymously() },
                                colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Sign In Anonymously")
                            }
                        }
                    }
                }
            }

            // App Info
            item {
                SettingsSectionCard(title = "App Info", primaryColor = primaryColor) {
                    InfoRow("App Name", "Sourav Multi Downloader")
                    Divider(color = Color.White.copy(alpha = 0.05f))
                    InfoRow("Version", "2.4.0")
                    Divider(color = Color.White.copy(alpha = 0.05f))
                    InfoRow("Supported", "Instagram · YouTube · Facebook")
                    Divider(color = Color.White.copy(alpha = 0.05f))
                    InfoRow("API", "r-gengpt-api.vercel.app")
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
fun SettingsSectionCard(
    title: String,
    primaryColor: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardDark)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, color = primaryColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun SettingsToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    primaryColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = primaryColor, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 14.sp)
            Text(subtitle, color = TextGray, fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = primaryColor
            )
        )
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = TextGray, fontSize = 13.sp)
        Text(value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

// ─── Helpers ──────────────────────────────────────────────────────────────────

fun formatDuration(seconds: Int): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s)
    else "%d:%02d".format(m, s)
}
