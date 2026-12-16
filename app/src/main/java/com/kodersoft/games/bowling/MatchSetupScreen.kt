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
fun MatchSetupScreen(
    drafts: List<PlayerSetupDraft>,
    matchConfig: MatchConfig,
    specialLanes: List<SpecialLaneDef>,
    progression: ProgressionSummary,
    wallet: WalletUiState,
    bowlerLoadout: BowlerLoadout,
    settings: AppSettings,
    onBack: () -> Unit,
    onOpenProShop: () -> Unit,
    onSelectMode: (GameMode) -> Unit,
    onSelectDifficulty: (DifficultyLevel) -> Unit,
    onSelectSpecialLane: (String) -> Unit,
    onSelectChallenge: (ChallengeDef) -> Unit,
    onToggleAimMagnet: (Boolean) -> Unit,
    onToggleReleaseForgiveness: (Boolean) -> Unit,
    onToggleTrackingGrace: (Boolean) -> Unit,
    onToggleSpinDamping: (Boolean) -> Unit,
    onSetPlayerCount: (Int) -> Unit,
    onToggleSoloAi: (AiSkillLevel) -> Unit,
    onNameChange: (Int, String) -> Unit,
    onBallThemeChange: (Int, BallTheme) -> Unit,
    onAvatarChange: (Int, PlayerAvatar) -> Unit,
    onHandednessChange: (Int, Handedness) -> Unit,
    onBumpersChange: (Int, Boolean) -> Unit,
    onAiToggle: (Int, Boolean, AiSkillLevel) -> Unit,
    onUpdatePlayerLoadout: (Int, BowlerLoadout) -> Unit,
    onScanPlayer: (Int) -> Unit = {},
    onClearPlayerCalibration: (Int) -> Unit = {},
    onStartMatch: () -> Unit
) {
    var showAssistPanel by remember { mutableStateOf(false) }
    var editingProfileSlotId by remember { mutableStateOf<Int?>(null) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surfaceVariant)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val isWide = maxWidth >= 660.dp
        val selectedLane = specialLanes.firstOrNull { it.id == matchConfig.selectedSpecialLaneId }

        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("setup_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.setup_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    val detailText = when (matchConfig.mode) {
                        GameMode.SPECIAL -> "${matchConfig.mode.label} • ${selectedLane?.id ?: "B1"} ${selectedLane?.name ?: ""}"
                        GameMode.CHALLENGE -> "${matchConfig.mode.label} • ${matchConfig.selectedChallenge.title}"
                        else -> "${matchConfig.mode.label} • ${matchConfig.difficulty.label} • ${matchConfig.difficulty.trajectoryPreview.label}"
                    }
                    Text(
                        text = detailText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ArcadeGold
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "Total Stars",
                            tint = ArcadeNavy,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${progression.totalStars}",
                            style = MaterialTheme.typography.labelLarge,
                            color = ArcadeNavy,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
            ) {
                // 1. Game Mode (all 6 modes)
                SetupSectionHeader(title = "Game Mode", subtitle = matchConfig.mode.subtitle)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    GameMode.entries.forEach { mode ->
                        val selected = matchConfig.mode == mode
                        SetupPillChip(
                            label = mode.label,
                            selected = selected,
                            accentColor = ArcadeCoral,
                            onClick = { onSelectMode(mode) },
                            tag = "setup_mode_${mode.name}"
                        )
                    }
                }

                // 2. Difficulty Preset + Expandable 4-Toggle Assist Panel
                SetupSectionHeader(title = "Difficulty Preset", subtitle = matchConfig.difficulty.subtitle)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    DifficultyLevel.entries.forEach { diff ->
                        val selected = matchConfig.difficulty == diff
                        val accent = when (diff) {
                            DifficultyLevel.EASY -> ArcadeMint
                            DifficultyLevel.NORMAL -> ArcadeAqua
                            DifficultyLevel.HARD -> ArcadeCoral
                        }
                        SetupPillChip(
                            label = diff.label,
                            selected = selected,
                            accentColor = accent,
                            onClick = { onSelectDifficulty(diff) },
                            tag = "setup_difficulty_${diff.name}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                val assist = matchConfig.assistConfig
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showAssistPanel = !showAssistPanel }
                                .padding(vertical = 4.dp)
                                .testTag("setup_toggle_assist_panel")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = null,
                                    tint = ArcadeAqua,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "Aim & Swing Assists",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Magnet ${String.format("%.1f°", assist.effectiveAimMagnetDeg)} • Release ±${assist.effectiveReleaseWindowMs}ms • Grace ${assist.effectiveTrackingGraceMs}ms • Spin ${(assist.effectiveSpinScale * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (showAssistPanel) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = if (showAssistPanel) "Collapse assists" else "Expand assists",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        AnimatedVisibility(visible = showAssistPanel) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 10.dp)
                            ) {
                                AssistToggleRow(
                                    title = "Aim Magnet (max ${String.format("%.1f°", assist.aimMagnetMaxDeg)})",
                                    subtitle = "Gently nudges shots passing within 6 cm of the strike pocket",
                                    checked = assist.aimMagnetEnabled,
                                    onCheckedChange = onToggleAimMagnet,
                                    tag = "setup_assist_aim_magnet"
                                )
                                AssistToggleRow(
                                    title = "Release Forgiveness (±${assist.releaseWindowMs} ms)",
                                    subtitle = "Accepts wrist release smoothly around peak swing speed",
                                    checked = assist.releaseForgivenessEnabled,
                                    onCheckedChange = onToggleReleaseForgiveness,
                                    tag = "setup_assist_release_window"
                                )
                                AssistToggleRow(
                                    title = "Tracking-Loss Grace (${assist.trackingGraceMs} ms)",
                                    subtitle = "Holds last pose briefly if camera landmarks flicker",
                                    checked = assist.trackingGraceEnabled,
                                    onCheckedChange = onToggleTrackingGrace,
                                    tag = "setup_assist_tracking_grace"
                                )
                                AssistToggleRow(
                                    title = "Spin Damping (${(assist.spinScale * 100).toInt()}% scale)",
                                    subtitle = "Tames wild wrist twists so shots stay on the maple",
                                    checked = assist.spinDampingEnabled,
                                    onCheckedChange = onToggleSpinDamping,
                                    tag = "setup_assist_spin_damping"
                                )
                            }
                        }
                    }
                }

                // 3. Mode-Specific Selector
                when (matchConfig.mode) {
                    GameMode.SPECIAL -> {
                        SetupSectionHeader(
                            title = "Choose a Special Lane",
                            subtitle = "10★ unlocks Intermediate • 25★ unlocks Advanced • 3 s preview before play"
                        )
                        val tiers = listOf(ObstacleTier.BEGINNER, ObstacleTier.INTERMEDIATE, ObstacleTier.ADVANCED)
                        tiers.forEach { tier ->
                            val tierLanes = specialLanes.filter { it.tier == tier }
                            if (tierLanes.isNotEmpty()) {
                                val unlocked = progression.totalStars >= tier.requiredStars
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = tier.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    if (!unlocked) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = ArcadeCoral.copy(alpha = 0.16f)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Lock,
                                                    contentDescription = "Tier locked",
                                                    tint = ArcadeCoral,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = "Unlock at ★${tier.requiredStars}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ArcadeCoral,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    } else {
                                        Text(
                                            text = tier.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    tierLanes.forEach { lane ->
                                        val isSelected = matchConfig.selectedSpecialLaneId == lane.id
                                        SpecialLaneCard(
                                            lane = lane,
                                            selected = isSelected,
                                            unlocked = unlocked,
                                            onClick = { onSelectSpecialLane(lane.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    GameMode.CHALLENGE -> {
                        SetupSectionHeader(
                            title = "Select Skill Challenge",
                            subtitle = "Complete goals for bonus Stars & +65 Strike Coins"
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ChallengeDef.entries.forEach { ch ->
                                val selected = matchConfig.selectedChallenge == ch
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) ArcadeNavy else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.5.dp,
                                        color = if (selected) ArcadeGold else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onSelectChallenge(ch) }
                                        .testTag("setup_challenge_${ch.id}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.padding(14.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.EmojiEvents,
                                                contentDescription = null,
                                                tint = ArcadeGold,
                                                modifier = Modifier.size(24.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = ch.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = ch.description,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (selected) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = ArcadeGold
                                        ) {
                                            Text(
                                                text = "+${ch.starsReward}★",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = ArcadeNavy,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    GameMode.KNOCKOUT -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ArcadeNavy,
                            border = BorderStroke(1.5.dp, ArcadeGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Party Knockout Rules (2–6 Players)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ArcadeGold,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Every 3-frame round, the lowest score is eliminated until one bowler stands! Rounds alternate between Standard and Special obstacle lanes.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                        }
                    }

                    else -> {}
                }

                // 4. Compact Active Alley & Pin Appearance Banner -> Pro Shop
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(settings.selectedLaneTheme.laneLight)
                                    .padding(6.dp)
                                    .clip(CircleShape)
                                    .background(settings.selectedPinSetTheme.stripeColor)
                            )
                            Column {
                                Text(
                                    text = "${settings.selectedLaneTheme.displayName} • ${settings.selectedPinSetTheme.displayName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Customize lane, pins & bowler look in Pro Shop",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = onOpenProShop,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("setup_open_pro_shop_button")
                        ) {
                            Icon(Icons.Filled.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Style")
                        }
                    }
                }

                // 5. Players & Quick AI Bot Picker
                val isSingleBowlerMode = matchConfig.mode == GameMode.PRACTICE || matchConfig.mode == GameMode.CHALLENGE
                if (!isSingleBowlerMode) {
                    val countRange = if (matchConfig.mode == GameMode.KNOCKOUT) 2..6 else 1..6
                    SetupSectionHeader(
                        title = if (matchConfig.mode == GameMode.KNOCKOUT) "Players (2–6 Knockout)" else "Players (1–6 Pass & Play)",
                        subtitle = "Mix kids (bumpers ON), adults (bumpers OFF), and AI bots"
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        countRange.forEach { count ->
                            val selected = drafts.size == count
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) ArcadeNavy else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.5.dp,
                                    color = if (selected) ArcadeCoral else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSetPlayerCount(count) }
                                    .testTag("setup_player_count_$count")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${count}P",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Quick 1v1 AI Bot Opponent Row (48dp chips)
                    val currentAi = drafts.firstOrNull { it.isAi }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SmartToy,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Quick Bot:",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                        AiSkillLevel.entries.forEach { skill ->
                            val active = currentAi?.aiSkill == skill
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) ArcadeMint else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.5.dp,
                                    if (active) ArcadeNavy else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onToggleSoloAi(skill) }
                                    .testTag("setup_quick_ai_${skill.name}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Text(
                                        text = "${skill.shortLabel} (~${skill.targetAverage})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) ArcadeNavy else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // 6. Player Roster Cards
                val visibleDrafts = if (isSingleBowlerMode) drafts.take(1) else drafts
                if (isWide) {
                    visibleDrafts.chunked(2).forEach { pair ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            pair.forEach { draft ->
                                val cardLoadout = when {
                                    draft.isAi -> CosmeticCatalog.presetLoadoutForPlayer(draft.avatar, true)
                                    draft.id == 1 -> bowlerLoadout
                                    else -> draft.loadout
                                }
                                PlayerSetupCard(
                                    draft = draft.copy(loadout = cardLoadout),
                                    cardLoadout = cardLoadout,
                                    isPrimaryBowler = draft.id == 1 && !draft.isAi,
                                    totalStars = progression.totalStars,
                                    ownedCosmeticIds = wallet.ownedCosmeticIds,
                                    allowAiToggle = !isSingleBowlerMode && visibleDrafts.size > 1,
                                    onEditProfile = { editingProfileSlotId = draft.id },
                                    onNameChange = { onNameChange(draft.id, it) },
                                    onBallThemeChange = { onBallThemeChange(draft.id, it) },
                                    onAvatarChange = { onAvatarChange(draft.id, it) },
                                    onHandednessChange = { onHandednessChange(draft.id, it) },
                                    onBumpersChange = { onBumpersChange(draft.id, it) },
                                    onAiToggle = { isAi, skill -> onAiToggle(draft.id, isAi, skill) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                } else {
                    visibleDrafts.forEach { draft ->
                        val cardLoadout = when {
                            draft.isAi -> CosmeticCatalog.presetLoadoutForPlayer(draft.avatar, true)
                            draft.id == 1 -> bowlerLoadout
                            else -> draft.loadout
                        }
                        PlayerSetupCard(
                            draft = draft.copy(loadout = cardLoadout),
                            cardLoadout = cardLoadout,
                            isPrimaryBowler = draft.id == 1 && !draft.isAi,
                            totalStars = progression.totalStars,
                            ownedCosmeticIds = wallet.ownedCosmeticIds,
                            allowAiToggle = !isSingleBowlerMode && visibleDrafts.size > 1,
                            onEditProfile = { editingProfileSlotId = draft.id },
                            onNameChange = { onNameChange(draft.id, it) },
                            onBallThemeChange = { onBallThemeChange(draft.id, it) },
                            onAvatarChange = { onAvatarChange(draft.id, it) },
                            onHandednessChange = { onHandednessChange(draft.id, it) },
                            onBumpersChange = { onBumpersChange(draft.id, it) },
                            onAiToggle = { isAi, skill -> onAiToggle(draft.id, isAi, skill) },
                            onScanPlayer = { onScanPlayer(draft.id) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
            }

            Surface(
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.96f),
                shadowElevation = 8.dp
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    val ctaLabel = when (matchConfig.mode) {
                        GameMode.PRACTICE -> "Start Practice & Drills"
                        GameMode.QUICK_5 -> "Start Quick 5-Frame"
                        GameMode.SPECIAL -> "Bowl ${selectedLane?.id ?: "Special Lane"}"
                        GameMode.KNOCKOUT -> "Start ${drafts.size}P Knockout"
                        GameMode.CHALLENGE -> "Start ${matchConfig.selectedChallenge.title}"
                        GameMode.STANDARD -> stringResource(R.string.setup_start_bowling)
                    }
                    ArcadeActionButton(
                        text = ctaLabel,
                        icon = Icons.Filled.PlayArrow,
                        containerColor = ArcadeCoral,
                        rimColor = ArcadeCoralDark,
                        onClick = onStartMatch,
                        testTagName = "setup_start_match_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        val activeEditingDraft = editingProfileSlotId?.let { slotId ->
            drafts.firstOrNull { it.id == slotId && !it.isAi }?.let { d ->
                if (d.id == 1) d.copy(loadout = bowlerLoadout) else d
            }
        }
        if (activeEditingDraft != null) {
            BowlerProfileEditorDialog(
                draft = activeEditingDraft,
                wallet = wallet,
                onDismiss = { editingProfileSlotId = null },
                onSaveLoadout = { updated -> onUpdatePlayerLoadout(activeEditingDraft.id, updated) },
                onHandednessChange = { hand -> onHandednessChange(activeEditingDraft.id, hand) },
                onOpenProShop = onOpenProShop,
                onScanPlayer = { onScanPlayer(activeEditingDraft.id) },
                onClearPlayerCalibration = { onClearPlayerCalibration(activeEditingDraft.id) }
            )
        }
    }
}

@Composable
private fun AssistToggleRow(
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
private fun SpecialLaneCard(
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
private fun SetupSectionHeader(title: String, subtitle: String) {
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
private fun SetupPillChip(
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
private fun PlayerSetupCard(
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
                    "Best ${stats.highScore} • Avg ${stats.averageScore} • ${stats.wins}W"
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
                                text = if (isMemorized) "ID Saved ✓" else "Scan ID",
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
                                    text = "★${theme.requiredStars}",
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
                        text = "Physics-aware AI • obstacle timing",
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
