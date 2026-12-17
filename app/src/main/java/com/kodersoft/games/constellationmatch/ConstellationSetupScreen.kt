package com.kodersoft.games.constellationmatch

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
fun ConstellationSetupScreen(
    setup: ConstellationSetupConfig,
    onUpdateSetup: ((ConstellationSetupConfig) -> ConstellationSetupConfig) -> Unit,
    onStartMatch: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF030712), Color(0xFF1E1B4B))))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White) }
            Column(modifier = Modifier.weight(1f)) {
                Text("CONSTELLATION MATCH", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = ArcadeAqua)
                Text("Touch glowing star nodes with hands & head • TV & Phone", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.78f))
            }
        }

        Surface(shape = RoundedCornerShape(18.dp), color = Color.White.copy(alpha = 0.08f), border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("GAME MODE", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = ArcadeGold)
                ConstellationMode.entries.forEach { mode ->
                    val selected = setup.gameMode == mode
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { onUpdateSetup { it.copy(gameMode = mode) } },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) ArcadeAqua.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.04f),
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) ArcadeAqua else Color.White.copy(alpha = 0.12f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(mode.label, color = Color.White, fontWeight = FontWeight.Bold)
                            Text(mode.subtitle, color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        Surface(shape = RoundedCornerShape(18.dp), color = Color.White.copy(alpha = 0.08f), border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Hands-Free Post-Game Nav", color = Color.White)
                    Switch(checked = setup.handsFreeMenuNav, onCheckedChange = { v -> onUpdateSetup { it.copy(handsFreeMenuNav = v) } })
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Sound Effects", color = Color.White)
                    Switch(checked = setup.soundEnabled, onCheckedChange = { v -> onUpdateSetup { it.copy(soundEnabled = v) } })
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Button(
            onClick = onStartMatch,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ArcadeAqua, contentColor = ArcadeNavy)
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Text(" START STAR BLITZ", fontWeight = FontWeight.Black)
        }
    }
}
