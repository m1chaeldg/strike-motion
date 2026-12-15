package com.kodersoft.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.unit.dp
import com.kodersoft.R
import com.kodersoft.model.BallTheme
import com.kodersoft.model.Handedness
import com.kodersoft.model.PlayerSetupDraft
import com.kodersoft.ui.components.ArcadeActionButton
import com.kodersoft.ui.components.BowlingBallBadge
import com.kodersoft.ui.theme.ArcadeAqua
import com.kodersoft.ui.theme.ArcadeCoral
import com.kodersoft.ui.theme.ArcadeCoralDark
import com.kodersoft.ui.theme.ArcadeCream
import com.kodersoft.ui.theme.ArcadeNavy
import com.kodersoft.ui.theme.ArcadeSurfaceWarm

@Composable
fun MatchSetupScreen(
    drafts: List<PlayerSetupDraft>,
    onBack: () -> Unit,
    onSetPlayerCount: (Int) -> Unit,
    onNameChange: (Int, String) -> Unit,
    onBallThemeChange: (Int, BallTheme) -> Unit,
    onHandednessChange: (Int, Handedness) -> Unit,
    onBumpersChange: (Int, Boolean) -> Unit,
    onStartMatch: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ArcadeCream, ArcadeSurfaceWarm)))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val isWide = maxWidth >= 660.dp

        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White,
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
                            tint = ArcadeNavy
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.setup_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = ArcadeNavy
                    )
                    Text(
                        text = "Classic 10-Frame Bowling • Local Party Turns",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                Text(
                    text = stringResource(R.string.setup_players_label),
                    style = MaterialTheme.typography.titleMedium,
                    color = ArcadeNavy
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    (1..4).forEach { count ->
                        val selected = drafts.size == count
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) ArcadeNavy else Color.White,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.5.dp,
                                color = if (selected) ArcadeCoral else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onSetPlayerCount(count) }
                                .testTag("setup_player_count_$count")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Text(
                                    text = "${count}P",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (selected) Color.White else ArcadeNavy,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                if (isWide) {
                    val rows = drafts.chunked(2)
                    rows.forEach { pair ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 14.dp)
                        ) {
                            pair.forEach { draft ->
                                PlayerSetupCard(
                                    draft = draft,
                                    onNameChange = { onNameChange(draft.id, it) },
                                    onBallThemeChange = { onBallThemeChange(draft.id, it) },
                                    onHandednessChange = { onHandednessChange(draft.id, it) },
                                    onBumpersChange = { onBumpersChange(draft.id, it) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    drafts.forEach { draft ->
                        PlayerSetupCard(
                            draft = draft,
                            onNameChange = { onNameChange(draft.id, it) },
                            onBallThemeChange = { onBallThemeChange(draft.id, it) },
                            onHandednessChange = { onHandednessChange(draft.id, it) },
                            onBumpersChange = { onBumpersChange(draft.id, it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 14.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Surface(
                color = ArcadeCream.copy(alpha = 0.96f),
                shadowElevation = 8.dp
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    ArcadeActionButton(
                        text = stringResource(R.string.setup_start_bowling),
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
    }
}

@Composable
private fun PlayerSetupCard(
    draft: PlayerSetupDraft,
    onNameChange: (String) -> Unit,
    onBallThemeChange: (BallTheme) -> Unit,
    onHandednessChange: (Handedness) -> Unit,
    onBumpersChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        border = BorderStroke(2.dp, draft.ballTheme.primaryColor.copy(alpha = 0.55f)),
        shadowElevation = 3.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                BowlingBallBadge(theme = draft.ballTheme, size = 40.dp)
                OutlinedTextField(
                    value = draft.name,
                    onValueChange = onNameChange,
                    singleLine = true,
                    label = { Text("Bowler ${draft.id}") },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = draft.ballTheme.primaryColor,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("player_name_input_${draft.id}")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Ball",
                    style = MaterialTheme.typography.titleSmall,
                    color = ArcadeNavy
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    BallTheme.entries.forEach { theme ->
                        BowlingBallBadge(
                            theme = theme,
                            size = 30.dp,
                            selected = draft.ballTheme == theme,
                            onClick = { onBallThemeChange(theme) },
                            modifier = Modifier.testTag("player_${draft.id}_ball_${theme.name}")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Handedness.entries.forEach { hand ->
                        val active = draft.handedness == hand
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) ArcadeNavy else ArcadeCream,
                            border = BorderStroke(
                                1.5.dp,
                                if (active) ArcadeNavy else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .height(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onHandednessChange(hand) }
                                .testTag("player_${draft.id}_hand_${hand.name}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = if (hand == Handedness.RIGHT) "Right Hand" else "Left Hand",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) Color.White else ArcadeNavy
                                )
                            }
                        }
                    }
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
                        color = ArcadeNavy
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
