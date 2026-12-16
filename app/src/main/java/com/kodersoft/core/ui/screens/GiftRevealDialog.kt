package com.kodersoft.core.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kodersoft.core.model.AvatarMood
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.CosmeticCategory
import com.kodersoft.core.model.GiftRevealResult
import com.kodersoft.core.ui.components.ArcadeActionButton
import com.kodersoft.core.ui.components.StylizedBowlerAvatar
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeCoralDark
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeNavy

@Composable
fun GiftRevealDialog(
    reveal: GiftRevealResult,
    baseLoadout: BowlerLoadout,
    onEquipAndClose: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var revealed by remember(reveal) { mutableStateOf(false) }
    LaunchedEffect(reveal) { revealed = true }

    val cardScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.72f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "gift_reveal_scale"
    )

    val previewLoadout = remember(reveal, baseLoadout) {
        val targetItem = reveal.grandPrizeUnlocked ?: reveal.item
        when (targetItem.category) {
            CosmeticCategory.HAT -> baseLoadout.copy(hatId = targetItem.id)
            CosmeticCategory.COSTUME -> baseLoadout.copy(costumeId = targetItem.id)
            CosmeticCategory.EYEWEAR -> baseLoadout.copy(eyewearId = targetItem.id)
            CosmeticCategory.TITLE -> baseLoadout.copy(titleId = targetItem.id)
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(ArcadeNavy.copy(alpha = 0.84f))
            .padding(20.dp)
            .testTag("gift_reveal_dialog")
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(3.dp, reveal.item.rarity.accentColor),
            shadowElevation = 16.dp,
            modifier = Modifier
                .widthIn(max = 430.dp)
                .scale(cardScale)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = reveal.item.rarity.accentColor.copy(alpha = 0.18f),
                    border = BorderStroke(1.5.dp, reveal.item.rarity.accentColor)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CardGiftcard,
                            contentDescription = null,
                            tint = reveal.item.rarity.accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${reveal.item.rarity.label.uppercase()} MYSTERY GIFT!",
                            style = MaterialTheme.typography.labelMedium,
                            color = reveal.item.rarity.accentColor,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                StylizedBowlerAvatar(
                    loadout = previewLoadout,
                    mood = AvatarMood.CHEER,
                    size = 124.dp,
                    ringColor = reveal.item.rarity.accentColor
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = reveal.item.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${reveal.item.category.label} • ${reveal.item.description}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                if (reveal.bonusDuplicateCoins > 0) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ArcadeGold.copy(alpha = 0.20f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = ArcadeGold, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Already owned! +${reveal.bonusDuplicateCoins} Bonus Coins",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }

                reveal.grandPrizeUnlocked?.let { gp ->
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ArcadeGold.copy(alpha = 0.22f),
                        border = BorderStroke(2.dp, ArcadeGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ArcadeGold, modifier = Modifier.size(24.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "COLLECTION 9/9 COMPLETE!",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArcadeCoral,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Bonus Grand Prize: ${gp.name}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                ArcadeActionButton(
                    text = "Equip Now",
                    icon = Icons.Filled.CheckCircle,
                    containerColor = ArcadeCoral,
                    rimColor = ArcadeCoralDark,
                    onClick = { onEquipAndClose(reveal.grandPrizeUnlocked?.id ?: reveal.item.id) },
                    testTagName = "gift_reveal_equip_button"
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("gift_reveal_close_button")
                ) {
                    Text("Awesome!", color = ArcadeAqua, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
