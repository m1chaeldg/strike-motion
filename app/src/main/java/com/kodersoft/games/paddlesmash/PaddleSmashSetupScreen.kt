package com.kodersoft.games.paddlesmash

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kodersoft.core.ui.components.ArcadeActionButton
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaddleSmashSetupScreen(
    config: PaddleSmashSetupConfig,
    onSelectMode: (PaddleSmashMode) -> Unit,
    onSelectControlMode: (PaddleControlMode) -> Unit,
    onSelectDominantHand: (PaddleDominantHand) -> Unit,
    onSelectTheme: (PaddleSmashArenaTheme) -> Unit,
    onSelectStartStage: (Int) -> Unit,
    onPlayerNameChange: (Int, String) -> Unit,
    onStartMatch: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF070B19), Color(0xFF130B2E))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = "PADDLE SMASH",
                    color = ArcadeAqua,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "Breakout-style neon motion arcade",
                    color = Color.White.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Game Mode
            SectionTitle("Game Mode")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PaddleSmashMode.entries.forEach { mode ->
                    val selected = config.mode == mode
                    SelectableCard(
                        title = mode.label,
                        subtitle = mode.subtitle,
                        selected = selected,
                        accentColor = ArcadeAqua,
                        onClick = { onSelectMode(mode) }
                    )
                }
            }

            // 2. Motion Control Mode
            SectionTitle("Motion Control")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PaddleControlMode.entries.forEach { ctrl ->
                    val selected = config.controlMode == ctrl
                    SelectableCard(
                        title = ctrl.label,
                        subtitle = ctrl.subtitle,
                        selected = selected,
                        accentColor = ArcadeMint,
                        onClick = { onSelectControlMode(ctrl) }
                    )
                }
            }

            if (config.controlMode == PaddleControlMode.HAND_WRIST) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PaddleDominantHand.entries.forEach { hand ->
                        val selected = config.dominantHand == hand
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelectDominantHand(hand) },
                            color = if (selected) ArcadeMint.copy(alpha = 0.2f) else Color(0xFF0F172A),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                if (selected) 2.dp else 1.dp,
                                if (selected) ArcadeMint else Color.White.copy(alpha = 0.16f)
                            )
                        ) {
                            Text(
                                text = hand.label,
                                color = if (selected) ArcadeMint else Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 14.dp)
                            )
                        }
                    }
                }
            }

            // 3. Starting Stage (when not Endless)
            if (!config.mode.isEndless) {
                SectionTitle("Starting Stage (Unlocked: ${config.highestUnlockedStage}/30)")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (stage in 1..PaddleSmashLevels.TOTAL_STAGES) {
                        val unlocked = stage <= config.highestUnlockedStage
                        val selected = config.startStage == stage
                        Surface(
                            modifier = Modifier
                                .size(44.dp)
                                .clickable(enabled = unlocked) { onSelectStartStage(stage) },
                            color = when {
                                selected -> ArcadeGold
                                unlocked -> Color(0xFF1E293B)
                                else -> Color(0xFF0B1120)
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                when {
                                    selected -> Color.White
                                    unlocked -> ArcadeAqua.copy(alpha = 0.45f)
                                    else -> Color.White.copy(alpha = 0.10f)
                                }
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (unlocked) {
                                    Text(
                                        text = "$stage",
                                        color = if (selected) ArcadeNavy else Color.White,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                } else {
                                    Icon(
                                        Icons.Filled.Lock,
                                        contentDescription = "Locked",
                                        tint = Color.White.copy(alpha = 0.25f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Arena Theme
            SectionTitle("Arena Theme")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaddleSmashArenaTheme.entries.forEach { theme ->
                    val selected = config.theme == theme
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectTheme(theme) },
                        color = if (selected) theme.accentColor.copy(alpha = 0.22f) else Color(0xFF0F172A),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            if (selected) 2.dp else 1.dp,
                            if (selected) theme.accentColor else Color.White.copy(alpha = 0.16f)
                        )
                    ) {
                        Text(
                            text = theme.displayName,
                            color = if (selected) theme.accentColor else Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // 5. Player Names
            SectionTitle(if (config.mode.isTwoPlayer) "Players" else "Player")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = config.playerNames.getOrElse(0) { "Player 1" },
                    onValueChange = { onPlayerNameChange(0, it) },
                    label = { Text("Player 1") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ArcadeAqua,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLabelColor = ArcadeAqua,
                        unfocusedLabelColor = Color.White.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.weight(1f)
                )
                if (config.mode.isTwoPlayer) {
                    OutlinedTextField(
                        value = config.playerNames.getOrElse(1) { "Player 2" },
                        onValueChange = { onPlayerNameChange(1, it) },
                        label = { Text("Player 2") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ArcadeCoral,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedLabelColor = ArcadeCoral,
                            unfocusedLabelColor = Color.White.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
        }

        // Launch Button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            ArcadeActionButton(
                text = "START PADDLE SMASH",
                onClick = onStartMatch,
                containerColor = ArcadeAqua,
                contentColor = ArcadeNavy,
                icon = Icons.Filled.PlayArrow,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        color = ArcadeGold,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.ExtraBold
    )
}

@Composable
private fun SelectableCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = if (selected) accentColor.copy(alpha = 0.16f) else Color(0xFF0F172A),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) accentColor else Color.White.copy(alpha = 0.16f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                color = if (selected) accentColor else Color.White,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.72f),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
