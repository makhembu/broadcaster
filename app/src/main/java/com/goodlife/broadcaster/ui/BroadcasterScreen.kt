package com.goodlife.broadcaster.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goodlife.broadcaster.ui.components.*
import com.goodlife.broadcaster.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BroadcasterScreen(
    viewModel: BroadcasterViewModel,
    onPickFiles: () -> Unit,
    onPickFolder: () -> Unit,
    onShareProfileJson: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        Text(
                            text = "AIRCAST BROADCASTER",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            color = TextPrimary
                        )
                        Box(
                            modifier = Modifier
                                .background(AccentGold.copy(alpha = 0.15f), shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "100% FREE",
                                style = MaterialTheme.typography.labelSmall,
                                color = AccentGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BgDark,
                    titleContentColor = TextPrimary
                )
            )
        },
        containerColor = BgDark
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Station Profile Selector (Dropdown & Presets)
            StationProfileSelector(
                activeProfile = uiState.activeProfile,
                profiles = uiState.savedProfiles,
                onSelectProfile = viewModel::selectProfile,
                onEditProfile = { viewModel.openProfileEditor(it) },
                onAddNewProfile = { viewModel.openProfileEditor(null) },
                onShareProfile = {
                    onShareProfileJson(viewModel.exportActiveProfileJson())
                }
            )

            // On-Air Live Status & Master Broadcast Button
            OnAirMeterDeck(
                uiState = uiState,
                onStartBroadcast = viewModel::startBroadcast,
                onStopBroadcast = viewModel::stopBroadcast
            )

            // Now Playing Turntable Deck
            NowPlayingDeck(
                uiState = uiState,
                onSkipNext = viewModel::skipNext,
                onToggleLoop = viewModel::toggleLoopMode,
                onToggleShuffle = viewModel::toggleShuffle
            )

            // Universal Playlist Deck with Serato-style Crates
            PlaylistDeck(
                playlist = uiState.playlist,
                displayedTracks = uiState.displayedTracks,
                crates = uiState.crates,
                selectedCrate = uiState.selectedCrate,
                currentIndex = uiState.currentIndex,
                isScanningFolder = uiState.isScanningFolder,
                scanningStatus = uiState.scanningStatus,
                onSelectTrack = viewModel::selectTrack,
                onSelectCrate = viewModel::selectCrate,
                onPlayCrate = viewModel::playCrate,
                onShuffleCrate = viewModel::shuffleCrate,
                onRemoveTrack = viewModel::removeTrack,
                onPickFiles = onPickFiles,
                onPickFolder = onPickFolder,
                onClearQueue = viewModel::clearPlaylist
            )

            Spacer(modifier = Modifier.height(24.dp))
        }

        // Profile Editing / Creation Dialog
        if (uiState.isEditingProfile) {
            ProfileEditDialog(
                initialProfile = uiState.editingProfileTarget,
                onSaveProfile = viewModel::saveProfile,
                onDeleteProfile = viewModel::deleteProfile,
                onDismiss = viewModel::closeProfileEditor
            )
        }
    }
}
