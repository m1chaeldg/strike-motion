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

private enum class ShopSectionTab(val label: String) {
    GIFTS("Mystery Gifts"),
    SHOP("Pro Shop"),
    WARDROBE("Wardrobe")
}

@Composable
fun ProShopScreen(
    wallet: WalletUiState,
    loadout: BowlerLoadout,
    progression: ProgressionSummary,
    settings: AppSettings,
    giftReveal: GiftRevealResult?,
    onBack: () -> Unit,
    onBuyCosmetic: (String) -> Unit,
    onEquipCosmetic: (String) -> Unit,
    onOpenMysteryGift: (boardId: String, useCoinsFallback: Boolean) -> Unit,
    onDismissGiftReveal: () -> Unit,
    onSetSkinTone: (Int) -> Unit,
    onSetHairColor: (Int) -> Unit,
    onBuyBallTheme: (BallTheme) -> Unit,
    onBuyLaneTheme: (LaneTheme) -> Unit,
    onSelectLaneTheme: (LaneTheme) -> Unit,
    onBuyPinTheme: (PinSetTheme) -> Unit,
    onSelectPinTheme: (PinSetTheme) -> Unit,
    savedProfiles: List<BowlerProfileEntity> = emptyList(),
    onUpdateProfileLoadout: (Int, BowlerLoadout) -> Unit = { _, _ -> }
) {
    var activeTab by remember { mutableStateOf(ShopSectionTab.GIFTS) }
    var selectedCategory by remember { mutableStateOf(CosmeticCategory.HAT) }
    var selectedBoardIdx by remember { mutableIntStateOf(0) }
    var selectedWardrobeSlot by remember { mutableIntStateOf(1) }
    var previewCosmetic by remember { mutableStateOf<CosmeticItem?>(null) }

    val selectedProfile = remember(savedProfiles, selectedWardrobeSlot) {
        savedProfiles.firstOrNull { it.slotIndex == selectedWardrobeSlot }
    }
    val activeBaseLoadout = remember(activeTab, selectedWardrobeSlot, loadout, selectedProfile) {
        if (activeTab == ShopSectionTab.WARDROBE && selectedWardrobeSlot > 1 && selectedProfile != null) {
            selectedProfile.toLoadout()
        } else {
            loadout
        }
    }

    val previewLoadout = remember(activeBaseLoadout, previewCosmetic) {
        val item = previewCosmetic ?: return@remember activeBaseLoadout
        when (item.category) {
            CosmeticCategory.HAT -> activeBaseLoadout.copy(hatId = item.id)
            CosmeticCategory.COSTUME -> activeBaseLoadout.copy(costumeId = item.id)
            CosmeticCategory.EYEWEAR -> activeBaseLoadout.copy(eyewearId = item.id)
            CosmeticCategory.TITLE -> activeBaseLoadout.copy(titleId = item.id)
        }
    }

    val activeTitleName = CosmeticCatalog.byId(previewLoadout.titleId)?.name ?: "Alley Rookie"

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            // Top bar with currency pills
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pro_shop_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        text = "Pro Shop & Gifts",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CurrencyPill(
                        icon = Icons.Filled.MonetizationOn,
                        value = wallet.strikeCoins.toString(),
                        bg = ArcadeGold,
                        fg = ArcadeNavy,
                        tag = "shop_coins_pill"
                    )
                    CurrencyPill(
                        icon = Icons.Filled.CardGiftcard,
                        value = wallet.giftTokens.toString(),
                        bg = ArcadeBerry,
                        fg = Color.White,
                        tag = "shop_tokens_pill"
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Live Stylized Bowler Avatar Showcase + Reward Meter
            AvatarShowcaseCard(
                loadout = previewLoadout,
                titleName = activeTitleName,
                previewLabel = previewCosmetic?.let { "Previewing: ${it.name}" },
                wallet = wallet,
                totalStars = progression.totalStars,
                onClearPreview = { previewCosmetic = null }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 3 Primary Section Tabs
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ShopSectionTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    val icon = when (tab) {
                        ShopSectionTab.GIFTS -> Icons.Filled.Redeem
                        ShopSectionTab.SHOP -> Icons.Filled.Storefront
                        ShopSectionTab.WARDROBE -> Icons.Filled.Checkroom
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) ArcadeCoral else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.5.dp,
                            if (selected) ArcadeCoralDark else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                activeTab = tab
                                previewCosmetic = null
                            }
                            .testTag("shop_tab_${tab.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when (activeTab) {
                ShopSectionTab.GIFTS -> {
                    MysteryGiftsBoardSection(
                        wallet = wallet,
                        selectedBoardIdx = selectedBoardIdx,
                        onSelectBoard = { selectedBoardIdx = it },
                        onPreviewItem = { previewCosmetic = it },
                        onOpenGift = onOpenMysteryGift
                    )
                }
                ShopSectionTab.SHOP -> {
                    ProShopCatalogSection(
                        wallet = wallet,
                        loadout = loadout,
                        progression = progression,
                        settings = settings,
                        selectedCategory = selectedCategory,
                        onSelectCategory = {
                            selectedCategory = it
                            previewCosmetic = null
                        },
                        onPreviewItem = { previewCosmetic = it },
                        onBuyCosmetic = onBuyCosmetic,
                        onEquipCosmetic = onEquipCosmetic,
                        onBuyBallTheme = onBuyBallTheme,
                        onBuyLaneTheme = onBuyLaneTheme,
                        onSelectLaneTheme = onSelectLaneTheme,
                        onBuyPinTheme = onBuyPinTheme,
                        onSelectPinTheme = onSelectPinTheme
                    )
                }
                ShopSectionTab.WARDROBE -> {
                    WardrobeSection(
                        wallet = wallet,
                        loadout = activeBaseLoadout,
                        savedProfiles = savedProfiles,
                        selectedSlotIndex = selectedWardrobeSlot,
                        onSelectSlot = {
                            selectedWardrobeSlot = it
                            previewCosmetic = null
                        },
                        onEquipCosmetic = { itemId ->
                            previewCosmetic = null
                            if (selectedWardrobeSlot == 1) {
                                onEquipCosmetic(itemId)
                            } else {
                                val item = CosmeticCatalog.byId(itemId)
                                if (item != null) {
                                    val updated = when (item.category) {
                                        CosmeticCategory.HAT -> activeBaseLoadout.copy(hatId = item.id)
                                        CosmeticCategory.COSTUME -> activeBaseLoadout.copy(costumeId = item.id)
                                        CosmeticCategory.EYEWEAR -> activeBaseLoadout.copy(eyewearId = item.id)
                                        CosmeticCategory.TITLE -> activeBaseLoadout.copy(titleId = item.id)
                                    }
                                    onUpdateProfileLoadout(selectedWardrobeSlot, updated)
                                }
                            }
                        },
                        onSetSkinTone = { idx ->
                            if (selectedWardrobeSlot == 1) {
                                onSetSkinTone(idx)
                            } else {
                                onUpdateProfileLoadout(selectedWardrobeSlot, activeBaseLoadout.copy(skinToneIndex = idx))
                            }
                        },
                        onSetHairColor = { idx ->
                            if (selectedWardrobeSlot == 1) {
                                onSetHairColor(idx)
                            } else {
                                onUpdateProfileLoadout(selectedWardrobeSlot, activeBaseLoadout.copy(hairColorIndex = idx))
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        if (giftReveal != null) {
            GiftRevealDialog(
                reveal = giftReveal,
                baseLoadout = loadout,
                onEquipAndClose = { itemId ->
                    onEquipCosmetic(itemId)
                    onDismissGiftReveal()
                },
                onDismiss = onDismissGiftReveal
            )
        }
    }
}

@Composable
private fun CurrencyPill(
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
private fun AvatarShowcaseCard(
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
                        text = "★ $totalStars",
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
private fun MysteryGiftsBoardSection(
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
                                    text = "${grandPrize.name} (${grandPrize.category.label}) — Tap to preview",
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
                        text = if (canUseToken) "Open Mystery Gift (1 Token)" else "Need 1 Gift Token — Play Matches!",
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

@Composable
private fun ProShopCatalogSection(
    wallet: WalletUiState,
    loadout: BowlerLoadout,
    progression: ProgressionSummary,
    settings: AppSettings,
    selectedCategory: CosmeticCategory,
    onSelectCategory: (CosmeticCategory) -> Unit,
    onPreviewItem: (CosmeticItem) -> Unit,
    onBuyCosmetic: (String) -> Unit,
    onEquipCosmetic: (String) -> Unit,
    onBuyBallTheme: (BallTheme) -> Unit,
    onBuyLaneTheme: (LaneTheme) -> Unit,
    onSelectLaneTheme: (LaneTheme) -> Unit,
    onBuyPinTheme: (PinSetTheme) -> Unit,
    onSelectPinTheme: (PinSetTheme) -> Unit
) {
    var showAlleyGear by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Category filter row
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            CosmeticCategory.entries.forEach { cat ->
                val selected = !showAlleyGear && selectedCategory == cat
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) ArcadeAqua else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, if (selected) ArcadeAquaDark else MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            showAlleyGear = false
                            onSelectCategory(cat)
                        }
                        .testTag("shop_cat_${cat.name.lowercase()}")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (showAlleyGear) ArcadeGold else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, if (showAlleyGear) ArcadeGoldDark else MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showAlleyGear = true }
                    .testTag("shop_cat_alley_gear")
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(
                        text = "Balls & Lanes",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (showAlleyGear) ArcadeNavy else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (!showAlleyGear) {
            val items = CosmeticCatalog.byCategory(selectedCategory).filter { !it.isDefaultFree }
            items.forEach { item ->
                val owned = wallet.owns(item.id)
                val equipped = when (item.category) {
                    CosmeticCategory.HAT -> loadout.hatId == item.id
                    CosmeticCategory.COSTUME -> loadout.costumeId == item.id
                    CosmeticCategory.EYEWEAR -> loadout.eyewearId == item.id
                    CosmeticCategory.TITLE -> loadout.titleId == item.id
                }
                val canAfford = wallet.strikeCoins >= item.coinPrice

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        if (equipped) 2.dp else 1.5.dp,
                        if (equipped) ArcadeMint else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onPreviewItem(item) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(item.primaryColor)
                                .border(2.dp, item.secondaryColor, RoundedCornerShape(14.dp))
                        ) {
                            Text(
                                text = item.name.take(2).uppercase(),
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = item.rarity.accentColor.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = item.rarity.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = item.rarity.accentColor,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = {
                                if (owned) onEquipCosmetic(item.id)
                                else if (canAfford) onBuyCosmetic(item.id)
                                else onPreviewItem(item)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = when {
                                    equipped -> ArcadeMint
                                    owned -> ArcadeAqua
                                    canAfford -> ArcadeGold
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                },
                                contentColor = when {
                                    equipped || owned -> Color.White
                                    canAfford -> ArcadeNavy
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("shop_buy_${item.id}")
                        ) {
                            Text(
                                text = when {
                                    equipped -> "Equipped"
                                    owned -> "Equip"
                                    else -> "${item.coinPrice}c"
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        } else {
            // Alley Gear: Balls, Lane Themes, Pin Sets (unlockable with Stars OR Coins!)
            Text(
                text = "Lane Themes (Unlock with Stars or Strike Coins)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            LaneTheme.entries.forEach { theme ->
                val unlocked = progression.totalStars >= theme.requiredStars || wallet.ownsTheme(CosmeticCatalog.laneCoinKey(theme))
                val selected = settings.selectedLaneTheme == theme
                val coinPrice = CosmeticCatalog.laneCoinPrice(theme)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(if (selected) 2.dp else 1.5.dp, if (selected) ArcadeMint else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.verticalGradient(listOf(theme.wallMid, theme.laneMid)))
                                .border(1.5.dp, theme.pitGlow, RoundedCornerShape(12.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(theme.displayName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                text = if (unlocked) "Unlocked" else "Requires ${theme.requiredStars}★ or $coinPrice Coins",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { if (unlocked) onSelectLaneTheme(theme) else onBuyLaneTheme(theme) },
                            enabled = unlocked || wallet.strikeCoins >= coinPrice,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selected) ArcadeMint else if (unlocked) ArcadeAqua else ArcadeGold,
                                contentColor = if (unlocked) Color.White else ArcadeNavy
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(if (selected) "Active" else if (unlocked) "Use" else "${coinPrice}c")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Pin Sets",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            PinSetTheme.entries.forEach { pinTheme ->
                val unlocked = progression.totalStars >= pinTheme.requiredStars || wallet.ownsTheme(CosmeticCatalog.pinCoinKey(pinTheme))
                val selected = settings.selectedPinSetTheme == pinTheme
                val coinPrice = CosmeticCatalog.pinCoinPrice(pinTheme)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(if (selected) 2.dp else 1.5.dp, if (selected) ArcadeMint else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(pinTheme.bodyLight)
                                .border(3.dp, pinTheme.stripeColor, RoundedCornerShape(12.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pinTheme.displayName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                text = if (unlocked) "Unlocked" else "Requires ${pinTheme.requiredStars}★ or $coinPrice Coins",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { if (unlocked) onSelectPinTheme(pinTheme) else onBuyPinTheme(pinTheme) },
                            enabled = unlocked || wallet.strikeCoins >= coinPrice,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selected) ArcadeMint else if (unlocked) ArcadeAqua else ArcadeGold,
                                contentColor = if (unlocked) Color.White else ArcadeNavy
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(if (selected) "Active" else if (unlocked) "Use" else "${coinPrice}c")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Special Bowling Balls",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            BallTheme.entries.filter { it.requiredStars > 0 }.forEach { ball ->
                val unlocked = progression.totalStars >= ball.requiredStars || wallet.ownsTheme(CosmeticCatalog.ballCoinKey(ball))
                val coinPrice = CosmeticCatalog.ballCoinPrice(ball)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        BowlingBallBadge(theme = ball, size = 40.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ball.displayName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                text = if (unlocked) "Unlocked for Match Setup" else "Requires ${ball.requiredStars}★ or $coinPrice Coins",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (unlocked) {
                            Icon(Icons.Filled.Check, contentDescription = "Unlocked", tint = ArcadeMint)
                        } else {
                            Button(
                                onClick = { onBuyBallTheme(ball) },
                                enabled = wallet.strikeCoins >= coinPrice,
                                colors = ButtonDefaults.buttonColors(containerColor = ArcadeGold, contentColor = ArcadeNavy),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("${coinPrice}c")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WardrobeSection(
    wallet: WalletUiState,
    loadout: BowlerLoadout,
    savedProfiles: List<BowlerProfileEntity>,
    selectedSlotIndex: Int,
    onSelectSlot: (Int) -> Unit,
    onEquipCosmetic: (String) -> Unit,
    onSetSkinTone: (Int) -> Unit,
    onSetHairColor: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (savedProfiles.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Saved Pass & Play Bowlers (1–6)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    savedProfiles.forEach { profile ->
                        val selected = profile.slotIndex == selectedSlotIndex
                        val ball = BallTheme.entries.firstOrNull { it.name == profile.ballThemeName }
                            ?: BallTheme.CORAL_SWIRL
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) ArcadeNavy else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                if (selected) 2.dp else 1.5.dp,
                                if (selected) ArcadeGold else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectSlot(profile.slotIndex) }
                                .testTag("wardrobe_profile_slot_${profile.slotIndex}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                StylizedBowlerAvatar(
                                    loadout = profile.toLoadout(),
                                    mood = AvatarMood.NEUTRAL,
                                    size = 30.dp,
                                    ringColor = ball.primaryColor
                                )
                                Text(
                                    text = "P${profile.slotIndex}: ${profile.name}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Skin tone & Hair color picker card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                Text("Skin Tone", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CosmeticCatalog.skinTones.forEachIndexed { idx, color ->
                        val selected = loadout.skinToneIndex == idx
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { onSetSkinTone(idx) }
                                .testTag("wardrobe_skin_$idx")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(if (selected) 3.dp else 1.5.dp, if (selected) ArcadeCoral else MaterialTheme.colorScheme.outline, CircleShape)
                            )
                        }
                    }
                }
                Text("Hair Color", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CosmeticCatalog.hairColors.forEachIndexed { idx, color ->
                        val selected = loadout.hairColorIndex == idx
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { onSetHairColor(idx) }
                                .testTag("wardrobe_hair_$idx")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(if (selected) 3.dp else 1.5.dp, if (selected) ArcadeGold else MaterialTheme.colorScheme.outline, CircleShape)
                            )
                        }
                    }
                }
            }
        }

        // Owned gear by category
        CosmeticCategory.entries.forEach { cat ->
            val ownedItems = CosmeticCatalog.byCategory(cat).filter { wallet.owns(it.id) }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${cat.label} (${ownedItems.size}/${CosmeticCatalog.byCategory(cat).size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    ownedItems.forEach { item ->
                        val equipped = when (cat) {
                            CosmeticCategory.HAT -> loadout.hatId == item.id
                            CosmeticCategory.COSTUME -> loadout.costumeId == item.id
                            CosmeticCategory.EYEWEAR -> loadout.eyewearId == item.id
                            CosmeticCategory.TITLE -> loadout.titleId == item.id
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (equipped) ArcadeCoral.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                if (equipped) 2.dp else 1.5.dp,
                                if (equipped) ArcadeCoral else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onEquipCosmetic(item.id) }
                                .testTag("wardrobe_equip_${item.id}")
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
                                        .background(item.primaryColor)
                                        .border(1.dp, item.secondaryColor, CircleShape)
                                )
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (equipped) {
                                    Icon(Icons.Filled.Check, contentDescription = "Equipped", tint = ArcadeCoral, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
