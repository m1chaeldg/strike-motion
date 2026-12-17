package com.kodersoft.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kodersoft.core.model.CameraLensOption
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.model.TrackingPhase
import com.kodersoft.core.motion.PoseCameraView
import com.kodersoft.core.tv.TvLobbyUiState
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy

@Composable
fun HandsFreeLobbyHud(
    lobbyState: TvLobbyUiState,
    cameraLens: CameraLensOption,
    mirrorTracking: Boolean,
    onPoseDetected: (PoseSnapshot?) -> Unit,
    compactTopCorner: Boolean = false,
    modifier: Modifier = Modifier
) {
    var collapsed by rememberSaveable(compactTopCorner) { mutableStateOf(false) }
    val frameColor = if (lobbyState.isFramed) ArcadeMint else ArcadeCoral

    val containerModifier = if (compactTopCorner) {
        modifier
            .statusBarsPadding()
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .widthIn(max = 264.dp)
    } else {
        modifier
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .fillMaxWidth()
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ArcadeNavy.copy(alpha = 0.94f),
        border = BorderStroke(1.5.dp, frameColor.copy(alpha = 0.78f)),
        shadowElevation = 10.dp,
        modifier = containerModifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(10.dp)
        ) {
            // Mini camera PiP (always active so gesture tracking stays live even when collapsed)
            Box(
                modifier = Modifier
                    .size(
                        width = if (collapsed) 46.dp else 74.dp,
                        height = if (collapsed) 60.dp else 98.dp
                    )
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black)
            ) {
                PoseCameraView(
                    cameraLens = cameraLens,
                    mirrorTracking = mirrorTracking,
                    activeHandedness = Handedness.RIGHT,
                    trackingPhase = if (lobbyState.isFramed) TrackingPhase.READY_POSE else TrackingPhase.NO_POSE,
                    poseSnapshot = lobbyState.pose,
                    onPoseDetected = onPoseDetected,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(frameColor)
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (lobbyState.isOnSetupScreen) Icons.Default.PersonAdd else Icons.Default.PanTool,
                            contentDescription = null,
                            tint = if (lobbyState.isFramed) ArcadeMint else ArcadeGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (lobbyState.isOnSetupScreen) {
                                "${lobbyState.setupGameTitle} Check-In (${lobbyState.checkedInPlayers.size}/${lobbyState.maxPlayers})"
                            } else {
                                "Hands-Free: ${lobbyState.selectedGame.title}"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.1f),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { collapsed = !collapsed }
                    ) {
                        Icon(
                            imageVector = if (collapsed) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (collapsed) "Expand HUD" else "Collapse HUD",
                            tint = Color.White,
                            modifier = Modifier.padding(4.dp).size(16.dp)
                        )
                    }
                }

                if (!collapsed) {
                    if (lobbyState.isOnSetupScreen) {
                        if (lobbyState.checkedInPlayers.isNotEmpty()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                lobbyState.checkedInPlayers.forEach { player ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = ArcadeMint.copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, ArcadeMint.copy(alpha = 0.6f))
                                    ) {
                                        Text(
                                            text = "${player.slotNumber}. ${player.name}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "Raise both hands to check in, or left hand to skip",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        lobbyState.checkInBanner?.let { banner ->
                            Text(
                                text = banner,
                                style = MaterialTheme.typography.labelSmall,
                                color = ArcadeGold,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CompactGestureBar(
                                label = "Both: Check In",
                                progress = lobbyState.checkInProgress,
                                accent = ArcadeGold,
                                modifier = Modifier.weight(1f)
                            )
                            CompactGestureBar(
                                label = if (lobbyState.checkedInPlayers.isEmpty()) "Left: Skip" else "Left: Undo",
                                progress = lobbyState.skipOrUndoProgress,
                                accent = ArcadeAqua,
                                modifier = Modifier.weight(1f)
                            )
                            if (lobbyState.checkedInPlayers.isNotEmpty()) {
                                CompactGestureBar(
                                    label = "Right: Start",
                                    progress = lobbyState.launchProgress,
                                    accent = ArcadeMint,
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                CompactGestureBar(
                                    label = "T-Pose: Home",
                                    progress = lobbyState.backHomeProgress,
                                    accent = ArcadeCoral,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        Text(
                            text = if (lobbyState.isFramed) {
                                "Left/Right hand: switch game â€¢ Both hands: open lobby"
                            } else {
                                "Step into camera view to control without touching"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CompactGestureBar(
                                label = "Left: Prev",
                                progress = lobbyState.prevGameProgress,
                                accent = ArcadeAqua,
                                modifier = Modifier.weight(1f)
                            )
                            CompactGestureBar(
                                label = "Both: Open",
                                progress = lobbyState.launchProgress,
                                accent = ArcadeGold,
                                modifier = Modifier.weight(1.2f)
                            )
                            CompactGestureBar(
                                label = "Right: Next",
                                progress = lobbyState.nextGameProgress,
                                accent = ArcadeAqua,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    Text(
                        text = if (lobbyState.isFramed) "Camera locked â€¢ Tap to expand" else "Step into camera view",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.75f),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactGestureBar(
    label: String,
    progress: Float,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (progress > 0.05f) accent else Color.White.copy(alpha = 0.85f),
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            color = accent,
            trackColor = Color.White.copy(alpha = 0.14f),
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
        )
    }
}
