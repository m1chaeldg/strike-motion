package com.kodersoft.games.jumptrivia

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint

@Composable
fun JumpTriviaArenaCanvas(
    state: JumpTriviaUiState,
    modifier: Modifier = Modifier
) {
    val zoneColors = listOf(ArcadeCoral, ArcadeAqua, ArcadeGold, ArcadeMint)
    val zoneLabels = listOf("A", "B", "C", "D")

    Column(
        modifier = modifier
            .background(Brush.verticalGradient(listOf(Color(0xFF1E1B4B), Color(0xFF312E81), Color(0xFF0F172A))))
            .padding(horizontal = 20.dp, vertical = 90.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = Color.Black.copy(alpha = 0.55f),
            border = BorderStroke(2.dp, ArcadeGold.copy(alpha = 0.7f))
        ) {
            Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "QUESTION ${state.questionIndex + 1} / ${state.totalQuestions}" + if (state.questionIndex == state.totalQuestions - 1) " • 2X FINAL!" else "",
                    color = ArcadeGold,
                    fontWeight = FontWeight.Black,
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    state.currentQuestion.prompt,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            state.currentQuestion.options.forEachIndexed { idx, opt ->
                val selected = state.selectedZone == idx
                val color = zoneColors[idx % zoneColors.size]
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    color = if (selected) color.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(if (selected) 3.dp else 1.dp, if (selected) color else Color.White.copy(alpha = 0.22f))
                ) {
                    Box(modifier = Modifier.padding(vertical = 26.dp, horizontal = 8.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(zoneLabels[idx], color = color, fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleLarge)
                            Text(opt, color = Color.White, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}
