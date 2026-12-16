package com.kodersoft.games.airslash.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kodersoft.games.airslash.AirSlashDifficulty
import com.kodersoft.games.airslash.AirSlashPlayMode
import com.kodersoft.games.airslash.AirSlashSetupConfig
import com.kodersoft.games.airslash.AirSlashSongTrack
import com.kodersoft.games.airslash.AirSlashStageTheme
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy
import kotlin.math.roundToInt

@Composable
fun AirSlashSetupScreen(
    config: AirSlashSetupConfig,
    tracks: List<AirSlashSongTrack>,
    onSelectTrack: (String) -> Unit,
    onSelectPlayMode: (AirSlashPlayMode) -> Unit,
    onSelectDifficulty: (AirSlashDifficulty) -> Unit,
    onSetPlayerCount: (Int) -> Unit,
    onUpdatePlayer1Name: (String) -> Unit,
    onUpdatePlayer2Name: (String) -> Unit,
    onSetNoteSpeed: (Float) -> Unit,
    onSetNoteDistance: (Float) -> Unit,
    onSetAvOffsetMs: (Int) -> Unit,
    onSelectStageTheme: (AirSlashStageTheme) -> Unit,
    onSetStageLightsAndCrowd: (Boolean) -> Unit,
    onSetHighContrastNotes: (Boolean) -> Unit,
    onSetShowCalorieCounter: (Boolean) -> Unit,
    onStartSession: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF090D20), ArcadeNavy)))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "AIRSLASH RHYTHM",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = ArcadeAqua
                )
                Text(
                    text = "Controller-free single-camera rhythm arcade",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }
        }

        // Song Picker
        SetupSectionCard(title = "Select Track") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tracks.forEach { track ->
                    val selected = track.id == config.selectedTrackId
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) ArcadeAqua.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
                        border = BorderStroke(1.5.dp, if (selected) ArcadeAqua else Color.White.copy(alpha = 0.12f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectTrack(track.id) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = ArcadeGold)
                            Column(modifier = Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                Text(track.title, color = Color.White, fontWeight = FontWeight.Bold)
                                Text(
                                    "${track.artist} • ${track.bpm.toInt()} BPM • ${track.durationSec.toInt()}s",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.7f)
                                )
                            }
                            Text(
                                text = "Lv.${track.difficultyLevel}",
                                color = ArcadeGold,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }

        // Mode & Difficulty
        SetupSectionCard(title = "Play Mode & Difficulty") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                AirSlashPlayMode.entries.forEach { mode ->
                    val selected = config.playMode == mode
                    ChoiceChipCard(
                        title = mode.label,
                        subtitle = if (mode == AirSlashPlayMode.SLASH) "3D Highway" else "2D Plane",
                        selected = selected,
                        accent = ArcadeCoral,
                        onClick = { onSelectPlayMode(mode) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                AirSlashDifficulty.entries.forEach { diff ->
                    val selected = config.difficulty == diff
                    ChoiceChipCard(
                        title = diff.label,
                        subtitle = diff.levelRange,
                        selected = selected,
                        accent = ArcadeMint,
                        onClick = { onSelectDifficulty(diff) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 1P / 2P Players
        SetupSectionCard(title = "Players") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ChoiceChipCard(
                    title = "1 Player",
                    subtitle = "Full Camera",
                    selected = config.playerCount == 1,
                    accent = ArcadeAqua,
                    onClick = { onSetPlayerCount(1) },
                    modifier = Modifier.weight(1f)
                )
                ChoiceChipCard(
                    title = "2 Players",
                    subtitle = "Split-Screen",
                    selected = config.playerCount == 2,
                    accent = ArcadeGold,
                    onClick = { onSetPlayerCount(2) },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = config.player1Name,
                    onValueChange = onUpdatePlayer1Name,
                    label = { Text("P1 Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                if (config.playerCount == 2) {
                    OutlinedTextField(
                        value = config.player2Name,
                        onValueChange = onUpdatePlayer2Name,
                        label = { Text("P2 Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Modifiers & Calibration
        SetupSectionCard(title = "Speed, Distance & A/V Calibration") {
            Text(
                "Note Speed: ${String.format("%.1fx", config.noteSpeedMultiplier)}",
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium
            )
            Slider(
                value = config.noteSpeedMultiplier,
                onValueChange = { onSetNoteSpeed((it * 10f).roundToInt() / 10f) },
                valueRange = 0.6f..3.0f,
                colors = SliderDefaults.colors(thumbColor = ArcadeAqua, activeTrackColor = ArcadeAqua)
            )
            Text(
                "Note Distance: ${String.format("%.1fx", config.noteDistanceMultiplier)}",
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium
            )
            Slider(
                value = config.noteDistanceMultiplier,
                onValueChange = { onSetNoteDistance((it * 10f).roundToInt() / 10f) },
                valueRange = 0.4f..1.4f,
                colors = SliderDefaults.colors(thumbColor = ArcadeGold, activeTrackColor = ArcadeGold)
            )
            Text(
                "A/V Offset: ${if (config.avOffsetMs >= 0) "+${config.avOffsetMs}" else "${config.avOffsetMs}"} ms",
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium
            )
            Slider(
                value = config.avOffsetMs.toFloat(),
                onValueChange = { onSetAvOffsetMs(it.roundToInt()) },
                valueRange = -150f..150f,
                colors = SliderDefaults.colors(thumbColor = ArcadeMint, activeTrackColor = ArcadeMint)
            )
        }

        // Stage & Accessibility Toggles
        SetupSectionCard(title = "Stage & Accessibility") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                AirSlashStageTheme.entries.forEach { theme ->
                    ChoiceChipCard(
                        title = theme.label,
                        subtitle = "",
                        selected = config.stageTheme == theme,
                        accent = theme.accent,
                        onClick = { onSelectStageTheme(theme) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            ToggleRow("Stage Lights & Virtual Crowd", config.stageLightsAndCrowd, onSetStageLightsAndCrowd)
            ToggleRow("High-Contrast Note Outlines", config.highContrastNotes, onSetHighContrastNotes)
            ToggleRow("Calorie Counter", config.showCalorieCounter, onSetShowCalorieCounter)
        }

        Button(
            onClick = onStartSession,
            colors = ButtonDefaults.buttonColors(containerColor = ArcadeCoral, contentColor = Color.White),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Text("  START AIRSLASH", fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun SetupSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = ArcadeGold
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun ChoiceChipCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
        border = BorderStroke(1.5.dp, if (selected) accent else Color.White.copy(alpha = 0.14f)),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
        ) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
            if (subtitle.isNotEmpty()) {
                Text(subtitle, color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label, color = Color.White, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
