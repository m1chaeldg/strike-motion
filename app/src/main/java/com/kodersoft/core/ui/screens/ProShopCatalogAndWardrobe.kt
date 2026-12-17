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
internal fun ProShopCatalogSection(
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
                                text = if (unlocked) "Unlocked" else "Requires ${theme.requiredStars}â˜… or $coinPrice Coins",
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
                                text = if (unlocked) "Unlocked" else "Requires ${pinTheme.requiredStars}â˜… or $coinPrice Coins",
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
                                text = if (unlocked) "Unlocked for Match Setup" else "Requires ${ball.requiredStars}â˜… or $coinPrice Coins",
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
internal fun WardrobeSection(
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
                    text = "Saved Pass & Play Bowlers (1â€“6)",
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
