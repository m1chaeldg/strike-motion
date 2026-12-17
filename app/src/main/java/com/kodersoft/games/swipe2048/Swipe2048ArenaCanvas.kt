package com.kodersoft.games.swipe2048

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint

@Composable
fun Swipe2048ArenaCanvas(
    state: Swipe2048UiState,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(Brush.verticalGradient(listOf(Color(0xFF0F172A), Color(0xFF1E293B)))),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth(0.86f)
                .aspectRatio(1f),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF0B132B),
            border = BorderStroke(2.dp, ArcadeAqua.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (r in 0 until 4) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (c in 0 until 4) {
                            val value = state.grid.getOrElse(r * 4 + c) { 0 }
                            val bg = tileColor(value)
                            Surface(
                                modifier = Modifier.weight(1f).fillMaxSize(),
                                shape = RoundedCornerShape(12.dp),
                                color = bg
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (value > 0) {
                                        Text(
                                            text = value.toString(),
                                            color = if (value <= 4) Color(0xFF0F172A) else Color.White,
                                            fontWeight = FontWeight.Black,
                                            style = if (value >= 1024) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun tileColor(value: Int): Color = when (value) {
    0 -> Color(0xFF1E293B)
    2 -> Color(0xFFE2E8F0)
    4 -> Color(0xFFCBD5E1)
    8 -> ArcadeGold
    16 -> ArcadeCoral
    32 -> Color(0xFFEC4899)
    64 -> Color(0xFF8B5CF6)
    128 -> ArcadeAqua
    256 -> Color(0xFF0284C7)
    512 -> ArcadeMint
    1024 -> Color(0xFF059669)
    else -> Color(0xFFF59E0B)
}
