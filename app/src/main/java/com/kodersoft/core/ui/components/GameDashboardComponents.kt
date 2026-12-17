package com.kodersoft.core.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kodersoft.R
import com.kodersoft.games.registry.DashboardBackgroundTheme
import com.kodersoft.games.registry.GameDashboardItem
import com.kodersoft.games.registry.GameId
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy
import kotlin.math.cos
import kotlin.math.sin

data class MotionHitTarget(
    val id: String,
    val gameId: GameId? = null,
    val boundsInRoot: Rect,
    val onTrigger: () -> Unit,
    val token: Any = Unit
)

@Composable
fun Modifier.registerMotionTarget(
    id: String,
    gameId: GameId? = null,
    targets: MutableMap<String, MotionHitTarget>,
    onTrigger: () -> Unit
): Modifier {
    val token = remember { Any() }
    DisposableEffect(id, targets) {
        onDispose {
            if (targets[id]?.token === token) {
                targets.remove(id)
            }
        }
    }
    return this.onGloballyPositioned { coords ->
        if (coords.isAttached) {
            targets[id] = MotionHitTarget(
                id = id,
                gameId = gameId,
                boundsInRoot = coords.boundsInRoot(),
                onTrigger = onTrigger,
                token = token
            )
        }
    }
}

fun GameId.legacyHomeTestTag(): String = when (this) {
    GameId.BOWLING -> "home_play_button"
    GameId.COURT -> "home_play_court_button"
    GameId.SOCCER -> "home_play_soccer_button"
    GameId.BALLOON -> "home_play_balloon_button"
    GameId.JUGLR -> "home_play_juglr_button"
    GameId.AIR_SLASH -> "home_play_airslash_button"
    GameId.PADDLE_SMASH -> "home_play_paddlesmash_button"
    GameId.BLADE_ORCHARD -> "home_play_blade_orchard_button"
    GameId.BONK_BURROW -> "home_play_bonk_burrow_button"
    GameId.NET_GUARDIAN -> "home_play_net_guardian_button"
    GameId.BARNYARD_BLITZ -> "home_play_barnyard_blitz_button"
    GameId.REFLEX_LAB -> "home_play_reflex_lab_button"
    GameId.QUIVER_QUEST -> "home_play_quiver_quest_button"
    GameId.SKETCH_INVADERS -> "home_play_sketch_invaders_button"
    GameId.MAZE_CHOMPER -> "home_play_maze_chomper_button"
    GameId.CLANK_BRAWLERS -> "home_play_clank_brawlers_button"
    GameId.HOOP_STREAK -> "home_play_hoop_streak_button"
    GameId.SLUGGER_DERBY -> "home_play_slugger_derby_button"
    GameId.SKY_GLIDER -> "home_play_sky_glider_button"
    GameId.POSE_MIMIC -> "home_play_pose_mimic_button"
    GameId.FLAME_HOP -> "home_play_flame_hop_button"
    GameId.FOUR_IN_A_ROW -> "home_play_four_in_a_row_button"
    GameId.CHOMP_FRENZY -> "home_play_chomp_frenzy_button"
    GameId.JUMP_TRIVIA -> "home_play_jump_trivia_button"
    GameId.SWIPE_2048 -> "home_play_swipe_2048_button"
    GameId.CONSTELLATION_MATCH -> "home_play_constellation_match_button"
    GameId.SKY_ALPHABET -> "home_play_sky_alphabet_button"
    GameId.PUDDLE_HOPPER -> "home_play_puddle_hopper_button"
}

@Composable
fun DashboardAtmosphericBackground(
    theme: DashboardBackgroundTheme,
    isMotionCameraActive: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "bg_glow")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283185f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bg_pulse"
    )

    Box(modifier = modifier.fillMaxSize()) {
        when (theme) {
            DashboardBackgroundTheme.ARCADE_LOUNGE -> {
                Image(
                    painter = painterResource(id = R.drawable.img_dashboard_bg_lounge),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF0B1429).copy(alpha = 0.72f),
                                    Color(0xFF101E3A).copy(alpha = 0.56f),
                                    Color(0xFF091122).copy(alpha = 0.86f)
                                )
                            )
                        )
                )
            }
            DashboardBackgroundTheme.STADIUM_NIGHT -> {
                Image(
                    painter = painterResource(id = R.drawable.img_dashboard_bg_stadium),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF091225).copy(alpha = 0.74f),
                                    Color(0xFF122342).copy(alpha = 0.52f),
                                    Color(0xFF091122).copy(alpha = 0.88f)
                                )
                            )
                        )
                )
            }
            DashboardBackgroundTheme.COSMIC_NEON -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFF091024), Color(0xFF142447), Color(0xFF0A1328))
                        )
                    )
                    val cx1 = size.width * (0.25f + 0.08f * cos(pulse))
                    val cy1 = size.height * (0.22f + 0.06f * sin(pulse))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(ArcadeAqua.copy(alpha = 0.24f), Color.Transparent),
                            center = Offset(cx1, cy1),
                            radius = size.maxDimension * 0.45f
                        ),
                        radius = size.maxDimension * 0.45f,
                        center = Offset(cx1, cy1)
                    )
                    val cx2 = size.width * (0.78f - 0.07f * sin(pulse))
                    val cy2 = size.height * (0.72f + 0.05f * cos(pulse))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(ArcadeCoral.copy(alpha = 0.20f), Color.Transparent),
                            center = Offset(cx2, cy2),
                            radius = size.maxDimension * 0.45f
                        ),
                        radius = size.maxDimension * 0.45f,
                        center = Offset(cx2, cy2)
                    )
                    // Subtle arcade horizon perspective lines
                    val horizonY = size.height * 0.65f
                    val step = size.width / 8f
                    for (i in -4..12) {
                        drawLine(
                            color = ArcadeAqua.copy(alpha = 0.08f),
                            start = Offset(size.width * 0.5f + (i - 4) * step * 0.35f, horizonY),
                            end = Offset(i * step, size.height),
                            strokeWidth = 1.5f
                        )
                    }
                    for (j in 0..5) {
                        val t = j / 5f
                        val y = horizonY + (size.height - horizonY) * (t * t)
                        drawLine(
                            color = ArcadeAqua.copy(alpha = 0.07f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.5f
                        )
                    }
                }
            }
            DashboardBackgroundTheme.LIVE_CAMERA -> {
                // When live camera is active behind the dashboard, apply a dark frosted scrim;
                // otherwise fall back gracefully to the arcade lounge backdrop.
                if (!isMotionCameraActive) {
                    Image(
                        painter = painterResource(id = R.drawable.img_dashboard_bg_lounge),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF0A1328).copy(alpha = if (isMotionCameraActive) 0.58f else 0.78f),
                                    Color(0xFF0E1B36).copy(alpha = if (isMotionCameraActive) 0.48f else 0.72f),
                                    Color(0xFF081020).copy(alpha = if (isMotionCameraActive) 0.78f else 0.90f)
                                )
                            )
                        )
                )
            }
        }
    }
}

@Composable
fun GameSpotlightTileCard(
    item: GameDashboardItem,
    isHero: Boolean,
    isHovered: Boolean,
    dwellProgress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isHovered) 1.02f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "tile_hover_scale"
    )
    val entry = item.entry
    val borderColor = when {
        isHovered -> ArcadeGold
        item.isMostPlayed -> ArcadeGold.copy(alpha = 0.9f)
        else -> entry.primaryColor.copy(alpha = 0.55f)
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = ArcadeNavy.copy(alpha = 0.88f),
        border = BorderStroke(if (isHovered) 3.dp else 2.dp, borderColor),
        shadowElevation = if (isHovered) 12.dp else 6.dp,
        modifier = modifier
            .scale(scale)
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag(entry.id.legacyHomeTestTag())
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            entry.primaryColor.copy(alpha = if (isHero) 0.34f else 0.22f),
                            ArcadeNavy.copy(alpha = 0.92f),
                            entry.rimColor.copy(alpha = 0.26f)
                        )
                    )
                )
                .padding(horizontal = 18.dp, vertical = if (isHero) 18.dp else 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(if (isHero) 68.dp else 56.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(entry.primaryColor, entry.rimColor)
                            )
                        )
                ) {
                    Icon(
                        imageVector = entry.icon,
                        contentDescription = null,
                        tint = entry.contentColor,
                        modifier = Modifier.size(if (isHero) 36.dp else 30.dp)
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (item.isMostPlayed) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ArcadeGold
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Whatshot,
                                        contentDescription = null,
                                        tint = ArcadeNavy,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "MOST PLAYED",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ArcadeNavy,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = entry.category.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArcadeAqua,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.10f)
                        ) {
                            Text(
                                text = if (item.playCount > 0) "${item.playCount} Plays" else entry.playerCapacityLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = entry.title,
                        style = if (isHero) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isHero) entry.subtitle else "${item.highlightStat} • ${entry.controlHint}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = if (isHero) 2 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(contentAlignment = Alignment.Center) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = entry.primaryColor,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Play ${entry.title}",
                                tint = entry.contentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (isHovered && dwellProgress > 0.05f) "${(dwellProgress * 100).toInt()}%" else "Play",
                                style = MaterialTheme.typography.labelLarge,
                                color = entry.contentColor,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GameGridTileCard(
    item: GameDashboardItem,
    isHovered: Boolean,
    dwellProgress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isHovered) 1.03f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "grid_hover_scale"
    )
    val entry = item.entry

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ArcadeNavy.copy(alpha = 0.90f),
        border = BorderStroke(
            if (isHovered) 3.dp else 1.8.dp,
            if (isHovered) ArcadeGold else if (item.isMostPlayed) ArcadeGold.copy(alpha = 0.85f) else entry.primaryColor.copy(alpha = 0.55f)
        ),
        shadowElevation = if (isHovered) 12.dp else 5.dp,
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag(entry.id.legacyHomeTestTag())
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            entry.primaryColor.copy(alpha = 0.28f),
                            ArcadeNavy.copy(alpha = 0.96f)
                        )
                    )
                )
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(entry.primaryColor)
                ) {
                    Icon(
                        imageVector = entry.icon,
                        contentDescription = null,
                        tint = entry.contentColor,
                        modifier = Modifier.size(28.dp)
                    )
                }

                if (item.isMostPlayed) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ArcadeGold
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = ArcadeNavy, modifier = Modifier.size(12.dp))
                            Text(
                                text = "#1",
                                style = MaterialTheme.typography.labelSmall,
                                color = ArcadeNavy,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = if (item.playCount > 0) "${item.playCount}x" else entry.playerCapacityLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.highlightStat,
                    style = MaterialTheme.typography.bodySmall,
                    color = ArcadeAqua,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Videocam,
                        contentDescription = null,
                        tint = ArcadeMint,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = entry.controlHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isHovered && dwellProgress > 0.05f) {
                    Text(
                        text = "${(dwellProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = ArcadeGold,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
fun GameListRowCard(
    item: GameDashboardItem,
    isHovered: Boolean,
    dwellProgress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val entry = item.entry
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ArcadeNavy.copy(alpha = 0.88f),
        border = BorderStroke(
            if (isHovered) 2.5.dp else 1.5.dp,
            if (isHovered) ArcadeGold else if (item.isMostPlayed) ArcadeGold.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.16f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(entry.id.legacyHomeTestTag())
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(entry.primaryColor)
            ) {
                Icon(
                    imageVector = entry.icon,
                    contentDescription = null,
                    tint = entry.contentColor,
                    modifier = Modifier.size(26.dp)
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.isMostPlayed) {
                        Surface(shape = RoundedCornerShape(6.dp), color = ArcadeGold) {
                            Text(
                                text = "TOP",
                                style = MaterialTheme.typography.labelSmall,
                                color = ArcadeNavy,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "${entry.playerCapacityLabel} • ${item.highlightStat} • ${item.playCount} plays",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.74f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (entry.supportsTvCast) {
                    Icon(
                        imageVector = Icons.Filled.Tv,
                        contentDescription = null,
                        tint = ArcadeAqua,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = entry.primaryColor,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = if (isHovered && dwellProgress > 0.05f) "${(dwellProgress * 100).toInt()}%" else "Play",
                            style = MaterialTheme.typography.labelMedium,
                            color = entry.contentColor,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MotionAirCursorOverlay(
    cursorX: Float,
    cursorY: Float,
    isHandTracked: Boolean,
    isHoveringTarget: Boolean,
    dwellProgress: Float,
    bothHandsOverheadProgress: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        if (!isHandTracked) return@Canvas
        val cx = (cursorX.coerceIn(0f, 1f)) * size.width
        val cy = (cursorY.coerceIn(0f, 1f)) * size.height
        val center = Offset(cx, cy)

        val ringColor = when {
            bothHandsOverheadProgress > 0.05f -> ArcadeMint
            isHoveringTarget -> ArcadeGold
            else -> ArcadeAqua
        }

        // Outer soft halo
        drawCircle(
            color = ringColor.copy(alpha = 0.22f),
            radius = if (isHoveringTarget) 44f else 32f,
            center = center
        )

        // Dwell selection progress arc
        val activeProgress = maxOf(dwellProgress, bothHandsOverheadProgress)
        if (activeProgress > 0.02f) {
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * activeProgress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(cx - 34f, cy - 34f),
                size = androidx.compose.ui.geometry.Size(68f, 68f),
                style = Stroke(width = 6.5f, cap = StrokeCap.Round)
            )
        } else {
            drawCircle(
                color = ringColor.copy(alpha = 0.75f),
                radius = 26f,
                center = center,
                style = Stroke(
                    width = 3f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            )
        }

        // Inner pointer dot
        drawCircle(color = Color.White, radius = 10f, center = center)
        drawCircle(color = ringColor, radius = 6f, center = center)
    }
}
