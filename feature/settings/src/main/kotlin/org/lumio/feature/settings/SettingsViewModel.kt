package org.lumio.feature.settings

import android.content.Context
import androidx.activity.result.IntentSenderRequest
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.storage.StorageAuditResult
import org.lumio.core.platform.storage.DeletionResult
import org.lumio.core.platform.storage.FileDeletionHelper
import org.lumio.data.datastore.model.DecoderPriority
import org.lumio.data.datastore.model.ThemeConfig
import org.lumio.data.datastore.model.UserPreferences
import org.lumio.data.repository.MediaRepository
import org.lumio.data.repository.UserDataRepository
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userDataRepository: UserDataRepository,
    private val mediaRepository: MediaRepository,
) : ViewModel() {

    val userPreferences: StateFlow<UserPreferences> = userDataRepository.userPreferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserPreferences(),
    )

    val trashItems: StateFlow<List<MediaItem>> = mediaRepository.getTrashItems().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val trashItemsWithTimestamps: StateFlow<List<Pair<MediaItem, Long>>> = mediaRepository.getTrashItemsWithTimestamps().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val vaultItems: StateFlow<List<MediaItem>> = mediaRepository.getVaultItems().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    private val _storageAudit = MutableStateFlow<StorageAuditResult?>(null)
    val storageAudit: StateFlow<StorageAuditResult?> = _storageAudit.asStateFlow()

    private val _isAuditing = MutableStateFlow(false)
    val isAuditing: StateFlow<Boolean> = _isAuditing.asStateFlow()

    private val _isRescanning = MutableStateFlow(false)
    val isRescanning: StateFlow<Boolean> = _isRescanning.asStateFlow()

    private val _actionFeedback = MutableStateFlow<String?>(null)
    val actionFeedback: StateFlow<String?> = _actionFeedback.asStateFlow()

    fun dismissFeedback() {
        _actionFeedback.value = null
    }

    fun setTheme(theme: ThemeConfig) {
        viewModelScope.launch {
            userDataRepository.setTheme(theme)
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            userDataRepository.setDynamicColor(enabled)
        }
    }

    fun setDecoderPriority(priority: DecoderPriority) {
        viewModelScope.launch {
            userDataRepository.setDecoderPriority(priority)
        }
    }

    fun setDebugOverlayEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userDataRepository.setDebugOverlayEnabled(enabled)
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        viewModelScope.launch {
            userDataRepository.setPlaybackSpeed(speed)
        }
    }

    fun setDefaultAspectRatio(aspectRatio: String) {
        viewModelScope.launch {
            userDataRepository.setDefaultAspectRatio(aspectRatio)
        }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        viewModelScope.launch {
            userDataRepository.setSleepTimerMinutes(minutes)
        }
    }

    fun setDoubleTapSeekSeconds(seconds: Int) {
        viewModelScope.launch {
            userDataRepository.setDoubleTapSeekSeconds(seconds)
        }
    }

    fun setEdgeGesturesEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userDataRepository.setEdgeGesturesEnabled(enabled)
        }
    }

    fun setBrightnessGestureEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userDataRepository.setBrightnessGestureEnabled(enabled)
        }
    }

    fun setVolumeGestureEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userDataRepository.setVolumeGestureEnabled(enabled)
        }
    }

    fun setSeekGestureEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userDataRepository.setSeekGestureEnabled(enabled)
        }
    }

    fun setSubtitleFontSize(sizeSp: Int) {
        viewModelScope.launch {
            userDataRepository.setSubtitleFontSize(sizeSp)
        }
    }

    fun setSubtitleEncoding(encoding: String) {
        viewModelScope.launch {
            userDataRepository.setSubtitleEncoding(encoding)
        }
    }

    fun setVolumeBoostLimit(limit: Int) {
        viewModelScope.launch {
            userDataRepository.setVolumeBoostLimit(limit)
        }
    }

    fun setDefaultAudioDelayMs(delayMs: Long) {
        viewModelScope.launch {
            userDataRepository.setDefaultAudioDelayMs(delayMs)
        }
    }

    fun setAudioNormalization(enabled: Boolean) {
        viewModelScope.launch {
            userDataRepository.setAudioNormalization(enabled)
        }
    }

    fun setViewMode(viewMode: String) {
        viewModelScope.launch {
            userDataRepository.setViewMode(viewMode)
        }
    }

    fun setWatchHistoryEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userDataRepository.setWatchHistoryEnabled(enabled)
        }
    }

    fun clearWatchHistory() {
        viewModelScope.launch {
            mediaRepository.clearWatchHistory()
            _actionFeedback.value = "Watch history cleared"
        }
    }

    fun rescanMedia() {
        viewModelScope.launch {
            _isRescanning.value = true
            try {
                mediaRepository.rescanMedia()
                _actionFeedback.value = "Media library scan completed"
            } catch (e: Exception) {
                _actionFeedback.value = "Failed to rescan: ${e.message}"
            } finally {
                _isRescanning.value = false
            }
        }
    }

    fun restoreFromTrash(item: MediaItem) {
        viewModelScope.launch {
            mediaRepository.restoreFromTrash(item.id)
            _actionFeedback.value = "Restored '${item.title}' to library"
        }
    }

    fun restoreMultipleFromTrash(items: List<MediaItem>, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            mediaRepository.restoreItemsFromTrash(items.map { it.id })
            _actionFeedback.value = if (items.size == 1) "Restored '${items.first().title}'" else "Restored ${items.size} items"
            onComplete()
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            mediaRepository.emptyTrash()
            _actionFeedback.value = "Trash emptied permanently"
        }
    }

    fun deletePermanentlyFromTrash(
        item: MediaItem,
        context: Context,
        onConsentRequired: (IntentSenderRequest) -> Unit,
        onComplete: () -> Unit = {},
    ) {
        deleteMultiplePermanentlyFromTrash(
            items = listOf(item),
            context = context,
            onConsentRequired = onConsentRequired,
            onComplete = onComplete,
        )
    }

    fun deleteMultiplePermanentlyFromTrash(
        items: List<MediaItem>,
        context: Context,
        onConsentRequired: (IntentSenderRequest) -> Unit,
        onComplete: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val pairs = items.map { it.uri to it.path }
            when (val res = FileDeletionHelper.deleteMultipleMediaItems(context, pairs)) {
                is DeletionResult.Success -> {
                    mediaRepository.deleteMediaItems(items.map { it.id })
                    _actionFeedback.value = if (items.size == 1) "Permanently deleted '${items.first().title}'" else "Permanently deleted ${items.size} items"
                    onComplete()
                }
                is DeletionResult.RequiresConsent -> {
                    onConsentRequired(res.intentSenderRequest)
                }
                is DeletionResult.Error -> {
                    mediaRepository.deleteMediaItems(items.map { it.id })
                    _actionFeedback.value = if (items.size == 1) "Permanently deleted '${items.first().title}'" else "Permanently deleted ${items.size} items"
                    onComplete()
                }
            }
        }
    }

    fun onConsentDeleteTrashSuccess(itemId: String) {
        onConsentDeleteMultipleTrashSuccess(listOf(itemId))
    }

    fun onConsentDeleteMultipleTrashSuccess(itemIds: List<String>) {
        viewModelScope.launch {
            mediaRepository.deleteMediaItems(itemIds)
            _actionFeedback.value = if (itemIds.size == 1) "Permanently deleted item from trash" else "Permanently deleted ${itemIds.size} items from trash"
        }
    }

    fun restoreFromVault(item: MediaItem) {
        viewModelScope.launch {
            mediaRepository.restoreFromVault(item.id)
            _actionFeedback.value = "Restored '${item.title}' from Private Vault"
        }
    }

    fun restoreMultipleFromVault(items: List<MediaItem>, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            if (items.isEmpty()) return@launch
            mediaRepository.restoreItemsFromVault(items.map { it.id })
            _actionFeedback.value = if (items.size == 1) "Restored '${items.first().title}' from Private Vault" else "Restored ${items.size} items from Private Vault"
            onComplete()
        }
    }

    fun deletePermanentlyFromVault(item: MediaItem, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            mediaRepository.deletePermanentlyFromVault(item.id)
            _actionFeedback.value = "Permanently deleted '${item.title}' from Vault"
            onComplete()
        }
    }

    fun deleteMultiplePermanentlyFromVault(items: List<MediaItem>, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            if (items.isEmpty()) return@launch
            mediaRepository.deleteMultiplePermanentlyFromVault(items.map { it.id })
            _actionFeedback.value = if (items.size == 1) "Permanently deleted '${items.first().title}' from Vault" else "Permanently deleted ${items.size} items from Vault"
            onComplete()
        }
    }

    fun auditStorage() {
        viewModelScope.launch {
            _isAuditing.value = true
            try {
                val result = mediaRepository.auditStorage()
                _storageAudit.value = result
            } catch (e: Exception) {
                _actionFeedback.value = "Storage audit failed: ${e.message}"
            } finally {
                _isAuditing.value = false
            }
        }
    }

    fun cleanGhosts() {
        viewModelScope.launch {
            try {
                mediaRepository.cleanGhosts()
                val updated = mediaRepository.auditStorage()
                _storageAudit.value = updated
                _actionFeedback.value = "Removed 0-byte & ghost entries"
            } catch (e: Exception) {
                _actionFeedback.value = "Clean failed: ${e.message}"
            }
        }
    }

    fun deleteDuplicate(item: MediaItem) {
        viewModelScope.launch {
            try {
                mediaRepository.deleteMediaItem(item.id)
                val updated = mediaRepository.auditStorage()
                _storageAudit.value = updated
                _actionFeedback.value = "Duplicate removed"
            } catch (e: Exception) {
                _actionFeedback.value = "Failed to remove duplicate: ${e.message}"
            }
        }
    }
}
