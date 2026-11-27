package com.goodlife.broadcaster.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goodlife.broadcaster.model.ConnectionStatus
import com.goodlife.broadcaster.ui.BroadcasterUiState
import com.goodlife.broadcaster.ui.theme.*

@Composable
fun OnAirMeterDeck(
    uiState: BroadcasterUiState,
    onStartBroadcast: () -> Unit,
    onStopBroadcast: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isOnAir = uiState.connectionStatus == ConnectionStatus.ON_AIR
    val isConnecting = uiState.connectionStatus == ConnectionStatus.CONNECTING ||
            uiState.connectionStatus == ConnectionStatus.RECONNECTING

    // Pulsing animation for Live Red Beacon
    val infiniteTransition = rememberInfiniteTransition(label = "LivePulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "AlphaPulse"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceCard)
            .border(1.dp, if (isOnAir) LiveRed else SurfaceCardBorder, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        // Live Status Banner Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isOnAir -> LiveRed
                                isConnecting -> AccentGold
                                else -> TextMuted
                            }
                        )
                        .alpha(if (isOnAir || isConnecting) pulseAlpha else 1.0f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        isOnAir -> "LIVE ON AIR"
                        isConnecting -> "CONNECTING..."
                        uiState.connectionStatus == ConnectionStatus.ERROR -> "ERROR"
                        else -> "STANDBY"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = when {
                        isOnAir -> LiveRed
                        isConnecting -> AccentGold
                        uiState.connectionStatus == ConnectionStatus.ERROR -> LiveRed
                        else -> TextMuted
                    },
                    letterSpacing = 1.sp
                )
            }

            // Bitrate Tag
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF222631))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${uiState.activeProfile.bitrateKbps} KBPS • ${uiState.activeProfile.codec.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Telemetry Metrics Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "BROADCAST TIME",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Text(
                    text = uiState.formattedUptime,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "DATA STREAMED",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Text(
                    text = uiState.formattedMegaBytes,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = AccentGold
                )
            }
        }

        // Status or Error Message if present
        if (!uiState.statusMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (uiState.connectionStatus == ConnectionStatus.ERROR) LiveRed.copy(alpha = 0.15f) else Color(0xFF222631))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = uiState.statusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (uiState.connectionStatus == ConnectionStatus.ERROR) LiveRed else TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Master Broadcast Button
        Button(
            onClick = {
                if (isOnAir || isConnecting) onStopBroadcast() else onStartBroadcast()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isOnAir || isConnecting) LiveRed else AccentGold,
                contentColor = if (isOnAir || isConnecting) Color.White else Color.Black
            )
        ) {
            Text(
                text = if (isOnAir) "DISCONNECT / STOP ON-AIR"
                else if (isConnecting) "CANCEL CONNECTION"
                else "GO LIVE • START BROADCAST",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.5.sp
            )
        }
    }
}
