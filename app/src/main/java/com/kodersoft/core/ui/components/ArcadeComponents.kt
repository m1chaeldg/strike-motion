package com.kodersoft.core.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kodersoft.games.bowling.BowlingRulesEngine
import com.kodersoft.core.model.BallTheme
import com.kodersoft.core.model.FrameScore
import com.kodersoft.core.model.PlayerMatchState
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeCoralDark
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy

@Composable
fun ArcadeActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    containerColor: Color = ArcadeCoral,
    rimColor: Color = ArcadeCoralDark,
    contentColor: Color = Color.White,
    testTagName: String = "arcade_action_button"
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "btn_scale"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(22.dp))
            .background(rimColor)
            .padding(bottom = 4.dp)
    ) {
        Button(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = containerColor,
                contentColor = contentColor
            ),
            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag(testTagName)
        ) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(10.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun BowlingBallBadge(
    theme: BallTheme,
    size: Dp = 36.dp,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val clickMod = if (onClick != null) {
        Modifier
            .size(maxOf(size + 12.dp, 48.dp))
            .clip(CircleShape)
            .clickable(onClick = onClick)
    } else {
        Modifier.size(size)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.then(clickMod)
    ) {
        Canvas(
            modifier = Modifier
                .size(size)
                .then(
                    if (selected) Modifier.border(3.dp, ArcadeNavy, CircleShape)
                    else Modifier
                )
        ) {
            val r = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(theme.highlightColor, theme.primaryColor, theme.accentColor),
                    center = Offset(center.x - r * 0.28f, center.y - r * 0.28f),
                    radius = r * 1.35f
                ),
                radius = r,
                center = center
            )
            val holeColor = ArcadeNavy.copy(alpha = 0.72f)
            val holeR = r * 0.13f
            drawCircle(holeColor, holeR, Offset(center.x - r * 0.16f, center.y - r * 0.22f))
            drawCircle(holeColor, holeR, Offset(center.x + r * 0.16f, center.y - r * 0.22f))
            drawCircle(holeColor, holeR * 1.15f, Offset(center.x, center.y + r * 0.12f))
        }
    }
}

@Composable
fun OverheadHoldBadge(
    progress: Float,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = ArcadeNavy.copy(alpha = 0.9f),
        border = BorderStroke(2.dp, if (progress > 0.05f) ArcadeMint else ArcadeAqua),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(34.dp)) {
                CircularProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    strokeWidth = 4.dp,
                    color = ArcadeMint,
                    trackColor = Color.White.copy(alpha = 0.2f),
                    modifier = Modifier.fillMaxSize()
                )
                Text(
                    text = if (progress > 0.05f) "${(progress * 100).toInt()}%" else "HI",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontSize = 10.sp
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun PlayerAvatarBadge(
    avatar: com.kodersoft.core.model.PlayerAvatar,
    size: Dp = 28.dp,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val clickMod = if (onClick != null) {
        Modifier
            .size(maxOf(size + 12.dp, 48.dp))
            .clip(CircleShape)
            .clickable(onClick = onClick)
    } else {
        Modifier.size(size)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.then(clickMod)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(avatar.badgeColor)
                .border(
                    width = if (selected) 2.5.dp else 1.5.dp,
                    color = if (selected) ArcadeNavy else Color.White.copy(alpha = 0.85f),
                    shape = CircleShape
                )
        ) {
            Text(
                text = avatar.badgeText,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (size.value * 0.40f).coerceIn(9f, 15f).sp
            )
        }
    }
}

@Composable
fun ArcadeScoreboardStrip(
    player: PlayerMatchState,
    currentFrameIndex: Int,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val totalFrames = player.frames.size.coerceAtLeast(1)

    LaunchedEffect(currentFrameIndex, compact) {
        val cellStepPx = with(density) { (if (compact) 46.dp else 54.dp).roundToPx() }
        val targetPx = ((currentFrameIndex - 1).coerceAtLeast(0) * cellStepPx)
        scrollState.animateScrollTo(targetPx.coerceAtMost(scrollState.maxValue))
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ArcadeNavy,
        border = BorderStroke(2.dp, player.ballTheme.primaryColor.copy(alpha = 0.85f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = if (compact) 6.dp else 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    StylizedBowlerAvatar(
                        loadout = player.loadout,
                        mood = com.kodersoft.core.model.AvatarMood.FOCUSED,
                        size = if (compact) 28.dp else 36.dp,
                        ringColor = player.ballTheme.primaryColor
                    )
                    BowlingBallBadge(theme = player.ballTheme, size = if (compact) 20.dp else 24.dp)
                    Text(
                        text = player.name,
                        style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = 0.14f)
                    ) {
                        val badgeLabel = when {
                            player.isAi -> "AI • ${player.aiSkill.shortLabel.uppercase()}"
                            player.bumpersEnabled -> "${player.handedness.shortLabel} • BUMPERS"
                            player.usedBumpersInMatch -> "${player.handedness.shortLabel} • BUMPERS (AUTO-OFF)"
                            else -> "${player.handedness.shortLabel} • PRO"
                        }
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                player.isAi -> ArcadeMint
                                player.bumpersEnabled || player.usedBumpersInMatch -> ArcadeAqua
                                else -> ArcadeGold
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "TOTAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                    Text(
                        text = player.totalScore.toString(),
                        style = if (compact) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineLarge,
                        color = ArcadeGold,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (compact) 6.dp else 8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState)
            ) {
                player.frames.forEachIndexed { idx, frame ->
                    FrameCell(
                        frame = frame,
                        totalFrames = totalFrames,
                        isCurrent = idx == currentFrameIndex,
                        compact = compact
                    )
                }
            }
        }
    }
}

@Composable
private fun FrameCell(
    frame: FrameScore,
    totalFrames: Int,
    isCurrent: Boolean,
    compact: Boolean
) {
    val isFinalFrame = frame.frameNumber == totalFrames
    val cellWidth = when {
        isFinalFrame && compact -> 56.dp
        isFinalFrame -> 66.dp
        compact -> 42.dp
        else -> 50.dp
    }
    val borderColor = if (isCurrent) ArcadeGold else Color.White.copy(alpha = 0.18f)
    val bgColor = if (isCurrent) Color(0xFF253B6E) else Color(0xFF1B2C52)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(cellWidth)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(if (isCurrent) 2.dp else 1.dp, borderColor, RoundedCornerShape(10.dp))
            .padding(vertical = 3.dp, horizontal = 3.dp)
    ) {
        Text(
            text = frame.frameNumber.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = if (isCurrent) ArcadeGold else Color.White.copy(alpha = 0.55f),
            fontSize = 10.sp
        )
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier.fillMaxWidth()
        ) {
            val slots = if (isFinalFrame) 3 else 2
            for (rIdx in 0 until slots) {
                val sym = BowlingRulesEngine.formatRollSymbol(
                    frameNumber = frame.frameNumber,
                    rollIndex = rIdx,
                    rolls = frame.rolls,
                    totalFrames = totalFrames
                )
                val symColor = when (sym) {
                    "X" -> ArcadeCoral
                    "/" -> ArcadeAqua
                    else -> Color.White
                }
                Text(
                    text = sym.ifEmpty { "·" },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (sym.isEmpty()) Color.White.copy(alpha = 0.25f) else symColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 11.sp else 12.sp
                )
            }
        }
        Text(
            text = frame.cumulativeScore?.toString() ?: "",
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = if (compact) 12.sp else 14.sp,
            modifier = Modifier.height(if (compact) 16.dp else 19.dp)
        )
    }
}
