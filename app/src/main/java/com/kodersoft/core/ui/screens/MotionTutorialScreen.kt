package com.kodersoft.core.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kodersoft.core.model.AvatarMood
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.WalletUiState
import com.kodersoft.core.ui.components.ArcadeActionButton
import com.kodersoft.core.ui.components.StylizedBowlerAvatar
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeBerry
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeCoralDark
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy

private data class TutorialStepContent(
    val badge: String,
    val title: String,
    val subtitle: String,
    val accent: Color,
    val icon: ImageVector,
    val tips: List<Pair<String, String>>
)

private val tutorialSteps = listOf(
    TutorialStepContent(
        badge = "STEP 1 OF 4",
        title = "Prop Your Phone & Step Back",
        subtitle = "Play hands-free in front of your TV with on-device motion tracking — or switch to Touch Mode anytime.",
        accent = ArcadeAqua,
        icon = Icons.Filled.Tv,
        tips = listOf(
            "Stand 2–3 m Back" to "Keep shoulders, arms, and hips inside the dashed camera frame.",
            "Back or Front Camera" to "Use Back Camera below a cast TV, or Front Camera on a table stand.",
            "No Camera? No Problem!" to "Tap the Touch icon in the alley to slide and flick with one hand."
        )
    ),
    TutorialStepContent(
        badge = "STEP 2 OF 4",
        title = "Lock Your Ready Pose",
        subtitle = "StrikeMotion waits for a deliberate hip-level hold before arming your throw so casual movement never misfires.",
        accent = ArcadeMint,
        icon = Icons.Filled.PanTool,
        tips = listOf(
            "Hold Ball Hand at Hip (0.5 s)" to "Watch the skeleton ring turn bright Mint and hear the ready chime.",
            "Step Left or Right to Aim" to "Shift your shoulders horizontally to slide the ball along the approach.",
            "Hands-Free Menu Gesture" to "Raise your throwing hand overhead for 1.5 s to start or rematch."
        )
    ),
    TutorialStepContent(
        badge = "STEP 3 OF 4",
        title = "Swing, Curve & Touch Flick",
        subtitle = "Natural bowling motion controls speed and hook — with optional Lunge Boost for extra pin-crushing power!",
        accent = ArcadeCoral,
        icon = Icons.Filled.SportsScore,
        tips = listOf(
            "Swing Back, Then Forward" to "Faster upward arm speed launches heavier strikes up to 9 m/s.",
            "Twist Wrist to Hook" to "Rotate your wrist at release to curve into the 1–3 strike pocket.",
            "Decoupled Touch Controls" to "In Touch Mode, drag sideways first to set stance, then swipe up & bend to curve!"
        )
    ),
    TutorialStepContent(
        badge = "STEP 4 OF 4",
        title = "Earn Coins & Mystery Gifts",
        subtitle = "Every match awards Strike Coins and fills your Gift Meter to unlock hats, costumes, eyewear, and Legendary Grand Prizes!",
        accent = ArcadeGold,
        icon = Icons.Filled.CardGiftcard,
        tips = listOf(
            "Play to Earn Coins & Tokens" to "Score big, stack strikes, and keep a daily play streak for bonus coins.",
            "4 Mystery Gift Boards" to "Open 9-tile collections to unlock exclusive Legendary outfits with zero duplicates.",
            "Wear Your Style Everywhere" to "Your custom bowler appears in lobbies, celebrations, and victory podiums."
        )
    )
)

@Composable
fun MotionTutorialScreen(
    wallet: WalletUiState,
    bowlerLoadout: BowlerLoadout,
    onFinish: () -> Unit,
    onClaimStarterGift: () -> Unit
) {
    var stepIndex by remember { mutableIntStateOf(0) }
    val current = tutorialSteps[stepIndex]
    val isLast = stepIndex == tutorialSteps.lastIndex

    Box(
        contentAlignment = Alignment.TopCenter,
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Top bar: step indicator + Skip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    tutorialSteps.indices.forEach { idx ->
                        val active = idx == stepIndex
                        val done = idx < stepIndex
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(if (active) 28.dp else 10.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        active -> current.accent
                                        done -> ArcadeMint
                                        else -> MaterialTheme.colorScheme.outline
                                    }
                                )
                        )
                    }
                }
                TextButton(
                    onClick = onFinish,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("tutorial_skip_button")
                ) {
                    Text(
                        text = "Skip",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            AnimatedContent(
                targetState = stepIndex,
                label = "tutorial_step_transition",
                modifier = Modifier.weight(1f)
            ) { idx ->
                val step = tutorialSteps[idx]
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    // Hero illustration card
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = ArcadeNavy,
                        border = BorderStroke(3.dp, step.accent),
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(22.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = step.accent.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, step.accent)
                            ) {
                                Text(
                                    text = step.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = step.accent,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            if (idx == 3) {
                                StylizedBowlerAvatar(
                                    loadout = bowlerLoadout,
                                    mood = AvatarMood.CHEER,
                                    size = 92.dp,
                                    ringColor = ArcadeGold
                                )
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = step.accent.copy(alpha = 0.18f),
                                    border = BorderStroke(2.5.dp, step.accent),
                                    modifier = Modifier.size(86.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = step.icon,
                                            contentDescription = null,
                                            tint = step.accent,
                                            modifier = Modifier.size(44.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = step.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Actionable tips cards
                    step.tips.forEachIndexed { tipIdx, (heading, body) ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = step.accent.copy(alpha = 0.2f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = when {
                                                idx == 0 && tipIdx == 1 -> Icons.Filled.Videocam
                                                idx == 0 && tipIdx == 2 -> Icons.Filled.TouchApp
                                                idx == 3 && tipIdx == 0 -> Icons.Filled.MonetizationOn
                                                else -> Icons.Filled.CheckCircle
                                            },
                                            contentDescription = null,
                                            tint = step.accent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = heading,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Starter Gift Token highlight on final step
                    if (idx == 3 && wallet.giftTokens > 0) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = ArcadeBerry.copy(alpha = 0.14f),
                            border = BorderStroke(2.dp, ArcadeBerry),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Redeem,
                                    contentDescription = null,
                                    tint = ArcadeBerry,
                                    modifier = Modifier.size(30.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Starter Gift Token Ready!",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "You have ${wallet.giftTokens} free Mystery Gift token waiting in the Pro Shop.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Footer navigation buttons
            if (isLast) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (wallet.giftTokens > 0) {
                        Button(
                            onClick = onClaimStarterGift,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ArcadeBerry,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("tutorial_claim_gift_button")
                        ) {
                            Icon(Icons.Filled.Redeem, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Claim Free Mystery Gift",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { stepIndex = (stepIndex - 1).coerceAtLeast(0) },
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .height(56.dp)
                                .testTag("tutorial_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous step")
                        }
                        ArcadeActionButton(
                            text = "Start Bowling!",
                            icon = Icons.Filled.PlayArrow,
                            containerColor = ArcadeCoral,
                            rimColor = ArcadeCoralDark,
                            onClick = onFinish,
                            testTagName = "tutorial_finish_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (stepIndex > 0) {
                        OutlinedButton(
                            onClick = { stepIndex -= 1 },
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .height(56.dp)
                                .testTag("tutorial_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous step")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Back")
                        }
                    }
                    ArcadeActionButton(
                        text = "Next Tip",
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        containerColor = ArcadeCoral,
                        rimColor = ArcadeCoralDark,
                        onClick = { stepIndex += 1 },
                        testTagName = "tutorial_next_button",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
