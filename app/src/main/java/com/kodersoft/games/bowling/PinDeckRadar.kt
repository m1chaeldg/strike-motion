package com.kodersoft.games.bowling

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kodersoft.core.audio.ArcadeVoiceAnnouncer
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.PinState
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy

/**
 * Compact top-down 10-pin Pin-Deck Radar HUD overlay.
 * Displays standing vs. fallen pins in bowler perspective (row 7-8-9-10 at top, headpin 1 at bottom),
 * highlights Split leaves, and renders a suggested pocket/spare target line.
 */
@Composable
fun PinDeckRadarOverlay(
    pins: List<PinState>,
    handedness: Handedness,
    modifier: Modifier = Modifier
) {
    val standingCount = remember(pins) { pins.count { it.isStanding } }
    val isSplit = remember(pins) { ArcadeVoiceAnnouncer.isSplitLeave(pins) }
    val pinById = remember(pins) { pins.associateBy { it.number } }

    val borderColor = when {
        standingCount == 0 -> ArcadeMint
        isSplit -> ArcadeCoral
        else -> ArcadeAqua.copy(alpha = 0.8f)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ArcadeNavy.copy(alpha = 0.86f),
        border = BorderStroke(1.5.dp, borderColor),
        shadowElevation = 6.dp,
        modifier = modifier
            .width(106.dp)
            .testTag("arena_pin_deck_radar")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "RADAR",
                    style = MaterialTheme.typography.labelSmall,
                    color = ArcadeAqua,
                    fontWeight = FontWeight.ExtraBold
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = when {
                        standingCount == 0 -> ArcadeMint
                        isSplit -> ArcadeCoral
                        else -> Color.White.copy(alpha = 0.14f)
                    }
                ) {
                    Text(
                        text = when {
                            standingCount == 0 -> "CLEAR"
                            isSplit -> "SPLIT!"
                            else -> "$standingCount UP"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (standingCount == 0) ArcadeNavy else Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
            ) {
                val w = size.width
                val h = size.height
                val colStep = w * 0.125f
                val rowYs = floatArrayOf(
                    h * 0.16f, // row 4: 7, 8, 9, 10
                    h * 0.38f, // row 3: 4, 5, 6
                    h * 0.60f, // row 2: 2, 3
                    h * 0.82f  // row 1: 1
                )
                val cx = w * 0.5f

                // Pin layout in bowler perspective (back row at top, headpin at bottom)
                val layout = listOf(
                    Triple(7, cx - colStep * 3f, rowYs[0]),
                    Triple(8, cx - colStep * 1f, rowYs[0]),
                    Triple(9, cx + colStep * 1f, rowYs[0]),
                    Triple(10, cx + colStep * 3f, rowYs[0]),
                    Triple(4, cx - colStep * 2f, rowYs[1]),
                    Triple(5, cx, rowYs[1]),
                    Triple(6, cx + colStep * 2f, rowYs[1]),
                    Triple(2, cx - colStep * 1f, rowYs[2]),
                    Triple(3, cx + colStep * 1f, rowYs[2]),
                    Triple(1, cx, rowYs[3])
                )

                // Suggested pocket or spare target line
                if (standingCount > 0) {
                    val targetX = if (pinById[1]?.isStanding == true) {
                        // Pocket: 1-3 for right-handed, 1-2 for left-handed
                        cx + if (handedness == Handedness.RIGHT) colStep * 0.55f else -colStep * 0.55f
                    } else {
                        val standingCoords = layout.filter { pinById[it.first]?.isStanding == true }
                        if (standingCoords.isNotEmpty()) {
                            standingCoords.map { it.second }.average().toFloat()
                        } else cx
                    }
                    drawLine(
                        color = if (isSplit) ArcadeCoral.copy(alpha = 0.72f) else ArcadeGold.copy(alpha = 0.7f),
                        start = Offset(targetX, h * 0.98f),
                        end = Offset(targetX, h * 0.10f),
                        strokeWidth = 2.2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))
                    )
                }

                // Draw all 10 pin circles
                val pinR = (w * 0.068f).coerceIn(4.5f, 7.5f)
                layout.forEach { (id, px, py) ->
                    val standing = pinById[id]?.isStanding ?: false
                    if (standing) {
                        // Glow ring
                        drawCircle(
                            color = (if (isSplit) ArcadeCoral else ArcadeGold).copy(alpha = 0.35f),
                            radius = pinR * 1.45f,
                            center = Offset(px, py)
                        )
                        // Pin body
                        drawCircle(
                            color = Color(0xFFFFFDF7),
                            radius = pinR,
                            center = Offset(px, py)
                        )
                        // Red neck band accent
                        drawCircle(
                            color = if (isSplit) ArcadeCoral else ArcadeCoral.copy(alpha = 0.85f),
                            radius = pinR * 0.42f,
                            center = Offset(px, py)
                        )
                    } else {
                        // Fallen pin ghost ring
                        drawCircle(
                            color = Color.White.copy(alpha = 0.18f),
                            radius = pinR * 0.85f,
                            center = Offset(px, py),
                            style = Stroke(width = 1.4f)
                        )
                    }
                }
            }
        }
    }
}
