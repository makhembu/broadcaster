package com.goodlife.broadcaster.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.goodlife.broadcaster.model.AudioCodec
import com.goodlife.broadcaster.model.BroadcastProtocol
import com.goodlife.broadcaster.model.StationProfile
import com.goodlife.broadcaster.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileEditDialog(
    initialProfile: StationProfile?,
    onSaveProfile: (StationProfile) -> Unit,
    onDeleteProfile: ((String) -> Unit)?,
    onDismiss: () -> Unit
) {
    val isNew = initialProfile == null
    var name by remember { mutableStateOf(initialProfile?.name ?: "") }
    var protocol by remember { mutableStateOf(initialProfile?.protocol ?: BroadcastProtocol.ICECAST_2) }
    var host by remember { mutableStateOf(initialProfile?.host ?: "stream.darajadigital.com") }
    var port by remember { mutableStateOf(initialProfile?.port?.toString() ?: "8005") }
    var mount by remember { mutableStateOf(initialProfile?.mount ?: "/live") }
    var username by remember { mutableStateOf(initialProfile?.username ?: "source") }
    var password by remember { mutableStateOf(initialProfile?.password ?: "") }
    var bitrate by remember { mutableStateOf(initialProfile?.bitrateKbps ?: 320) }
    var codec by remember { mutableStateOf(initialProfile?.codec ?: AudioCodec.MP3) }
    var passwordVisible by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = if (isNew) "Add New Station Profile" else "Edit Station Profile",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Station Name
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Station Name") },
                    placeholder = { Text("e.g. GOODLIFE Radio 254") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Protocol Selector
                Text("Protocol", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = protocol == BroadcastProtocol.ICECAST_2,
                        onClick = { protocol = BroadcastProtocol.ICECAST_2 },
                        label = { Text("Icecast 2") }
                    )
                    FilterChip(
                        selected = protocol == BroadcastProtocol.SHOUTCAST_V1,
                        onClick = { protocol = BroadcastProtocol.SHOUTCAST_V1 },
                        label = { Text("Shoutcast") }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Host & Port
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = host,
                        onValueChange = { host = it },
                        label = { Text("Server Host / IP") },
                        modifier = Modifier.weight(2f)
                    )
                    OutlinedTextField(
                        value = port,
                        onValueChange = { port = it },
                        label = { Text("Port") },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Mount
                OutlinedTextField(
                    value = mount,
                    onValueChange = { mount = it },
                    label = { Text("Mount Point") },
                    placeholder = { Text("/live") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Username & Stream Key
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("DJ / Source Username") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Stream Key / Password") },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = "Toggle Password"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Bitrate Chips
                Text("Bitrate", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(128, 192, 256, 320).forEach { br ->
                        FilterChip(
                            selected = bitrate == br,
                            onClick = { bitrate = br },
                            label = { Text("${br}k") }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!isNew && onDeleteProfile != null) {
                        Button(
                            onClick = {
                                initialProfile?.id?.let { onDeleteProfile(it) }
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LiveRed.copy(alpha = 0.2f), contentColor = LiveRed),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Delete")
                        }
                    }

                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }

                    Button(
                        onClick = {
                            val targetId = initialProfile?.id ?: java.util.UUID.randomUUID().toString()
                            val updated = StationProfile(
                                id = targetId,
                                name = name.ifBlank { "Radio Station" },
                                protocol = protocol,
                                host = host.trim(),
                                port = port.toIntOrNull() ?: 8005,
                                mount = mount.trim(),
                                username = username.trim(),
                                password = password.trim(),
                                bitrateKbps = bitrate,
                                codec = codec
                            )
                            onSaveProfile(updated)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGold, contentColor = Color.Black),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
