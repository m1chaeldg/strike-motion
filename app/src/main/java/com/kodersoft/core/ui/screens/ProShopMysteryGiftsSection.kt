package com.kodersoft.core.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kodersoft.core.data.BowlerProfileEntity
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.AvatarMood
import com.kodersoft.core.model.BallTheme
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.CosmeticCatalog
import com.kodersoft.core.model.CosmeticCategory
import com.kodersoft.core.model.CosmeticItem
import com.kodersoft.core.model.GiftBoardDef
import com.kodersoft.core.model.GiftRevealResult
import com.kodersoft.core.model.LaneTheme
import com.kodersoft.core.model.PinSetTheme
import com.kodersoft.core.model.ProgressionSummary
import com.kodersoft.core.model.RewardCalculator
import com.kodersoft.core.model.WalletUiState
import com.kodersoft.core.ui.components.ArcadeActionButton
import com.kodersoft.core.ui.components.BowlingBallBadge
import com.kodersoft.core.ui.components.StylizedBowlerAvatar
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeAquaDark
import com.kodersoft.core.ui.theme.ArcadeBerry
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeCoralDark
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeGoldDark
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy


@Composable
internal fun CurrencyPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    bg: Color,
    fg: Color,
    tag: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        modifier = Modifier.testTag(tag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
internal fun AvatarShowcaseCard(
    loadout: BowlerLoadout,
    titleName: String,
    previewLabel: String?,
    wallet: WalletUiState,
    totalStars: Int,
    onClearPreview: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = ArcadeNavy,
        border = BorderStroke(2.dp, ArcadeGold),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            StylizedBowlerAvatar(
                loadout = loadout,
                mood = if (previewLabel != null) AvatarMood.CHEER else AvatarMood.NEUTRAL,
                size = 92.dp,
                ringColor = ArcadeGold
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ArcadeGold.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = titleName.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = ArcadeGold,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "â˜… $totalStars",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                if (previewLabel != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = previewLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = ArcadeAqua,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Reset",
                            style = MaterialTheme.typography.labelMedium,
                            color = ArcadeCoral,
                            modifier = Modifier
                                .clickable(onClick = onClearPreview)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    Text(
                        text = "Next Gift Token: ${wallet.rewardMeterPoints}/${RewardCalculator.POINTS_PER_GIFT_TOKEN} pts",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (wallet.rewardMeterPoints / RewardCalculator.POINTS_PER_GIFT_TOKEN.toFloat()).coerceIn(0f, 1f) },
                    color = ArcadeMint,
                    trackColor = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                )

                if (wallet.dailyStreak > 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Daily Play Streak: ${wallet.dailyStreak} ${if (wallet.dailyStreak == 1) "day" else "days"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ArcadeGold
                    )
                }
            }
        }
    }
}

@Composable
internal fun MysteryGiftsBoardSection(
    wallet: WalletUiState,
    selectedBoardIdx: Int,
    onSelectBoard: (Int) -> Unit,
    onPreviewItem: (CosmeticItem) -> Unit,
    onOpenGift: (boardId: String, useCoinsFallback: Boolean) -> Unit
) {
    val boards = CosmeticCatalog.giftBoards
    val board: GiftBoardDef = boards.getOrElse(selectedBoardIdx) { boards.first() }
    val unlockedOnBoard = wallet.boardUnlockedItems[board.id].orEmpty()
    val completedCount = board.itemIds.count { unlockedOnBoard.contains(it) }
    val isBoardComplete = completedCount >= board.itemIds.size
    val grandPrize = CosmeticCatalog.byId(board.grandPrizeItemId)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Collection Board selector strip
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            boards.forEachIndexed { idx, b ->
                val count = b.itemIds.count { wallet.boardUnlockedItems[b.id].orEmpty().contains(it) }
                val selected = idx == selectedBoardIdx
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) b.accentColor else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, if (selected) Color.White else MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectBoard(idx) }
                        .testTag("gift_board_chip_${b.id}")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = b.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$count/9",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Main 3x3 Switch Sports-style Gift Collection Card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(2.dp, board.accentColor.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${board.title} Card",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = board.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = board.accentColor.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = "$completedCount / 9",
                            style = MaterialTheme.typography.titleSmall,
                            color = board.accentColor,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                // 3x3 Grid
                board.itemIds.chunked(3).forEach { rowIds ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        rowIds.forEach { itemId ->
                            val item = CosmeticCatalog.byId(itemId)
                            val unlocked = unlockedOnBoard.contains(itemId)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (unlocked) {
                                    (item?.rarity?.accentColor ?: board.accentColor).copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                border = BorderStroke(
                                    1.5.dp,
                                    if (unlocked) (item?.rarity?.accentColor ?: board.accentColor)
                                    else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(88.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { if (item != null) onPreviewItem(item) }
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(6.dp)
                                ) {
                                    if (unlocked && item != null) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(item.primaryColor)
                                                .border(1.5.dp, item.secondaryColor, CircleShape)
                                        ) {
                                            Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.CardGiftcard,
                                            contentDescription = "Mystery Gift",
                                            tint = board.accentColor,
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = item?.category?.label ?: "Gift",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Grand Prize Banner
                if (grandPrize != null) {
                    val gpOwned = wallet.owns(grandPrize.id)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ArcadeGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.5.dp, ArcadeGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onPreviewItem(grandPrize) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ArcadeGold, modifier = Modifier.size(24.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (gpOwned) "GRAND PRIZE UNLOCKED!" else "9/9 COMPLETION GRAND PRIZE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArcadeCoral,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "${grandPrize.name} (${grandPrize.category.label}) â€” Tap to preview",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Open Mystery Gift CTA
                if (isBoardComplete) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ArcadeMint.copy(alpha = 0.20f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Collection Complete! Pick another board above.",
                            style = MaterialTheme.typography.titleSmall,
                            color = ArcadeMint,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    val canUseToken = wallet.giftTokens >= board.tokenCost
                    val canUseCoins = wallet.strikeCoins >= board.coinFallbackCost
                    ArcadeActionButton(
                        text = if (canUseToken) "Open Mystery Gift (1 Token)" else "Need 1 Gift Token â€” Play Matches!",
                        icon = Icons.Filled.Redeem,
                        containerColor = if (canUseToken) ArcadeBerry else Color.Gray,
                        rimColor = if (canUseToken) Color(0xFF9C1F68) else Color.DarkGray,
                        onClick = { if (canUseToken) onOpenGift(board.id, false) },
                        testTagName = "open_mystery_gift_token_button"
                    )
                    if (!canUseToken) {
                        Button(
                            onClick = { if (canUseCoins) onOpenGift(board.id, true) },
                            enabled = canUseCoins,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ArcadeGold,
                                contentColor = ArcadeNavy
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_mystery_gift_coins_button")
                        ) {
                            Icon(Icons.Filled.MonetizationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Or Open Now for ${board.coinFallbackCost} Coins",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

