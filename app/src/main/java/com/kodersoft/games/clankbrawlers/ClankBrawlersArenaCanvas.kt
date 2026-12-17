package com.kodersoft.games.clankbrawlers

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold

@Composable
fun ClankBrawlersArenaCanvas(
    state: ClankUiState,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize().background(Color(0xFF1B1F2E))) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas
            val ar = (w / h).coerceAtLeast(0.5f)

            drawRect(Brush.verticalGradient(listOf(Color(0xFF1A2238), Color(0xFF283149))))
            // Arena floor
            drawRect(Color(0xFF37474F), topLeft = Offset(0f, h * 0.76f), size = Size(w, h * 0.24f))

            fun drawBot(bot: ClankRobot, bodyColor: Color) {
                val bx = bot.x * w
                val by = bot.y * h
                val bodyW = h * 0.11f
                val bodyH = h * 0.14f

                // Chassis
                drawRoundRect(
                    color = bodyColor,
                    topLeft = Offset(bx - bodyW * 0.5f, by - bodyH * 0.5f),
                    size = Size(bodyW, bodyH),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                // Head button
                val headY = by - ClankBrawlersPhysics.HEAD_BUTTON_OFFSET_SH * h
                drawCircle(ArcadeGold, radius = ClankBrawlersPhysics.HEAD_BUTTON_RADIUS_SH * h * 0.75f, center = Offset(bx, headY))

                // Arms
                val (lx, ly) = ClankBrawlersPhysics.fistPosition(bot, false, ar)
                val (rx, ry) = ClankBrawlersPhysics.fistPosition(bot, true, ar)
                drawLine(Color.LightGray, Offset(bx - bodyW * 0.35f, by - h * 0.04f), Offset(lx * w, ly * h), strokeWidth = 10f, cap = StrokeCap.Round)
                drawLine(Color.LightGray, Offset(bx + bodyW * 0.35f, by - h * 0.04f), Offset(rx * w, ry * h), strokeWidth = 10f, cap = StrokeCap.Round)
                drawCircle(bodyColor, radius = h * 0.03f, center = Offset(lx * w, ly * h))
                drawCircle(bodyColor, radius = h * 0.03f, center = Offset(rx * w, ry * h))
            }

            drawBot(state.bot1, ArcadeAqua)
            drawBot(state.bot2, ArcadeCoral)

            if (state.setup.gameMode == ClankGameMode.BOT_SOCCER) {
                drawCircle(ArcadeGold, radius = h * 0.045f, center = Offset(state.ballX * w, state.ballY * h))
            }

            state.sparks.forEach { sp ->
                val p = (sp.ageSec / 0.35f).coerceIn(0f, 1f)
                drawCircle(ArcadeGold.copy(alpha = 1f - p), radius = h * (0.04f + p * 0.06f), center = Offset(sp.x * w, sp.y * h))
            }
        }
    }
}
