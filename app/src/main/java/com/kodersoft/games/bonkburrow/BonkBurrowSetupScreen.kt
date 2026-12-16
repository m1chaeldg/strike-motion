package com.kodersoft.games.bonkburrow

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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeNavy

@Composable
fun BonkBurrowSetupScreen(
    setup: BonkBurrowSetupConfig,
    onUpdateSetup: ((BonkBurrowSetupConfig) -> BonkBurrowSetupConfig) -> Unit,
    onStartMatch: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF1B3B20), Color(0xFF0E1B14))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "BONK BURROW",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    color = ArcadeGold
                )
                Text(
                    text = "Whac-a-Mole • Wrists mapped to 2D mallets • TV & Phone",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f)
                )
            }
        }

        SectionCard(title = "Game Mode") {
            BonkBurrowGameMode.entries.forEach { mode ->
                SelectableOptionRow(
                    title = mode.label,
                    subtitle = mode.subtitle,
                    selected = setup.gameMode == mode,
                    onClick = { onUpdateSetup { it.copy(gameMode = mode) } }
                )
            }
        }

        if (setup.gameMode != BonkBurrowGameMode.COMPETITIVE_2P) {
            SectionCard(title = "Burrow Grid") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    BonkBurrowGridSize.entries.forEach { grid ->
                        val selected = setup.gridSize == grid
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onUpdateSetup { it.copy(gridSize = grid) } },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) ArcadeGold.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) ArcadeGold else Color.White.copy(alpha = 0.16f)
                            )
                        ) {
                            Text(
                                text = grid.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
            }
        }

        SectionCard(title = "Arena Backdrop") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                BonkBurrowBackdrop.entries.forEach { backdrop ->
                    val selected = setup.backdrop == backdrop
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onUpdateSetup { it.copy(backdrop = backdrop) } },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) ArcadeAqua.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) ArcadeAqua else Color.White.copy(alpha = 0.16f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = backdrop.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = backdrop.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                    }
                }
            }
        }

        SectionCard(title = "Options") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Hands-Free Dwell Menu (1.2s)", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = setup.handsFreeMenuNav,
                    onCheckedChange = { checked -> onUpdateSetup { it.copy(handsFreeMenuNav = checked) } }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Arcade Sound Effects", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = setup.soundEnabled,
                    onCheckedChange = { checked -> onUpdateSetup { it.copy(soundEnabled = checked) } }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Button(
            onClick = onStartMatch,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ArcadeGold, contentColor = ArcadeNavy)
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Text(
                text = "START BONK BURROW",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = ArcadeGold
            )
            content()
        }
    }
}

@Composable
private fun SelectableOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) ArcadeGold.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.04f),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) ArcadeGold else Color.White.copy(alpha = 0.12f)
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.bodySmall)
        }
    }
}
