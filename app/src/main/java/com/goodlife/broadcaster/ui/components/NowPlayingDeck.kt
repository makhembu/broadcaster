package com.goodlife.broadcaster.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goodlife.broadcaster.model.ConnectionStatus
import com.goodlife.broadcaster.model.LoopMode
import com.goodlife.broadcaster.ui.BroadcasterUiState
import com.goodlife.broadcaster.ui.theme.*

@Composable
fun NowPlayingDeck(
    uiState: BroadcasterUiState,
    onSkipNext: () -> Unit,
    onToggleLoop: () -> Unit,
    onToggleShuffle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = uiState.currentTrack
    val isOnAir = uiState.connectionStatus == ConnectionStatus.ON_AIR

    // Rotating vinyl disc animation
    val infiniteTransition = rememberInfiniteTransition(label = "VinylSpin")
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "DiscRotation"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceCard)
            .border(1.dp, SurfaceCardBorder, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Vinyl Turntable Icon
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0E1015))
                    .border(2.dp, if (isOnAir) AccentGold else SurfaceCardBorder, CircleShape)
                    .rotate(if (isOnAir) rotationAngle else 0f),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(if (isOnAir) AccentGold else TextMuted)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Track Title & Artist
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track?.title ?: "No Song Selected",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = track?.artist ?: "Add songs to start broadcasting",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (track != null && track.crateName.isNotBlank() && track.crateName != "General") {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .background(AccentGold.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "📁 ${track.crateName}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = AccentGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Transport & Playback Options Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Loop & Shuffle buttons
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleLoop) {
                    Icon(
                        imageVector = when (uiState.loopMode) {
                            LoopMode.REPEAT_ONE -> Icons.Default.RepeatOne
                            else -> Icons.Default.Repeat
                        },
                        contentDescription = "Loop Mode",
                        tint = if (uiState.loopMode != LoopMode.OFF) AccentGold else TextMuted
                    )
                }

                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (uiState.isShuffle) AccentGold else TextMuted
                    )
                }
            }

            // Skip Track Controls
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (track != null) {
                    Text(
                        text = track.formattedDuration,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                }

                FilledTonalIconButton(
                    onClick = onSkipNext,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = Color(0xFF222631),
                        contentColor = TextPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Skip Track"
                    )
                }
            }
        }
    }
}
