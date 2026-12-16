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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsTennis
import androidx.compose.material.icons.filled.SwapHoriz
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
import com.kodersoft.model.BowlerLoadout
import com.kodersoft.model.CourtMatchLength
import com.kodersoft.model.CourtPlayMode
import com.kodersoft.model.CourtSetupConfig
import com.kodersoft.model.CourtSport
import com.kodersoft.model.CourtSurfaceTheme
import com.kodersoft.model.DifficultyLevel
import com.kodersoft.model.RacketTheme
import com.kodersoft.ui.components.ArcadeActionButton
import com.kodersoft.ui.components.StylizedBowlerAvatar
import com.kodersoft.ui.theme.ArcadeAqua
import com.kodersoft.ui.theme.ArcadeAquaDark
import com.kodersoft.ui.theme.ArcadeBerry
import com.kodersoft.ui.theme.ArcadeCoral
import com.kodersoft.ui.theme.ArcadeCoralDark
import com.kodersoft.ui.theme.ArcadeGold
import com.kodersoft.ui.theme.ArcadeMint
import com.kodersoft.ui.theme.ArcadeNavy

@Composable
fun CourtSetupScreen(
    config: CourtSetupConfig,
    bowlerLoadout: BowlerLoadout,
    onBack: () -> Unit,
    onSelectSport: (CourtSport) -> Unit,
    onSelectPlayMode: (CourtPlayMode) -> Unit,
    onSelectMatchLength: (CourtMatchLength) -> Unit,
    onSelectDifficulty: (DifficultyLevel) -> Unit,
    onSelectSurfaceTheme: (CourtSurfaceTheme) -> Unit,
    onSelectPlayer1Racket: (RacketTheme) -> Unit,
    onSelectPlayer2Racket: (RacketTheme) -> Unit = {},
    onPlayer1NameChange: (String) -> Unit,
    onPlayer2NameChange: (String) -> Unit,
    onToggleHandedness: () -> Unit,
    onTogglePlayer2Handedness: () -> Unit = {},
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
                // Top Header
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
                            modifier = Modifier.testTag("court_setup_back_button")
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
                            text = stringResource(R.string.court_setup_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Swing your arm or swipe to smash, drop & rally",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 1. Sport Picker: Tennis vs Badminton
                SectionLabel("Choose Your Sport")
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CourtSport.entries.forEach { sport ->
                        val selected = config.sport == sport
                        val accent = if (sport == CourtSport.TENNIS) ArcadeMint else ArcadeAqua
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (selected) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (selected) 2.5.dp else 1.5.dp,
                                color = if (selected) accent else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 92.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onSelectSport(sport) }
                                .testTag("court_sport_${sport.name.lowercase()}")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SportsTennis,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    if (selected) {
                                        Surface(shape = CircleShape, color = accent) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Selected",
                                                tint = ArcadeNavy,
                                                modifier = Modifier
                                                    .padding(3.dp)
                                                    .size(14.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = sport.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = sport.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 2. Match Mode (1v1, 2v2 Doubles, 2P Co-op Doubles)
                SectionLabel("Match Format")
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    CourtPlayMode.entries.forEach { mode ->
                        val selected = config.playMode == mode
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) ArcadeCoral else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.5.dp,
                                if (selected) ArcadeCoralDark else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectPlayMode(mode) }
                                .testTag("court_mode_${mode.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = if (mode.isDoubles) Icons.Filled.Groups else Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = if (selected) Color.White else ArcadeCoral,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = mode.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 3. Match Length & AI Difficulty
                SectionLabel("Match Length & AI Skill")
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CourtMatchLength.entries.forEach { len ->
                        val selected = config.matchLength == len
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) ArcadeAqua else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.5.dp,
                                if (selected) ArcadeAquaDark else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectMatchLength(len) }
                                .testTag("court_length_${len.name.lowercase()}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = len.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) ArcadeNavy else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (config.sport == CourtSport.TENNIS) {
                                        "${len.tennisGamesToWin} ${if (len.tennisGamesToWin == 1) "Game" else "Games"}"
                                    } else {
                                        "${len.badmintonPointsToWin} Pts"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) ArcadeNavy.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                if (config.playMode.isLocalPvp) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ArcadeGold.copy(alpha = 0.14f),
                        border = BorderStroke(1.5.dp, ArcadeGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Split-Screen TV & Dual-Zone Camera: Player 1 stands Left, Player 2 stands Right",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        )
                    }
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DifficultyLevel.entries.forEach { diff ->
                            val selected = config.difficulty == diff
                            val tint = when (diff) {
                                DifficultyLevel.EASY -> ArcadeMint
                                DifficultyLevel.NORMAL -> ArcadeGold
                                DifficultyLevel.HARD -> ArcadeBerry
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
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectDifficulty(diff) }
                                    .testTag("court_diff_${diff.name.lowercase()}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                ) {
                                    Text(
                                        text = "${diff.label} AI",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) ArcadeNavy else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 4. Court Surface Theme
                SectionLabel("Court Surface")
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    CourtSurfaceTheme.entries.forEach { surface ->
                        val selected = config.surfaceTheme == surface
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                if (selected) 2.5.dp else 1.5.dp,
                                if (selected) surface.netAccent else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectSurfaceTheme(surface) }
                                .testTag("court_surface_${surface.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(surface.courtPrimary)
                                )
                                Text(
                                    text = surface.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 5. Player Loadout & Racket Card
                SectionLabel("Your Athlete & Racket")
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            StylizedBowlerAvatar(
                                loadout = bowlerLoadout,
                                mood = AvatarMood.CHEER,
                                size = 58.dp,
                                ringColor = config.player1Racket.frameColor
                            )
                            OutlinedTextField(
                                value = config.player1Name,
                                onValueChange = onPlayer1NameChange,
                                label = { Text("Player 1 Name") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("court_p1_name_input")
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ArcadeNavy,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(onClick = onToggleHandedness)
                                    .testTag("court_p1_hand_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SwapHoriz,
                                        contentDescription = "Switch Handedness",
                                        tint = ArcadeAqua,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = config.player1Handedness.shortLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        if (config.playMode.isTwoPlayer) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = config.player2Name,
                                    onValueChange = onPlayer2NameChange,
                                    label = {
                                        Text(
                                            if (config.playMode.isLocalPvp) {
                                                "Player 2 (Right Split)"
                                            } else {
                                                "Player 2 (Co-op Right)"
                                            }
                                        )
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("court_p2_name_input")
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = ArcadeNavy,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(onClick = onTogglePlayer2Handedness)
                                        .testTag("court_p2_hand_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.SwapHoriz,
                                            contentDescription = "Switch Player 2 Handedness",
                                            tint = ArcadeCoral,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = config.player2Handedness.shortLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Player 2 Racket",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                RacketTheme.entries.forEach { racket ->
                                    val selected = config.player2Racket == racket
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) racket.frameColor.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(
                                            if (selected) 2.dp else 1.dp,
                                            if (selected) racket.frameColor else MaterialTheme.colorScheme.outline
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onSelectPlayer2Racket(racket) }
                                            .testTag("court_p2_racket_${racket.name.lowercase()}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(CircleShape)
                                                    .background(racket.frameColor)
                                            )
                                            Text(
                                                text = racket.displayName,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Racket Frame",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            RacketTheme.entries.forEach { racket ->
                                val selected = config.player1Racket == racket
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) racket.frameColor.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        if (selected) 2.dp else 1.dp,
                                        if (selected) racket.frameColor else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectPlayer1Racket(racket) }
                                        .testTag("court_racket_${racket.name.lowercase()}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(racket.frameColor)
                                        )
                                        Text(
                                            text = racket.displayName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                ArcadeActionButton(
                    text = stringResource(R.string.setup_start_court),
                    icon = Icons.Filled.PlayArrow,
                    containerColor = ArcadeCoral,
                    rimColor = ArcadeCoralDark,
                    onClick = onStartMatch,
                    testTagName = "court_start_match_button"
                )
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground
    )
}
