package com.kodersoft.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kodersoft.R
import com.kodersoft.model.AvatarMood
import com.kodersoft.model.BalloonDifficulty
import com.kodersoft.model.BalloonPlayMode
import com.kodersoft.model.BalloonSetupConfig
import com.kodersoft.model.BalloonTheme
import com.kodersoft.model.BowlerLoadout
import com.kodersoft.ui.components.ArcadeActionButton
import com.kodersoft.ui.components.StylizedBowlerAvatar
import com.kodersoft.ui.theme.ArcadeAqua
import com.kodersoft.ui.theme.ArcadeBerry
import com.kodersoft.ui.theme.ArcadeCoral
import com.kodersoft.ui.theme.ArcadeCoralDark
import com.kodersoft.ui.theme.ArcadeGold
import com.kodersoft.ui.theme.ArcadeMint
import com.kodersoft.ui.theme.ArcadeNavy

@Composable
fun BalloonSetupScreen(
    config: BalloonSetupConfig,
    bowlerLoadout: BowlerLoadout,
    onBack: () -> Unit,
    onSelectPlayMode: (BalloonPlayMode) -> Unit,
    onSelectDifficulty: (BalloonDifficulty) -> Unit,
    onSelectTheme: (BalloonTheme) -> Unit,
    onSetRelayPlayerCount: (Int) -> Unit,
    onPlayerNameChange: (Int, String) -> Unit,
    onStartMatch: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Column(modifier = Modifier.widthIn(max = 640.dp)) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("balloon_setup_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.balloon_setup_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Family party balloon popper • Hands or Multi-Touch!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // How-to-Play Banner
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ArcadeNavy,
                    border = BorderStroke(1.5.dp, ArcadeGold.copy(alpha = 0.78f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = ArcadeGold.copy(alpha = 0.22f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.PanTool,
                                    contentDescription = null,
                                    tint = ArcadeGold,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Virtual Worlds OR Live Room AR on TV!",
                                style = MaterialTheme.typography.titleSmall,
                                color = ArcadeGold,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Wave hands or tap side-by-side! Pick Live Room AR below to put your real room & family right behind the balloons on phone & TV.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 1. Party Mode
                BalloonSectionLabel("Choose Party Mode")
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BalloonPlayMode.entries.forEach { mode ->
                        val selected = config.playMode == mode
                        val accent = when (mode) {
                            BalloonPlayMode.PARTY_BLITZ -> ArcadeCoral
                            BalloonPlayMode.FAMILY_RELAY -> ArcadeGold
                            BalloonPlayMode.TWO_PLAYER_VERSUS -> ArcadeAqua
                            BalloonPlayMode.COOP_FEVER -> ArcadeBerry
                            BalloonPlayMode.KIDS_ZEN -> ArcadeMint
                        }
                        val icon = when (mode) {
                            BalloonPlayMode.PARTY_BLITZ -> Icons.Filled.Timer
                            BalloonPlayMode.FAMILY_RELAY -> Icons.Filled.Groups
                            BalloonPlayMode.TWO_PLAYER_VERSUS -> Icons.Filled.TouchApp
                            BalloonPlayMode.COOP_FEVER -> Icons.Filled.Celebration
                            BalloonPlayMode.KIDS_ZEN -> Icons.Filled.ChildCare
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (selected) 2.5.dp else 1.5.dp,
                                color = if (selected) accent else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 64.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onSelectPlayMode(mode) }
                                .testTag("balloon_mode_${mode.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = mode.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (selected) {
                                    Surface(shape = CircleShape, color = accent) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "Selected",
                                            tint = ArcadeNavy,
                                            modifier = Modifier
                                                .padding(4.dp)
                                                .size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 2. Speed & Kid-Friendliness
                BalloonSectionLabel("Speed & Challenge")
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BalloonDifficulty.entries.forEach { diff ->
                        val selected = config.difficulty == diff
                        val tint = when (diff) {
                            BalloonDifficulty.GENTLE -> ArcadeMint
                            BalloonDifficulty.FUN -> ArcadeGold
                            BalloonDifficulty.TURBO -> ArcadeBerry
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) tint else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.5.dp,
                                if (selected) tint else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectDifficulty(diff) }
                                .testTag("balloon_diff_${diff.name.lowercase()}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = diff.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (selected) ArcadeNavy else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = config.difficulty.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 3. Party World & Live Room AR
                BalloonSectionLabel("Party World & Live Room AR")
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    BalloonTheme.entries.forEach { theme ->
                        val selected = config.theme == theme
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected && theme.isLiveCameraAr) {
                                ArcadeMint.copy(alpha = 0.16f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                if (selected) 2.5.dp else 1.5.dp,
                                if (selected) theme.accentColor else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectTheme(theme) }
                                .testTag("balloon_theme_${theme.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                if (theme.isLiveCameraAr) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(ArcadeMint)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Videocam,
                                            contentDescription = null,
                                            tint = ArcadeNavy,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Brush.verticalGradient(listOf(theme.skyTop, theme.groundTop)))
                                    )
                                }
                                Text(
                                    text = theme.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected || theme.isLiveCameraAr) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                if (config.theme.isLiveCameraAr) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Mirror AR puts your real room & family on screen and TV with balloons floating around you!",
                        style = MaterialTheme.typography.bodySmall,
                        color = ArcadeMint,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 4. Players Setup
                BalloonSectionLabel("Players")
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        if (config.playMode == BalloonPlayMode.FAMILY_RELAY) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Family Size:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                (2..4).forEach { count ->
                                    val selected = config.relayPlayerCount == count
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) ArcadeGold else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(
                                            1.5.dp,
                                            if (selected) ArcadeGold else MaterialTheme.colorScheme.outline
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onSetRelayPlayerCount(count) }
                                            .testTag("balloon_relay_count_$count")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = "${count}P",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (selected) ArcadeNavy else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        val visibleCount = when (config.playMode) {
                            BalloonPlayMode.FAMILY_RELAY -> config.relayPlayerCount.coerceIn(2, 4)
                            BalloonPlayMode.TWO_PLAYER_VERSUS -> 2
                            else -> 1
                        }
                        val slotColors = listOf(ArcadeCoral, ArcadeAqua, ArcadeGold, ArcadeMint)

                        for (idx in 0 until visibleCount) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                StylizedBowlerAvatar(
                                    loadout = if (idx == 0) bowlerLoadout else config.playerLoadouts.getOrElse(idx) { BowlerLoadout() },
                                    mood = AvatarMood.CHEER,
                                    size = 50.dp,
                                    ringColor = slotColors[idx % slotColors.size]
                                )
                                OutlinedTextField(
                                    value = config.playerNames.getOrElse(idx) { "Player ${idx + 1}" },
                                    onValueChange = { onPlayerNameChange(idx, it) },
                                    label = {
                                        Text(
                                            when {
                                                config.playMode == BalloonPlayMode.TWO_PLAYER_VERSUS && idx == 0 -> "Left Zone Player 1"
                                                config.playMode == BalloonPlayMode.TWO_PLAYER_VERSUS && idx == 1 -> "Right Zone Player 2"
                                                config.playMode == BalloonPlayMode.COOP_FEVER -> "Team Name"
                                                else -> "Player ${idx + 1} Name"
                                            }
                                        )
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("balloon_player_${idx + 1}_input")
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Special Balloons Legend
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = ArcadeGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Gold Star = +30 pts • Rainbow x5 = Mini Balloon Burst • Freeze = +5s Slow-Mo" +
                                if (config.difficulty.allowOopsBalloons && !config.playMode.isKidsZen) {
                                    " • Dodge Spiky Purple Oops!"
                                } else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                ArcadeActionButton(
                    text = stringResource(R.string.setup_start_balloon),
                    icon = Icons.Filled.PlayArrow,
                    containerColor = ArcadeCoral,
                    rimColor = ArcadeCoralDark,
                    onClick = onStartMatch,
                    testTagName = "balloon_start_match_button"
                )
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun BalloonSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground
    )
}
