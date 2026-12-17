package com.kodersoft.core.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kodersoft.R
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.AvatarMood
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.CelebrationCallout
import com.kodersoft.core.model.CosmeticCatalog
import com.kodersoft.core.model.MatchRewardSummary
import com.kodersoft.core.model.MotionTrackingState
import com.kodersoft.core.model.PlayerIdentityStatus
import com.kodersoft.core.model.PlayerMatchState
import com.kodersoft.core.model.RewardCalculator
import com.kodersoft.core.ui.components.ArcadeActionButton
import com.kodersoft.core.ui.components.BowlingBallBadge
import com.kodersoft.core.ui.components.OverheadHoldBadge
import com.kodersoft.core.ui.components.StylizedBowlerAvatar
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeAquaDark
import com.kodersoft.core.ui.theme.ArcadeBerry
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeCoralDark
import com.kodersoft.core.ui.theme.ArcadeCream
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy


@Composable
fun MatchCompleteOverlay(
    players: List<PlayerMatchState>,
    overheadProgress: Float,
    exitHomeProgress: Float = 0f,
    handsFreeEnabled: Boolean,
    isKnockout: Boolean = false,
    challengeSummary: String? = null,
    matchReward: MatchRewardSummary? = null,
    totalGiftTokens: Int = 0,
    isDisplayOnly: Boolean = false,
    onOpenProShop: () -> Unit = {},
    onShareScorecard: (() -> Unit)? = null,
    onOpenPlayHistory: (() -> Unit)? = null,
    onRematch: () -> Unit,
    onExitHome: () -> Unit
) {
    val ranked = if (isKnockout) {
        players.sortedWith(compareBy<PlayerMatchState> { it.isEliminated }.thenByDescending { it.totalScore })
    } else {
        players.sortedByDescending { it.totalScore }
    }
    val champion = ranked.firstOrNull()
    val hasPerfect300 = players.any { it.totalScore == 300 && it.frames.size == 10 }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(ArcadeNavy.copy(alpha = 0.84f))
            .padding(16.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(3.dp, ArcadeGold),
            shadowElevation = 14.dp,
            modifier = Modifier.widthIn(max = 500.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                if (champion != null) {
                    StylizedBowlerAvatar(
                        loadout = champion.loadout,
                        mood = AvatarMood.CHEER,
                        size = 78.dp,
                        ringColor = ArcadeGold
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = ArcadeGold,
                        modifier = Modifier.size(48.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = when {
                        challengeSummary != null -> challengeSummary
                        isKnockout && champion != null -> "${champion.name} Wins Knockout!"
                        champion != null -> "${champion.name} Wins!"
                        else -> "Match Complete!"
                    },
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Synced to Cloud & Hall of Fame",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Post-Match Rewards Breakdown (Strike Coins + Gift Token Meter)
                if (matchReward != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = ArcadeNavy,
                        border = BorderStroke(2.dp, ArcadeGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("podium_rewards_card")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = ArcadeGold, modifier = Modifier.size(22.dp))
                                    Text(
                                        text = "+${matchReward.totalCoinsEarned} Strike Coins",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ArcadeGold,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                if (matchReward.giftTokensEarned > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = ArcadeBerry
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                            Text(
                                                text = "+${matchReward.giftTokensEarned} GIFT TOKEN!",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }

                            val breakdownParts = buildList {
                                add("Match +${matchReward.baseCoins}")
                                if (matchReward.scoreCoins > 0) add("Score +${matchReward.scoreCoins}")
                                if (matchReward.marksBonusCoins > 0) add("Marks +${matchReward.marksBonusCoins}")
                                if (matchReward.challengeBonusCoins > 0) add("Challenge +${matchReward.challengeBonusCoins}")
                                if (matchReward.dailyStreakBonusCoins > 0) add("Day ${matchReward.newDailyStreak} Streak +${matchReward.dailyStreakBonusCoins}")
                            }
                            Text(
                                text = breakdownParts.joinToString(" â€¢ "),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.84f)
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Gift Meter (+${matchReward.rewardPointsAdded} pts)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ArcadeMint
                                    )
                                    Text(
                                        text = "${matchReward.rewardPointsAfter}/${RewardCalculator.POINTS_PER_GIFT_TOKEN}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (matchReward.rewardPointsAfter / RewardCalculator.POINTS_PER_GIFT_TOKEN.toFloat()).coerceIn(0f, 1f) },
                                    color = ArcadeMint,
                                    trackColor = Color.White.copy(alpha = 0.16f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            }

                            if (totalGiftTokens > 0) {
                                Button(
                                    onClick = onOpenProShop,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ArcadeBerry,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("podium_open_gift_button")
                                ) {
                                    Icon(Icons.Filled.Redeem, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Open Mystery Gift ($totalGiftTokens Ready!)",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                ranked.forEachIndexed { idx, p ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (idx == 0) ArcadeGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.5.dp,
                            if (idx == 0) ArcadeGold else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (p.isEliminated) "OUT" else "#${idx + 1}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (p.isEliminated) ArcadeCoral else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                StylizedBowlerAvatar(
                                    loadout = p.loadout,
                                    mood = if (idx == 0) AvatarMood.CHEER else AvatarMood.NEUTRAL,
                                    size = 34.dp,
                                    ringColor = p.ballTheme.primaryColor
                                )
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = p.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (p.usedBumpersInMatch || p.bumpersEnabled) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = ArcadeAqua.copy(alpha = 0.20f)
                                            ) {
                                                Text(
                                                    text = "bumpers",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "${p.strikes}X â€¢ ${p.spares}/",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = p.totalScore.toString(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = ArcadeCoral,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (handsFreeEnabled) {
                    HandsFreePostGamePrompt(
                        overheadProgress = overheadProgress,
                        exitHomeProgress = exitHomeProgress
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                if (!isDisplayOnly) {
                    if (onShareScorecard != null) {
                        OutlinedButton(
                            onClick = onShareScorecard,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                1.5.dp,
                                if (hasPerfect300) ArcadeGold else ArcadeAqua
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("podium_share_scorecard_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = null,
                                tint = if (hasPerfect300) ArcadeGold else ArcadeAqua,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (hasPerfect300) "Share Perfect 300 Scorecard!" else "Share Match Scorecard",
                                color = if (hasPerfect300) ArcadeGold else MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    if (onOpenPlayHistory != null) {
                        OutlinedButton(
                            onClick = onOpenPlayHistory,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.5.dp, ArcadeMint),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("podium_play_history_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = ArcadeMint,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "View Play History & Stats",
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ArcadeActionButton(
                            text = "Rematch",
                            icon = Icons.Filled.Replay,
                            containerColor = ArcadeCoral,
                            rimColor = ArcadeCoralDark,
                            onClick = onRematch,
                            testTagName = "podium_rematch_button",
                            modifier = Modifier.weight(1f)
                        )
                        ArcadeActionButton(
                            text = "Home",
                            icon = Icons.Filled.Home,
                            containerColor = ArcadeAqua,
                            rimColor = ArcadeAquaDark,
                            onClick = onExitHome,
                            testTagName = "podium_home_button",
                            modifier = Modifier.weight(0.85f)
                        )
                    }
                } else if (!handsFreeEnabled) {
                    Text(
                        text = "Use Phone Controller to Rematch, Share Scorecard, or Return Home",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArcadeAqua,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun HandsFreePostGamePrompt(
    overheadProgress: Float,
    exitHomeProgress: Float,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        OverheadHoldBadge(
            progress = overheadProgress,
            label = "Raise hand(s) overhead for Rematch"
        )
        OverheadHoldBadge(
            progress = exitHomeProgress,
            label = "Hold arms wide (T-Pose) to Exit Home"
        )
    }
}

@Composable
fun PauseMenuOverlay(
    player: PlayerMatchState,
    settings: AppSettings,
    isTouchMode: Boolean,
    bumpersLockedReason: String? = null,
    onResume: () -> Unit,
    onToggleBumpers: () -> Unit,
    onToggleHandedness: () -> Unit,
    onFlipCamera: () -> Unit,
    onToggleTouchMode: () -> Unit,
    onOpenCalibration: () -> Unit,
    onOpenSettings: () -> Unit,
    onExitHome: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(ArcadeNavy.copy(alpha = 0.78f))
            .padding(20.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(3.dp, ArcadeAqua),
            modifier = Modifier.widthIn(max = 420.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(22.dp)
            ) {
                Text(
                    text = "Match Controls",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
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
                                Icon(Icons.Filled.Shield, contentDescription = null, tint = ArcadeAqua)
                                Column {
                                    Text(
                                        "${player.name}'s Bumpers",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (bumpersLockedReason != null) {
                                        Text(
                                            text = bumpersLockedReason,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ArcadeCoral
                                        )
                                    }
                                }
                            }
                            Switch(
                                checked = player.bumpersEnabled,
                                enabled = bumpersLockedReason == null && !player.isAi,
                                onCheckedChange = { onToggleBumpers() },
                                colors = SwitchDefaults.colors(checkedTrackColor = ArcadeAqua),
                                modifier = Modifier.testTag("pause_bumpers_switch")
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = ArcadeCoral)
                                Text("Throwing Arm", style = MaterialTheme.typography.titleSmall, color = ArcadeNavy)
                            }
                            OutlinedButton(
                                onClick = onToggleHandedness,
                                modifier = Modifier.testTag("pause_hand_button")
                            ) {
                                Text(player.handedness.label)
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onFlipCamera,
                        colors = ButtonDefaults.buttonColors(containerColor = ArcadeNavy),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_flip_camera_button")
                    ) {
                        Icon(Icons.Filled.Cameraswitch, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(settings.cameraLens.label, maxLines = 1)
                    }
                    Button(
                        onClick = onToggleTouchMode,
                        colors = ButtonDefaults.buttonColors(containerColor = ArcadeAqua),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_toggle_touch_button")
                    ) {
                        Icon(
                            if (isTouchMode) Icons.Filled.Videocam else Icons.Filled.TouchApp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isTouchMode) "Camera" else "Touch", maxLines = 1)
                    }
                }

                ArcadeActionButton(
                    text = "Resume Match",
                    icon = Icons.Filled.PlayArrow,
                    containerColor = ArcadeCoral,
                    rimColor = ArcadeCoralDark,
                    onClick = onResume,
                    testTagName = "pause_resume_button"
                )

                OutlinedButton(
                    onClick = onOpenCalibration,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_calibrate_button")
                ) {
                    Text(if (settings.calibration.isCalibrated) "Recalibrate Body & Stance" else "Calibrate Body & Stance")
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onOpenSettings,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_settings_button")
                    ) {
                        Text("TV Settings")
                    }
                    OutlinedButton(
                        onClick = onExitHome,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_exit_button")
                    ) {
                        Text("Exit Match", color = ArcadeCoral)
                    }
                }
            }
        }
    }
}
