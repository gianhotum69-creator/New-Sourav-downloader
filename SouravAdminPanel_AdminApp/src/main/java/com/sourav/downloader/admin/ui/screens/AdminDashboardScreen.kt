@file:OptIn(ExperimentalMaterial3Api::class)

package com.sourav.downloader.admin.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import com.sourav.downloader.admin.ui.viewmodel.AdminViewModel

private val AdminBg = Color(0xFF060A14)
private val AdminSurface = Color(0xFF0F172A)
private val AdminCard = Color(0xFF1E293B)
private val AdminPrimary = Color(0xFF818CF8)
private val AdminGreen = Color(0xFF10B981)
private val AdminAmber = Color(0xFFF59E0B)
private val AdminRed = Color(0xFFEF4444)
private val AdminTextGray = Color(0xFF9CA3AF)

// Tabs
private val dashTabs = listOf(
    Pair(Icons.Default.Dashboard, "Dashboard"),
    Pair(Icons.Default.Palette, "Branding"),
    Pair(Icons.Default.Build, "Maintenance"),
    Pair(Icons.Default.Campaign, "Popup"),
    Pair(Icons.Default.SystemUpdate, "Release"),
    Pair(Icons.Default.NotificationsActive, "Broadcast"),
    Pair(Icons.Default.People, "Users"),
    Pair(Icons.Default.MonetizationOn, "Ads")
)

@Composable
fun AdminDashboardScreen(
    viewModel: AdminViewModel,
    onLogout: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var activeTab by remember { mutableIntStateOf(0) }

    // Auto-clear messages after 3 seconds
    LaunchedEffect(uiState.successMessage, uiState.errorMessage) {
        if (uiState.successMessage != null || uiState.errorMessage != null) {
            kotlinx.coroutines.delay(4000)
            viewModel.clearMessages()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AdminBg)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top App Bar
            AdminTopBar(
                email = uiState.adminEmail,
                onLogout = onLogout
            )

            // Feedback Banner
            AdminFeedbackBanner(
                success = uiState.successMessage,
                error = uiState.errorMessage
            )

            // Horizontal Tab Scroll
            ScrollableTabRow(
                selectedTabIndex = activeTab,
                containerColor = AdminSurface,
                contentColor = AdminPrimary,
                edgePadding = 8.dp,
                indicator = { tabPositions ->
                    if (activeTab < tabPositions.size) {
                        with(TabRowDefaults) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[activeTab]),
                                color = AdminPrimary
                            )
                        }
                    }
                }
            ) {
                dashTabs.forEachIndexed { index, (icon, label) ->
                    Tab(
                        selected = activeTab == index,
                        onClick = { activeTab = index },
                        selectedContentColor = AdminPrimary,
                        unselectedContentColor = AdminTextGray
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(icon, contentDescription = label, modifier = Modifier.size(16.dp))
                            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            // Content Area
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                when (activeTab) {
                    0 -> DashboardOverviewTab(uiState = uiState)
                    1 -> BrandingTab(viewModel = viewModel, isLoading = uiState.isLoading)
                    2 -> MaintenanceTab(viewModel = viewModel, isLoading = uiState.isLoading)
                    3 -> PopupTab(viewModel = viewModel, isLoading = uiState.isLoading)
                    4 -> ReleaseTab(viewModel = viewModel, isLoading = uiState.isLoading)
                    5 -> BroadcastTab(viewModel = viewModel, isLoading = uiState.isLoading)
                    6 -> UsersTab(viewModel = viewModel, isLoading = uiState.isLoading)
                    7 -> AdsTab(viewModel = viewModel, isLoading = uiState.isLoading)
                }
            }
        }
    }
}

// ─── Top Bar ──────────────────────────────────────────────────────────────────

@Composable
fun AdminTopBar(email: String, onLogout: () -> Unit) {
    Surface(color = AdminSurface, shadowElevation = 4.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = AdminPrimary, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Sourav Admin Panel", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 16.sp)
                Text(email, color = AdminTextGray, fontSize = 11.sp)
            }
            IconButton(onClick = onLogout) {
                Icon(Icons.Default.Logout, contentDescription = "Logout", tint = AdminRed, modifier = Modifier.size(22.dp))
            }
        }
    }
}

// ─── Feedback Banner ──────────────────────────────────────────────────────────

@Composable
fun AdminFeedbackBanner(success: String?, error: String?) {
    success?.let {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = AdminGreen.copy(alpha = 0.15f)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = AdminGreen, modifier = Modifier.size(16.dp))
                Text(it, color = Color(0xFF34D399), fontSize = 13.sp)
            }
        }
    }
    error?.let {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = AdminRed.copy(alpha = 0.12f)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Error, contentDescription = null, tint = AdminRed, modifier = Modifier.size(16.dp))
                Text(it, color = Color(0xFFFCA5A5), fontSize = 13.sp)
            }
        }
    }
}

// ─── Tab 0: Dashboard Overview ────────────────────────────────────────────────

@Composable
fun DashboardOverviewTab(uiState: com.sourav.downloader.admin.ui.viewmodel.AdminUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Dashboard Overview", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Text("Logged in as ${uiState.adminEmail}", color = AdminTextGray, fontSize = 12.sp)

        // Stats Grid
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Total Users", uiState.userCount.toString(), Icons.Default.People, AdminPrimary, Modifier.weight(1f))
            StatCard("Announcements", uiState.totalAnnouncements.toString(), Icons.Default.Campaign, AdminGreen, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Firebase", "Connected", Icons.Default.Cloud, AdminAmber, Modifier.weight(1f))
            StatCard("Firestore", "Active", Icons.Default.Storage, Color(0xFF06B6D4), Modifier.weight(1f))
        }

        Spacer(Modifier.height(8.dp))

        AdminSectionCard("Firebase Collections") {
            listOf(
                "config/app" to "App branding & settings",
                "maintenance/status" to "Maintenance mode toggle",
                "popup/current" to "Active popup notification",
                "update/latest" to "Release version info",
                "ads/settings" to "Ad network settings",
                "users/{uid}" to "User profiles",
                "announcements" to "Broadcast messages",
                "admin_logs" to "Audit log trail"
            ).forEach { (path, desc) ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = AdminPrimary.copy(alpha = 0.15f)
                    ) {
                        Text(path, color = AdminPrimary, fontSize = 10.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                    Text(desc, color = AdminTextGray, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
fun StatCard(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AdminCard)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
            Text(value, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
            Text(label, color = AdminTextGray, fontSize = 11.sp)
        }
    }
}

// ─── Tab 1: Branding ──────────────────────────────────────────────────────────

@Composable
fun BrandingTab(viewModel: AdminViewModel, isLoading: Boolean) {
    var appName by remember { mutableStateOf("Sourav Multi Downloader") }
    var headline by remember { mutableStateOf("Sourav Multi Downloader") }
    var subtitle by remember { mutableStateOf("Download High Quality Videos from Social Media") }
    var noticeBanner by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        AdminSectionCard("App Branding (config/app)") {
            AdminField("App Name", appName, { appName = it })
            AdminField("Home Headline (Marquee)", headline, { headline = it })
            AdminField("Subtitle", subtitle, { subtitle = it })
            AdminField("Notice Banner (leave empty to hide)", noticeBanner, { noticeBanner = it })
            Spacer(Modifier.height(4.dp))
            AdminPrimaryButton(
                text = "Save Branding to Firestore",
                icon = Icons.Default.Save,
                isLoading = isLoading
            ) {
                viewModel.saveBranding(appName, headline, subtitle, noticeBanner)
            }
        }
    }
}

// ─── Tab 2: Maintenance ───────────────────────────────────────────────────────

@Composable
fun MaintenanceTab(viewModel: AdminViewModel, isLoading: Boolean) {
    var isMaintenance by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("Under Scheduled Maintenance") }
    var message by remember { mutableStateOf("We are performing system upgrades. Please wait.") }
    var countdownTime by remember { mutableStateOf("2026-08-01 12:00:00") }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        AdminSectionCard("Maintenance Mode (maintenance/status)") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Enable Maintenance Mode", color = Color.White, fontSize = 14.sp)
                    Text("Blocks all users from using the app", color = AdminTextGray, fontSize = 11.sp)
                }
                Switch(
                    checked = isMaintenance,
                    onCheckedChange = { isMaintenance = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = AdminRed
                    )
                )
            }

            if (isMaintenance) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = AdminRed.copy(alpha = 0.1f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = AdminRed, modifier = Modifier.size(16.dp))
                        Text("WARNING: This will block ALL users from using the app", color = Color(0xFFFCA5A5), fontSize = 12.sp)
                    }
                }
            }

            AdminField("Maintenance Title", title, { title = it })
            AdminField("Maintenance Message", message, { message = it }, multiline = true)
            AdminField("Countdown Time (yyyy-MM-dd HH:mm:ss)", countdownTime, { countdownTime = it })

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { isMaintenance = false; viewModel.toggleMaintenance(false, title, message, countdownTime) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AdminGreen)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = AdminGreen, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Disable", color = AdminGreen, fontSize = 13.sp)
                }
                Button(
                    onClick = { viewModel.toggleMaintenance(isMaintenance, title, message, countdownTime) },
                    modifier = Modifier.weight(1f),
                    enabled = !isLoading,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (isMaintenance) AdminRed else AdminPrimary)
                ) {
                    if (isLoading) CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                    else Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Save", fontSize = 13.sp)
                }
            }
        }
    }
}

// ─── Tab 3: Popup ─────────────────────────────────────────────────────────────

@Composable
fun PopupTab(viewModel: AdminViewModel, isLoading: Boolean) {
    var isActive by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("Special Announcement") }
    var message by remember { mutableStateOf("Check out our latest features!") }
    var btnText by remember { mutableStateOf("Learn More") }
    var btnUrl by remember { mutableStateOf("https://github.com") }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        AdminSectionCard("Popup Notification (popup/current)") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Popup Active", color = Color.White, fontSize = 14.sp)
                    Text("Shows a popup to all users on app open", color = AdminTextGray, fontSize = 11.sp)
                }
                Switch(
                    checked = isActive,
                    onCheckedChange = { isActive = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AdminGreen)
                )
            }
            AdminField("Popup Title", title, { title = it })
            AdminField("Popup Message", message, { message = it }, multiline = true)
            AdminField("Button Text", btnText, { btnText = it })
            AdminField("Button URL", btnUrl, { btnUrl = it })
            Spacer(Modifier.height(4.dp))
            AdminPrimaryButton("Save Popup Settings", Icons.Default.Campaign, isLoading) {
                viewModel.updatePopup(isActive, title, message, btnText, btnUrl)
            }
        }
    }
}

// ─── Tab 4: Release ───────────────────────────────────────────────────────────

@Composable
fun ReleaseTab(viewModel: AdminViewModel, isLoading: Boolean) {
    var latestVersion by remember { mutableStateOf("2.4.0") }
    var forceUpdate by remember { mutableStateOf(false) }
    var apkUrl by remember { mutableStateOf("") }
    var whatsNew by remember { mutableStateOf("Bug fixes and performance improvements") }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        AdminSectionCard("Release Manager (update/latest)") {
            AdminField("Latest Version (e.g. 2.4.0)", latestVersion, { latestVersion = it })
            AdminField("APK Download URL", apkUrl, { apkUrl = it })
            AdminField("What's New", whatsNew, { whatsNew = it }, multiline = true)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Force Update", color = Color.White, fontSize = 14.sp)
                    Text("Users MUST update before continuing", color = AdminTextGray, fontSize = 11.sp)
                }
                Switch(
                    checked = forceUpdate,
                    onCheckedChange = { forceUpdate = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AdminRed)
                )
            }

            if (forceUpdate) {
                Surface(shape = RoundedCornerShape(8.dp), color = AdminAmber.copy(alpha = 0.1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = AdminAmber, modifier = Modifier.size(16.dp))
                        Text("Force update will block users on older versions", color = Color(0xFFFCD34D), fontSize = 12.sp)
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            AdminPrimaryButton("Publish Release", Icons.Default.Publish, isLoading) {
                viewModel.publishRelease(latestVersion, forceUpdate, apkUrl, whatsNew)
            }
        }
    }
}

// ─── Tab 5: Broadcast ─────────────────────────────────────────────────────────

@Composable
fun BroadcastTab(viewModel: AdminViewModel, isLoading: Boolean) {
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        AdminSectionCard("Broadcast Announcement (announcements)") {
            Text("Send a message to all users. Messages are stored in Firestore and can be read by the user app.", color = AdminTextGray, fontSize = 12.sp)
            Spacer(Modifier.height(4.dp))
            AdminField("Announcement Title", title, { title = it })
            AdminField("Message Body", message, { message = it }, multiline = true)
            Spacer(Modifier.height(4.dp))
            AdminPrimaryButton("📢 Send Broadcast", Icons.Default.Send, isLoading) {
                viewModel.sendBroadcast(title, message)
                title = ""
                message = ""
            }
        }
    }
}

// ─── Tab 6: Users ─────────────────────────────────────────────────────────────

@Composable
fun UsersTab(viewModel: AdminViewModel, isLoading: Boolean) {
    var uid by remember { mutableStateOf("") }
    var banReason by remember { mutableStateOf("Violation of terms") }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        AdminSectionCard("User Management (users/{uid})") {
            Text("Ban or unban users by their Firebase UID.", color = AdminTextGray, fontSize = 12.sp)
            Spacer(Modifier.height(4.dp))
            AdminField("Firebase User UID", uid, { uid = it })
            AdminField("Ban Reason (optional)", banReason, { banReason = it })
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { viewModel.unbanUser(uid) },
                    modifier = Modifier.weight(1f),
                    enabled = !isLoading && uid.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AdminGreen)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = AdminGreen, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Unban", color = AdminGreen, fontSize = 13.sp)
                }
                Button(
                    onClick = { viewModel.banUser(uid, banReason) },
                    modifier = Modifier.weight(1f),
                    enabled = !isLoading && uid.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AdminRed)
                ) {
                    if (isLoading) CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                    else Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Ban User", fontSize = 13.sp)
                }
            }
        }

        AdminSectionCard("User Roles") {
            listOf(
                "user" to "Standard user — can download videos",
                "premium" to "Premium user — higher quality / no ads",
                "banned" to "Banned user — blocked from all features"
            ).forEach { (role, desc) ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = RoundedCornerShape(6.dp), color = when (role) { "premium" -> AdminGreen.copy(0.15f); "banned" -> AdminRed.copy(0.15f); else -> AdminPrimary.copy(0.15f) }) {
                        Text(role, color = when (role) { "premium" -> AdminGreen; "banned" -> AdminRed; else -> AdminPrimary }, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                    Text(desc, color = AdminTextGray, fontSize = 12.sp)
                }
            }
        }
    }
}

// ─── Tab 7: Ads ───────────────────────────────────────────────────────────────

@Composable
fun AdsTab(viewModel: AdminViewModel, isLoading: Boolean) {
    var enableAds by remember { mutableStateOf(true) }
    var bannerId by remember { mutableStateOf("ca-app-pub-3940256099942544/6300978111") }
    var interstitialId by remember { mutableStateOf("ca-app-pub-3940256099942544/1033173712") }
    var rewardedId by remember { mutableStateOf("ca-app-pub-3940256099942544/5224354917") }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        AdminSectionCard("Ad Monetization Settings (ads/settings)") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Enable Ads", color = Color.White, fontSize = 14.sp)
                    Text("Master switch for all ad units", color = AdminTextGray, fontSize = 11.sp)
                }
                Switch(
                    checked = enableAds,
                    onCheckedChange = { enableAds = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AdminGreen)
                )
            }
            AdminField("Banner Ad Unit ID", bannerId, { bannerId = it })
            AdminField("Interstitial Ad Unit ID", interstitialId, { interstitialId = it })
            AdminField("Rewarded Ad Unit ID", rewardedId, { rewardedId = it })
            Spacer(Modifier.height(4.dp))
            AdminPrimaryButton("Save Ads Settings", Icons.Default.MonetizationOn, isLoading) {
                viewModel.updateAds(enableAds, bannerId, interstitialId, rewardedId)
            }
        }
    }
}

// ─── Reusable Admin Components ────────────────────────────────────────────────

@Composable
fun AdminSectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = AdminCard),
        border = BorderStroke(1.dp, AdminPrimary.copy(alpha = 0.15f))
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, color = AdminPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Divider(color = Color.White.copy(alpha = 0.07f))
            content()
        }
    }
}

@Composable
fun AdminField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    multiline: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 12.sp) },
        modifier = Modifier.fillMaxWidth(),
        minLines = if (multiline) 3 else 1,
        maxLines = if (multiline) 6 else 1,
        singleLine = !multiline,
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = AdminPrimary,
            unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
            focusedLabelColor = AdminPrimary,
            unfocusedLabelColor = AdminTextGray,
            cursorColor = AdminPrimary,
            focusedContainerColor = AdminSurface,
            unfocusedContainerColor = AdminSurface
        )
    )
}

@Composable
fun AdminPrimaryButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isLoading: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        enabled = !isLoading,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = AdminPrimary)
    ) {
        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
            Text("Saving…", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        } else {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
    }
}
