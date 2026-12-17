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

