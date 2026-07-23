package com.sourav.downloader.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.sourav.downloader.data.model.*
import com.sourav.downloader.data.repository.RemoteConfigRepository
import com.sourav.downloader.data.repository.VideoRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class MainUiState(
    val isLoading: Boolean = false,
    val configApp: ConfigApp = ConfigApp(),
    val maintenanceStatus: MaintenanceStatus = MaintenanceStatus(),
    val popupCurrent: PopupCurrent = PopupCurrent(),
    val updateLatest: UpdateLatest = UpdateLatest(),
    val adsSettings: AdsSettings = AdsSettings(),
    val currentUserProfile: UserProfile? = null,
    val currentExtractedVideo: VideoMetadata? = null,
    val downloadUrlInput: String = "",
    val detectedClipboardUrl: String? = null,
    val selectedTab: Int = 0,
    val searchQuery: String = "",
    val activeDownloads: List<DownloadTask> = emptyList(),
    val downloadHistory: List<DownloadHistoryItem> = emptyList(),
    val localFiles: List<LocalFileItem> = emptyList(),
    val appSettings: AppSettings = AppSettings(),
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class MainViewModel(
    private val remoteRepo: RemoteConfigRepository = RemoteConfigRepository(),
    private val videoRepo: VideoRepository = VideoRepository(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var profileJob: Job? = null

    init {
        observeFirebaseRemoteConfigs()
        loadSampleHistory()
        observeAuthState()
    }

    // ─── Firebase Observers ───────────────────────────────────────────────────

    private fun observeFirebaseRemoteConfigs() {
        viewModelScope.launch {
            remoteRepo.observeConfigApp().catch { /* ignore, use defaults */ }.collect { config ->
                _uiState.update { it.copy(configApp = config) }
            }
        }
        viewModelScope.launch {
            remoteRepo.observeMaintenanceStatus().catch { }.collect { status ->
                _uiState.update { it.copy(maintenanceStatus = status) }
            }
        }
        viewModelScope.launch {
            remoteRepo.observePopupCurrent().catch { }.collect { popup ->
                _uiState.update { it.copy(popupCurrent = popup) }
            }
        }
        viewModelScope.launch {
            remoteRepo.observeUpdateLatest().catch { }.collect { update ->
                _uiState.update { it.copy(updateLatest = update) }
            }
        }
        viewModelScope.launch {
            remoteRepo.observeAdsSettings().catch { }.collect { ads ->
                _uiState.update { it.copy(adsSettings = ads) }
            }
        }
    }

    private fun observeAuthState() {
        auth.addAuthStateListener { firebaseAuth ->
            val uid = firebaseAuth.currentUser?.uid
            profileJob?.cancel()
            if (uid != null) {
                profileJob = viewModelScope.launch {
                    remoteRepo.observeUserProfile(uid).catch { }.collect { profile ->
                        _uiState.update { it.copy(currentUserProfile = profile) }
                    }
                }
            } else {
                _uiState.update { it.copy(currentUserProfile = null) }
            }
        }
    }

    // ─── URL Input & Extraction ───────────────────────────────────────────────

    fun onUrlInputChanged(url: String) {
        _uiState.update { it.copy(downloadUrlInput = url, errorMessage = null) }
    }

    fun extractMedia() {
        val url = _uiState.value.downloadUrlInput.trim()
        if (url.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Please enter a video URL") }
            return
        }
        if (!videoRepo.isSupportedUrl(url)) {
            _uiState.update { it.copy(errorMessage = "Only Instagram, YouTube and Facebook URLs are supported") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, currentExtractedVideo = null) }
            videoRepo.fetchVideoMetadata(url)
                .onSuccess { metadata ->
                    _uiState.update { it.copy(isLoading = false, currentExtractedVideo = metadata) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = err.message ?: "Failed to fetch video") }
                }
        }
    }

    fun clearExtractedVideo() {
        _uiState.update { it.copy(currentExtractedVideo = null, downloadUrlInput = "", errorMessage = null) }
    }

    /**
     * Called when the user taps Download.
     * Clears the preview AND switches to the Downloads tab in a single atomic
     * state update so Compose never recomposes to the URL-input screen in between.
     */
    fun onDownloadStarted() {
        _uiState.update {
            it.copy(
                currentExtractedVideo = null,
                downloadUrlInput = "",
                errorMessage = null,
                selectedTab = 1
            )
        }
    }

    // ─── Clipboard Detection ──────────────────────────────────────────────────

    fun onClipboardUrlDetected(url: String) {
        val current = _uiState.value.detectedClipboardUrl
        val lastInput = _uiState.value.downloadUrlInput
        // Only show notification if it's a new URL not already in the input field
        if (url != current && url != lastInput && videoRepo.isSupportedUrl(url)) {
            _uiState.update { it.copy(detectedClipboardUrl = url) }
        }
    }

    fun acceptClipboardUrl() {
        val url = _uiState.value.detectedClipboardUrl ?: return
        _uiState.update { it.copy(downloadUrlInput = url, detectedClipboardUrl = null) }
        extractMedia()
    }

    fun dismissClipboardUrl() {
        _uiState.update { it.copy(detectedClipboardUrl = null) }
    }

    // ─── Navigation ───────────────────────────────────────────────────────────

    fun setSelectedTab(tab: Int) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    // ─── Search ───────────────────────────────────────────────────────────────

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    // ─── Download Management ──────────────────────────────────────────────────

    fun addDownloadTask(task: DownloadTask) {
        _uiState.update { state ->
            state.copy(activeDownloads = state.activeDownloads + task)
        }
    }

    fun updateDownloadTask(id: String, progress: Int, status: DownloadStatus) {
        _uiState.update { state ->
            state.copy(activeDownloads = state.activeDownloads.map {
                if (it.id == id) it.copy(progress = progress, status = status) else it
            })
        }
    }

    fun removeDownloadTask(id: String) {
        _uiState.update { state ->
            state.copy(activeDownloads = state.activeDownloads.filter { it.id != id })
        }
    }

    // ─── History ─────────────────────────────────────────────────────────────

    fun addToHistory(item: DownloadHistoryItem) {
        _uiState.update { state ->
            state.copy(downloadHistory = listOf(item) + state.downloadHistory)
        }
    }

    fun deleteHistoryItem(id: String) {
        _uiState.update { state ->
            state.copy(downloadHistory = state.downloadHistory.filter { it.id != id })
        }
    }

    fun clearAllHistory() {
        _uiState.update { it.copy(downloadHistory = emptyList()) }
    }

    fun deleteLocalFile(path: String) {
        _uiState.update { state ->
            state.copy(localFiles = state.localFiles.filter { it.path != path })
        }
    }

    // ─── Settings ─────────────────────────────────────────────────────────────

    fun updateSettings(newSettings: AppSettings) {
        _uiState.update { it.copy(appSettings = newSettings) }
    }

    // ─── Auth ─────────────────────────────────────────────────────────────────

    fun loginAnonymously() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val result = auth.signInAnonymously().await()
                val uid = result.user?.uid ?: return@launch
                val profile = UserProfile(
                    uid = uid,
                    name = "Guest User",
                    email = "guest@souravdownloader.app",
                    role = "user",
                    status = "active",
                    joinDate = System.currentTimeMillis(),
                    lastLogin = System.currentTimeMillis()
                )
                // Save to Firestore
                firestore.collection("users").document(uid).set(profile)
                _uiState.update { it.copy(isLoading = false, currentUserProfile = profile) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Login failed: ${e.message}") }
            }
        }
    }

    fun logout() {
        auth.signOut()
        _uiState.update { it.copy(currentUserProfile = null) }
    }

    // ─── Messages ─────────────────────────────────────────────────────────────

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun showError(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    fun clearSuccess() {
        _uiState.update { it.copy(successMessage = null) }
    }

    // ─── Sample Data (first launch) ───────────────────────────────────────────

    private fun loadSampleHistory() {
        _uiState.update {
            it.copy(
                downloadHistory = listOf(
                    DownloadHistoryItem(
                        id = "h1",
                        title = "Instagram Reel – Sunset Waves",
                        platform = "Instagram",
                        thumbnailUrl = "",
                        dateAdded = System.currentTimeMillis() - 86_400_000L,
                        fileSizeMb = 14.2,
                        filePath = "/storage/emulated/0/Download/insta_sunset.mp4",
                        fileType = "video"
                    ),
                    DownloadHistoryItem(
                        id = "h2",
                        title = "YouTube Short – Tech Tutorial 1080p",
                        platform = "YouTube",
                        thumbnailUrl = "",
                        dateAdded = System.currentTimeMillis() - 172_800_000L,
                        fileSizeMb = 28.5,
                        filePath = "/storage/emulated/0/Download/yt_tech.mp4",
                        fileType = "video"
                    )
                ),
                localFiles = listOf(
                    LocalFileItem("insta_sunset.mp4", "/storage/emulated/0/Download/insta_sunset.mp4",
                        14_889_728L, "video", System.currentTimeMillis() - 86_400_000L, "mp4"),
                    LocalFileItem("yt_tech.mp4", "/storage/emulated/0/Download/yt_tech.mp4",
                        29_884_416L, "video", System.currentTimeMillis() - 172_800_000L, "mp4")
                )
            )
        }
    }
}
