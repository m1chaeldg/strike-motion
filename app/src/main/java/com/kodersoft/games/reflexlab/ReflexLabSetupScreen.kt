package com.kodersoft.games.reflexlab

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
import com.kodersoft.core.ui.theme.ArcadeNavy

@Composable
fun ReflexLabSetupScreen(
    setup: ReflexSetupConfig,
    onUpdateSetup: ((ReflexSetupConfig) -> ReflexSetupConfig) -> Unit,
    onStartMatch: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0B1020), Color(0xFF141E36))))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White) }
            Column(modifier = Modifier.weight(1f)) {
                Text("REFLEX LAB", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = ArcadeAqua)
                Text("Active Arcade • Box Touch, Laser Dodge & Cone Sprint • TV & Phone", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.78f))
            }
        }

        Surface(shape = RoundedCornerShape(18.dp), color = Color.White.copy(alpha = 0.08f), border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("MODE", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = ArcadeAqua)
                ReflexGameMode.entries.forEach { mode ->
                    val selected = setup.gameMode == mode
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { onUpdateSetup { it.copy(gameMode = mode) } },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) ArcadeAqua.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.04f),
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

        if (setup.gameMode == ReflexGameMode.DRILL_60S) {
            Surface(shape = RoundedCornerShape(18.dp), color = Color.White.copy(alpha = 0.08f), border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("SELECT DRILL", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = ArcadeAqua)
                    ReflexDrill.entries.forEach { drill ->
                        val selected = setup.selectedDrill == drill
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable { onUpdateSetup { it.copy(selectedDrill = drill) } },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) drill.accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.04f),
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) drill.accent else Color.White.copy(alpha = 0.12f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(drill.label, color = Color.White, fontWeight = FontWeight.Bold)
                                Text(drill.subtitle, color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        Surface(shape = RoundedCornerShape(18.dp), color = Color.White.copy(alpha = 0.08f), border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Live Room AR Feed", color = Color.White)
                    Switch(checked = setup.backdrop == ReflexBackdrop.LIVE_AR, onCheckedChange = { c ->
                        onUpdateSetup { it.copy(backdrop = if (c) ReflexBackdrop.LIVE_AR else ReflexBackdrop.NEON_LAB) }
                    })
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Arcade Synth SFX", color = Color.White)
                    Switch(checked = setup.soundEnabled, onCheckedChange = { c -> onUpdateSetup { it.copy(soundEnabled = c) } })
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
            Text("ENTER REFLEX LAB", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, modifier = Modifier.padding(start = 8.dp))
        }
    }
}
