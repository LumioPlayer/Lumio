package org.lumio.feature.library

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import org.lumio.core.platform.util.findActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.lumio.core.common.util.TimeFormatter
import org.lumio.core.designsystem.component.card.MediaListItem
import org.lumio.core.designsystem.component.sheet.LumioBottomSheet
import org.lumio.core.designsystem.component.sheet.LumioSheetHeader
import org.lumio.core.designsystem.component.sheet.LumioSheetTile
import org.lumio.core.designsystem.component.state.EmptyState
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import org.lumio.core.platform.security.BiometricAuthHelper
import org.lumio.core.platform.storage.DeletionResult
import org.lumio.core.platform.storage.FileDeletionHelper
import org.lumio.data.repository.MediaRepository
import java.util.Locale
import javax.inject.Inject

enum class VaultTab(val label: String) {
    ALL("All"),
    VIDEOS("Videos"),
    AUDIO("Audio"),
}

@HiltViewModel
class VaultViewModel @Inject constructor(
    private val mediaRepository: MediaRepository,
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(VaultTab.ALL)
    val selectedTab: StateFlow<VaultTab> = _selectedTab.asStateFlow()

    val vaultItems: StateFlow<List<MediaItem>> = mediaRepository.getVaultItems()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val filteredItems: StateFlow<List<MediaItem>> = combine(vaultItems, selectedTab) { items, tab ->
        when (tab) {
            VaultTab.ALL -> items
            VaultTab.VIDEOS -> items.filter { it.isVideo }
            VaultTab.AUDIO -> items.filter { it.isAudio }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    fun selectTab(tab: VaultTab) {
        _selectedTab.value = tab
    }

    fun restoreFromVault(item: MediaItem) {
        viewModelScope.launch {
            mediaRepository.restoreFromVault(item.id)
        }
    }

    fun deleteMediaItem(
        item: MediaItem,
        context: Context,
        onConsentRequired: (IntentSenderRequest) -> Unit,
        onComplete: () -> Unit = {},
    ) {
        viewModelScope.launch {
            when (val res = FileDeletionHelper.deleteFile(context, item.uri, item.path)) {
                DeletionResult.Success -> {
                    mediaRepository.restoreFromVault(item.id)
                    mediaRepository.deleteMediaItem(item.id)
                    onComplete()
                }
                is DeletionResult.RequiresConsent -> {
                    onConsentRequired(res.intentSenderRequest)
                }
                is DeletionResult.Error -> {
                    // Item might be already missing on disk; clean up room record
                    mediaRepository.restoreFromVault(item.id)
                    mediaRepository.deleteMediaItem(item.id)
                    onComplete()
                }
            }
        }
    }

    fun onConsentDeleteSuccess(itemId: String) {
        viewModelScope.launch {
            mediaRepository.restoreFromVault(itemId)
            mediaRepository.deleteMediaItem(itemId)
        }
    }
}

@Composable
fun VaultRoute(
    onBackClick: () -> Unit,
    onMediaClick: (MediaItem, Boolean) -> Unit, // mediaItem, isAudio
    modifier: Modifier = Modifier,
    viewModel: VaultViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val fragmentActivity = context.findActivity() as? FragmentActivity
    var isUnlocked by rememberSaveable { mutableStateOf(false) }

    val promptAuth = {
        if (fragmentActivity != null) {
            BiometricAuthHelper.authenticate(
                activity = fragmentActivity,
                title = "Unlock Private Vault",
                subtitle = "Biometric credentials or PIN required",
                onSuccess = { isUnlocked = true },
                onError = { error ->
                    Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
                    onBackClick()
                },
            )
        } else {
            isUnlocked = true
        }
    }

    LaunchedEffect(Unit) {
        if (!isUnlocked) {
            promptAuth()
        }
    }

    if (!isUnlocked) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(LumioTheme.colors.background),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = LumioTheme.colors.primary,
                    modifier = Modifier.size(64.dp),
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Private Vault Locked",
                    style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = LumioTheme.colors.onSurface,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Authenticate with your fingerprint, face, or PIN to access hidden media.",
                    style = LumioTheme.typography.bodyMedium,
                    color = LumioTheme.colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = promptAuth,
                    colors = ButtonDefaults.buttonColors(containerColor = LumioTheme.colors.primary),
                ) {
                    Text("Unlock Vault", color = LumioTheme.colors.onPrimary)
                }
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(onClick = onBackClick) {
                    Text("Go Back", color = LumioTheme.colors.onSurfaceVariant)
                }
            }
        }
        return
    }

    val vaultItems by viewModel.vaultItems.collectAsStateWithLifecycle()
    val filteredItems by viewModel.filteredItems.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()

    var itemPendingConsentDelete by remember { mutableStateOf<String?>(null) }
    val deleteConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            itemPendingConsentDelete?.let { id ->
                viewModel.onConsentDeleteSuccess(id)
                Toast.makeText(context, "Deleted from Vault", Toast.LENGTH_SHORT).show()
            }
        }
        itemPendingConsentDelete = null
    }

    val executeDelete = { item: MediaItem ->
        viewModel.deleteMediaItem(
            item = item,
            context = context,
            onConsentRequired = { request ->
                itemPendingConsentDelete = item.id
                deleteConsentLauncher.launch(request)
            },
            onComplete = {
                Toast.makeText(context, "Deleted from Vault", Toast.LENGTH_SHORT).show()
            },
        )
    }

    VaultScreen(
        vaultItems = vaultItems,
        filteredItems = filteredItems,
        selectedTab = selectedTab,
        onTabSelect = viewModel::selectTab,
        onMediaClick = { item, isAudio -> onMediaClick(item, isAudio) },
        onRestore = { item ->
            viewModel.restoreFromVault(item)
            Toast.makeText(context, "Restored '${item.title}' to library", Toast.LENGTH_SHORT).show()
        },
        onDelete = executeDelete,
        onBackClick = onBackClick,
        onLockClick = {
            isUnlocked = false
            onBackClick()
        },
        modifier = modifier,
    )
}

@Composable
fun VaultScreen(
    vaultItems: List<MediaItem>,
    filteredItems: List<MediaItem>,
    selectedTab: VaultTab,
    onTabSelect: (VaultTab) -> Unit,
    onMediaClick: (MediaItem, Boolean) -> Unit,
    onRestore: (MediaItem) -> Unit,
    onDelete: (MediaItem) -> Unit,
    onBackClick: () -> Unit,
    onLockClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeOptionsItem by remember { mutableStateOf<MediaItem?>(null) }
    var itemPendingPermanentDelete by remember { mutableStateOf<MediaItem?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LumioTheme.colors.background),
    ) {
        LumioTopBar(
            title = "Private Vault",
            subtitle = if (vaultItems.isEmpty()) "Protected storage" else "${vaultItems.size} hidden item(s)",
            onBackClick = onBackClick,
            actions = {
                IconButton(onClick = onLockClick) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Lock Vault",
                        tint = LumioTheme.colors.primary,
                    )
                }
            },
        )

        // Filter Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            VaultTab.entries.forEach { tab ->
                val count = when (tab) {
                    VaultTab.ALL -> vaultItems.size
                    VaultTab.VIDEOS -> vaultItems.count { it.isVideo }
                    VaultTab.AUDIO -> vaultItems.count { it.isAudio }
                }
                val isSelected = selectedTab == tab
                FilterChip(
                    selected = isSelected,
                    onClick = { onTabSelect(tab) },
                    label = { Text("${tab.label} ($count)") },
                    leadingIcon = if (isSelected) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = LumioTheme.colors.primary,
                        selectedLabelColor = LumioTheme.colors.onPrimary,
                    ),
                )
            }
        }

        if (vaultItems.isEmpty()) {
            EmptyState(
                title = "Private Vault is Empty",
                description = "Media moved here is protected with biometric security and hidden from your library, search, and continue watching.\n\nTo hide files, tap 'Move to Vault' in any media options menu.",
                icon = Icons.Default.Security,
                modifier = Modifier.weight(1f),
            )
        } else if (filteredItems.isEmpty()) {
            EmptyState(
                title = "No ${selectedTab.label} in Vault",
                description = "There are no files under the ${selectedTab.label} category in your Private Vault.",
                icon = Icons.Default.Lock,
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = LumioTheme.spacing.marginMobile),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filteredItems, key = { it.id }) { item ->
                    MediaListItem(
                        mediaItem = item,
                        onClick = { onMediaClick(item, item.isAudio) },
                        onMoreClick = { activeOptionsItem = item },
                    )
                }
            }
        }
    }

    // Vault Item Actions Bottom Sheet
    activeOptionsItem?.let { item ->
        LumioBottomSheet(onDismissRequest = { activeOptionsItem = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = LumioTheme.spacing.space8),
            ) {
                LumioSheetHeader(
                    title = item.title,
                    subtitle = buildString {
                        if (item.sizeBytes > 0) append(formatBytes(item.sizeBytes))
                        if (item.durationMs > 0) {
                            if (isNotEmpty()) append(" • ")
                            append(TimeFormatter.formatDuration(item.durationMs))
                        }
                        if (isNotEmpty()) append(" • ")
                        append(if (item.isAudio) "Private Audio" else "Private Video")
                    },
                    icon = Icons.Default.Lock,
                )

                Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

                // Play action
                LumioSheetTile(
                    title = "Play directly in Vault",
                    subtitle = "Stream in-memory without restoring to public storage",
                    leadingIcon = Icons.Default.PlayArrow,
                    onClick = {
                        activeOptionsItem = null
                        onMediaClick(item, item.isAudio)
                    },
                )

                // Play as Audio for videos
                if (!item.isAudio) {
                    LumioSheetTile(
                        title = "Play as Audio (Music Mode)",
                        subtitle = "Listen with screen off in background",
                        leadingIcon = Icons.Default.Headphones,
                        onClick = {
                            activeOptionsItem = null
                            onMediaClick(item, true)
                        },
                    )
                }

                // Restore to public library
                LumioSheetTile(
                    title = "Unhide & Restore to Library",
                    subtitle = "Move back to public library and search",
                    leadingIcon = Icons.Default.LockOpen,
                    onClick = {
                        activeOptionsItem = null
                        onRestore(item)
                    },
                )

                // Delete permanently
                LumioSheetTile(
                    title = "Delete Permanently",
                    subtitle = "Remove file completely from device storage",
                    leadingIcon = Icons.Default.Delete,
                    onClick = {
                        activeOptionsItem = null
                        itemPendingPermanentDelete = item
                    },
                )

                Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))
            }
        }
    }

    // Confirm Permanent Deletion Dialog
    itemPendingPermanentDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { itemPendingPermanentDelete = null },
            title = { Text("Delete Permanently?") },
            text = { Text("Are you sure you want to permanently delete '${item.title}'? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        itemPendingPermanentDelete = null
                        onDelete(item)
                    },
                ) {
                    Text("Delete", color = LumioTheme.colors.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { itemPendingPermanentDelete = null }) {
                    Text("Cancel", color = LumioTheme.colors.onSurfaceVariant)
                }
            },
            containerColor = LumioTheme.colors.surfaceContainer,
        )
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.US, "%.1f GB", gb)
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        kb >= 1.0 -> String.format(Locale.US, "%.1f KB", kb)
        else -> "$bytes B"
    }
}
