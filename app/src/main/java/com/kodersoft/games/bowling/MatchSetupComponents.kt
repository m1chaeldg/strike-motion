package com.kodersoft.games.bowling

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kodersoft.R
import com.kodersoft.core.model.AiSkillLevel
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.AvatarMood
import com.kodersoft.core.model.BallTheme
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.ChallengeDef
import com.kodersoft.core.model.CosmeticCatalog
import com.kodersoft.core.model.DifficultyLevel
import com.kodersoft.core.model.GameMode
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.MatchConfig
import com.kodersoft.core.model.ObstacleTier
import com.kodersoft.core.model.PlayerAvatar
import com.kodersoft.core.model.PlayerSetupDraft
import com.kodersoft.core.model.ProgressionSummary
import com.kodersoft.core.model.SpecialLaneDef
import com.kodersoft.core.model.WalletUiState
import com.kodersoft.core.ui.components.ArcadeActionButton
import com.kodersoft.core.ui.components.BowlingBallBadge
import com.kodersoft.core.ui.components.PlayerAvatarBadge
import com.kodersoft.core.ui.components.StylizedBowlerAvatar
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeCoralDark
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy
import com.kodersoft.core.ui.screens.BowlerProfileEditorDialog


@Composable
internal fun AssistToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ArcadeAqua
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
internal fun SpecialLaneCard(
    lane: SpecialLaneDef,
    selected: Boolean,
    unlocked: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) ArcadeNavy else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.5.dp else 1.5.dp,
            color = if (selected) ArcadeGold else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .width(172.dp)
            .alpha(if (unlocked) 1f else 0.58f)
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = unlocked, onClick = onClick)
            .testTag("setup_special_lane_${lane.id}")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (selected) ArcadeGold else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = lane.id,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) ArcadeNavy else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (!unlocked) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Locked lane",
                        tint = ArcadeCoral,
                        modifier = Modifier.size(15.dp)
                    )
                } else {
                    Text(
                        text = "${lane.obstacles.size} obs",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) ArcadeAqua else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = lane.name,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = lane.description,
                style = MaterialTheme.typography.bodySmall,
                color = if (selected) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun SetupSectionHeader(title: String, subtitle: String) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun SetupPillChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) ArcadeNavy else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.5.dp,
            color = if (selected) accentColor else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun PlayerSetupCard(
    draft: PlayerSetupDraft,
    cardLoadout: BowlerLoadout,
    isPrimaryBowler: Boolean,
    totalStars: Int,
    ownedCosmeticIds: Set<String>,
    allowAiToggle: Boolean,
    onEditProfile: () -> Unit,
    onNameChange: (String) -> Unit,
    onBallThemeChange: (BallTheme) -> Unit,
    onAvatarChange: (PlayerAvatar) -> Unit,
    onHandednessChange: (Handedness) -> Unit,
    onBumpersChange: (Boolean) -> Unit,
    onAiToggle: (Boolean, AiSkillLevel) -> Unit,
    onScanPlayer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(2.dp, draft.ballTheme.primaryColor.copy(alpha = 0.55f)),
        shadowElevation = 3.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                StylizedBowlerAvatar(
                    loadout = cardLoadout,
                    mood = if (draft.isAi) AvatarMood.COOL else AvatarMood.NEUTRAL,
                    size = 50.dp,
                    ringColor = draft.ballTheme.primaryColor,
                    modifier = if (!draft.isAi) {
                        Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onEditProfile)
                            .testTag("player_${draft.id}_edit_avatar")
                    } else Modifier
                )
                OutlinedTextField(
                    value = draft.name,
                    onValueChange = onNameChange,
                    singleLine = true,
                    label = { Text(if (draft.isAi) "AI Bot ${draft.id}" else "Bowler ${draft.id}") },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = draft.ballTheme.primaryColor,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("player_name_input_${draft.id}")
                )
                if (allowAiToggle) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (draft.isAi) ArcadeNavy else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.5.dp, if (draft.isAi) ArcadeMint else MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onAiToggle(!draft.isAi, draft.aiSkill) }
                            .testTag("player_${draft.id}_ai_toggle")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SmartToy,
                                contentDescription = "Toggle AI Bot",
                                tint = if (draft.isAi) ArcadeMint else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (draft.isAi) "AI" else "Human",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (draft.isAi) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (draft.isAi) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "AI Skill",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    AiSkillLevel.entries.forEach { skill ->
                        val active = draft.aiSkill == skill
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) ArcadeNavy else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (active) ArcadeMint else MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onAiToggle(true, skill) }
                                .testTag("player_${draft.id}_ai_skill_${skill.name}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = "${skill.shortLabel} (~${skill.targetAverage})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(10.dp))
                val stats = draft.profileStats
                val isMemorized = draft.calibration.hasBiometricSignature ||
                    (isPrimaryBowler && draft.calibration.isCalibrated)
                val statsLabel = if (stats.matchesPlayed > 0) {
                    "Best ${stats.highScore} â€¢ Avg ${stats.averageScore} â€¢ ${stats.wins}W"
                } else {
                    "Slot #${draft.id} Profile"
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = statsLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (stats.matchesPlayed > 0) ArcadeAqua else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isMemorized) ArcadeMint.copy(alpha = 0.16f) else ArcadeNavy,
                        border = BorderStroke(
                            1.dp,
                            if (isMemorized) ArcadeMint else ArcadeAqua.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onScanPlayer)
                            .testTag("player_${draft.id}_scan_profile_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Text(
                                text = if (isMemorized) "ID Saved âœ“" else "Scan ID",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isMemorized) ArcadeMint else ArcadeAqua,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ArcadeCoral.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ArcadeCoral.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onEditProfile)
                            .testTag("player_${draft.id}_customize_profile_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Text(
                                text = "Outfit & Stats",
                                style = MaterialTheme.typography.labelMedium,
                                color = ArcadeCoral,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
                if (!isPrimaryBowler) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = "Preset",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        PlayerAvatar.entries.filter { it != PlayerAvatar.ROBO }.forEach { avatar ->
                            PlayerAvatarBadge(
                                avatar = avatar,
                                size = 28.dp,
                                selected = draft.avatar == avatar,
                                onClick = { onAvatarChange(avatar) },
                                modifier = Modifier.testTag("player_${draft.id}_avatar_${avatar.name}")
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Ball",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                BallTheme.entries.forEach { theme ->
                    val unlocked = totalStars >= theme.requiredStars ||
                        ownedCosmeticIds.contains(CosmeticCatalog.ballCoinKey(theme))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.alpha(if (unlocked) 1f else 0.45f)
                    ) {
                        BowlingBallBadge(
                            theme = theme,
                            size = 28.dp,
                            selected = draft.ballTheme == theme,
                            onClick = { if (unlocked) onBallThemeChange(theme) },
                            modifier = Modifier.testTag("player_${draft.id}_ball_${theme.name}")
                        )
                        if (!unlocked) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ArcadeNavy.copy(alpha = 0.88f),
                                modifier = Modifier.align(Alignment.BottomCenter)
                            ) {
                                Text(
                                    text = "â˜…${theme.requiredStars}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArcadeGold,
                                    modifier = Modifier.padding(horizontal = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (!draft.isAi) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Handedness.entries.forEach { hand ->
                            val active = draft.handedness == hand
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) ArcadeNavy else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.5.dp,
                                    if (active) ArcadeAqua else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onHandednessChange(hand) }
                                    .testTag("player_${draft.id}_hand_${hand.name}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Text(
                                        text = if (hand == Handedness.RIGHT) "Right" else "Left",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Physics-aware AI â€¢ obstacle timing",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = if (draft.bumpersEnabled) ArcadeAqua else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Bumpers",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Switch(
                        checked = draft.bumpersEnabled,
                        onCheckedChange = onBumpersChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = ArcadeAqua
                        ),
                        modifier = Modifier.testTag("player_${draft.id}_bumpers_switch")
                    )
                }
            }
        }
    }
}
