package com.sourav.downloader.admin.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.sourav.downloader.admin.data.AdminRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class AdminUiState(
    val isLoading: Boolean = false,
    val isLoggedIn: Boolean = false,
    val adminEmail: String = "",
    val successMessage: String? = null,
    val errorMessage: String? = null,
    val userCount: Int = 0,
    val downloadCount: Int = 0,
    val activeUsers: Int = 0,
    val totalAnnouncements: Int = 0
)

class AdminViewModel(
    private val repo: AdminRepository = AdminRepository(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    init {
        // Check if already logged in
        val currentUser = auth.currentUser
        if (currentUser != null) {
            _uiState.update { it.copy(isLoggedIn = true, adminEmail = currentUser.email ?: "") }
            loadDashboardStats()
        }
    }

    // ─── Auth ─────────────────────────────────────────────────────────────────

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Email and password are required") }
            return
        }
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                auth.signInWithEmailAndPassword(email, password).await()
                val user = auth.currentUser
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isLoggedIn = true,
                        adminEmail = user?.email ?: email,
                        successMessage = "Logged in as ${user?.email}"
                    )
                }
                loadDashboardStats()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = when {
                            e.message?.contains("password") == true -> "Incorrect password"
                            e.message?.contains("user") == true -> "Admin account not found"
                            e.message?.contains("network") == true -> "Network error. Check your connection."
                            else -> "Login failed: ${e.message}"
                        }
                    )
                }
            }
        }
    }

    fun logout() {
        auth.signOut()
        _uiState.update {
            AdminUiState() // reset all state
        }
    }

    // ─── Dashboard Stats ──────────────────────────────────────────────────────

    private fun loadDashboardStats() {
        viewModelScope.launch {
            try {
                firestore.collection("users").get().addOnSuccessListener { snap ->
                    _uiState.update { it.copy(userCount = snap.size()) }
                }
                firestore.collection("announcements").get().addOnSuccessListener { snap ->
                    _uiState.update { it.copy(totalAnnouncements = snap.size()) }
                }
            } catch (_: Exception) { }
        }
    }

    // ─── Branding ─────────────────────────────────────────────────────────────

    fun saveBranding(appName: String, headline: String, subtitle: String, noticeBanner: String) {
        if (appName.isBlank()) {
            _uiState.update { it.copy(errorMessage = "App name cannot be empty") }
            return
        }
        _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
        viewModelScope.launch {
            repo.updateAppBranding(appName, headline, subtitle, "#6366F1", noticeBanner)
                .onSuccess { _uiState.update { it.copy(isLoading = false, successMessage = "✅ Branding updated successfully!") } }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }

    // ─── Maintenance ──────────────────────────────────────────────────────────

    fun toggleMaintenance(enabled: Boolean, title: String, message: String, countdownTime: String) {
        _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
        viewModelScope.launch {
            repo.updateMaintenanceMode(enabled, title, message, countdownTime)
                .onSuccess { _uiState.update { it.copy(isLoading = false, successMessage = if (enabled) "🔧 Maintenance mode ENABLED" else "✅ Maintenance mode DISABLED") } }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }

    // ─── Popup ────────────────────────────────────────────────────────────────

    fun updatePopup(active: Boolean, title: String, message: String, btnText: String, btnUrl: String) {
        _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
        viewModelScope.launch {
            repo.updatePopupNotification(active, title, message, btnText, btnUrl, true)
                .onSuccess { _uiState.update { it.copy(isLoading = false, successMessage = "✅ Popup settings saved!") } }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }

    // ─── Release ──────────────────────────────────────────────────────────────

    fun publishRelease(version: String, forceUpdate: Boolean, downloadUrl: String, notes: String) {
        if (version.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Version number is required") }
            return
        }
        _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
        viewModelScope.launch {
            repo.updateLatestRelease(version, forceUpdate, downloadUrl, notes)
                .onSuccess { _uiState.update { it.copy(isLoading = false, successMessage = "🚀 Release v$version published!") } }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }

    // ─── Broadcast ────────────────────────────────────────────────────────────

    fun sendBroadcast(title: String, message: String) {
        if (title.isBlank() || message.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Title and message are required") }
            return
        }
        _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
        viewModelScope.launch {
            repo.sendAnnouncement(title, message)
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false, successMessage = "📢 Announcement broadcast sent!", totalAnnouncements = it.totalAnnouncements + 1) }
                }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }

    // ─── Ads ──────────────────────────────────────────────────────────────────

    fun updateAds(enabled: Boolean, bannerId: String, interstitialId: String, rewardedId: String) {
        _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
        viewModelScope.launch {
            repo.updateAdsSettings(enabled, bannerId, interstitialId, rewardedId)
                .onSuccess { _uiState.update { it.copy(isLoading = false, successMessage = "✅ Ads settings saved!") } }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }

    // ─── User Management ──────────────────────────────────────────────────────

    fun banUser(uid: String, reason: String) {
        if (uid.isBlank()) {
            _uiState.update { it.copy(errorMessage = "User UID is required") }
            return
        }
        _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
        viewModelScope.launch {
            repo.updateUserStatus(uid, "banned", reason)
                .onSuccess { _uiState.update { it.copy(isLoading = false, successMessage = "🚫 User $uid banned.") } }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }

    fun unbanUser(uid: String) {
        if (uid.isBlank()) {
            _uiState.update { it.copy(errorMessage = "User UID is required") }
            return
        }
        _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
        viewModelScope.launch {
            repo.updateUserStatus(uid, "active", "")
                .onSuccess { _uiState.update { it.copy(isLoading = false, successMessage = "✅ User $uid unbanned.") } }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }

    // ─── Messages ─────────────────────────────────────────────────────────────

    fun clearMessages() {
        _uiState.update { it.copy(successMessage = null, errorMessage = null) }
    }
}
