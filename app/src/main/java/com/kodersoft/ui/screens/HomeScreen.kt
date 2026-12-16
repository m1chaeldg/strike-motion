package com.kodersoft.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.SportsTennis
import androidx.compose.material.icons.filled.SportsVolleyball
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kodersoft.R
import com.kodersoft.data.CareerStatsSummary
import com.kodersoft.model.AppSettings
import com.kodersoft.model.AvatarMood
import com.kodersoft.model.BowlerLoadout
import com.kodersoft.model.CameraLensOption
import com.kodersoft.model.CloudAccountState
import com.kodersoft.model.CloudSyncStatus
import com.kodersoft.model.CosmeticCatalog
import com.kodersoft.model.RewardCalculator
import com.kodersoft.model.WalletUiState
import com.kodersoft.ui.components.ArcadeActionButton
import com.kodersoft.ui.components.StylizedBowlerAvatar
import com.kodersoft.ui.theme.ArcadeAqua
import com.kodersoft.ui.theme.ArcadeAquaDark
import com.kodersoft.ui.theme.ArcadeBerry
import com.kodersoft.ui.theme.ArcadeCoral
import com.kodersoft.ui.theme.ArcadeCoralDark
import com.kodersoft.ui.theme.ArcadeGold
import com.kodersoft.ui.theme.ArcadeGoldDark
import com.kodersoft.ui.theme.ArcadeMint
import com.kodersoft.ui.theme.ArcadeNavy

@Composable
fun HomeScreen(
    settings: AppSettings,
    careerStats: CareerStatsSummary,
    totalStars: Int = 0,
    wallet: WalletUiState = WalletUiState(),
    bowlerLoadout: BowlerLoadout = BowlerLoadout(),
    cloudAccount: CloudAccountState = CloudAccountState(),
    onPlayMatch: () -> Unit,
    onPlayCourt: () -> Unit = {},
    onPlaySoccer: () -> Unit = {},
    onPlayJuglr: () -> Unit = {},
    onPlayAirSlash: () -> Unit = {},
    onOpenProShop: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHallOfFame: () -> Unit,
    onOpenPlayHistory: () -> Unit = {},
    onOpenTutorial: () -> Unit,
    onQuickFlipCamera: () -> Unit
) {
    BoxWithConstraints(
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
        val isWideTv = maxWidth > maxHeight && maxWidth >= 600.dp

        if (isWideTv) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp, vertical = 18.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .weight(1.18f)
                        .fillMaxHeight()
                ) {
                    HomeTopBar(
                        settings = settings,
                        totalStars = totalStars,
                        onOpenUnlocks = onOpenHallOfFame,
                        onQuickFlipCamera = onQuickFlipCamera,
                        onOpenTutorial = onOpenTutorial,
                        onOpenSettings = onOpenSettings
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    HeroBannerCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    TvStandTipCard(settings = settings, onClick = onOpenSettings)
                }

                Column(
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(0.92f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                ) {
                    BowlerProfileRewardCard(
                        loadout = bowlerLoadout,
                        wallet = wallet,
                        cloudAccount = cloudAccount,
                        onClick = onOpenProShop
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    StatsRibbon(careerStats = careerStats, onClick = onOpenPlayHistory)
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ArcadeActionButton(
                            text = stringResource(R.string.cta_play_match),
                            icon = Icons.Filled.PlayArrow,
                            containerColor = ArcadeCoral,
                            rimColor = ArcadeCoralDark,
                            onClick = onPlayMatch,
                            testTagName = "home_play_button",
                            modifier = Modifier.weight(1f)
                        )
                        ArcadeActionButton(
                            text = stringResource(R.string.cta_play_court),
                            icon = Icons.Filled.SportsTennis,
                            containerColor = ArcadeMint,
                            rimColor = Color(0xFF0A8F5E),
                            contentColor = ArcadeNavy,
                            onClick = onPlayCourt,
                            testTagName = "home_play_court_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ArcadeActionButton(
                            text = stringResource(R.string.cta_play_soccer),
                            icon = Icons.Filled.SportsSoccer,
                            containerColor = ArcadeAqua,
                            rimColor = ArcadeAquaDark,
                            onClick = onPlaySoccer,
                            testTagName = "home_play_soccer_button",
                            modifier = Modifier.weight(1f)
                        )
                        ArcadeActionButton(
                            text = stringResource(R.string.cta_play_juglr),
                            icon = Icons.Filled.SportsVolleyball,
                            containerColor = ArcadeGold,
                            rimColor = Color(0xFFB38600),
                            contentColor = ArcadeNavy,
                            onClick = onPlayJuglr,
                            testTagName = "home_play_juglr_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    ArcadeActionButton(
                        text = stringResource(R.string.cta_play_airslash),
                        icon = Icons.Outlined.Whatshot,
                        containerColor = ArcadeCoral,
                        rimColor = ArcadeCoralDark,
                        onClick = onPlayAirSlash,
                        testTagName = "home_play_airslash_button"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ArcadeActionButton(
                            text = "Shop & Gifts",
                            icon = if (wallet.giftTokens > 0) Icons.Filled.Redeem else Icons.Filled.Storefront,
                            containerColor = ArcadeBerry,
                            rimColor = Color(0xFF9C1F68),
                            onClick = onOpenProShop,
                            testTagName = "home_pro_shop_button",
                            modifier = Modifier.weight(1f)
                        )
                        ArcadeActionButton(
                            text = stringResource(R.string.cta_hall_of_fame),
                            icon = Icons.Filled.EmojiEvents,
                            containerColor = ArcadeGold,
                            rimColor = ArcadeGoldDark,
                            contentColor = ArcadeNavy,
                            onClick = onOpenHallOfFame,
                            testTagName = "home_hall_of_fame_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    ArcadeActionButton(
                        text = stringResource(R.string.cta_play_history),
                        icon = Icons.Filled.History,
                        containerColor = ArcadeNavy,
                        rimColor = Color(0xFF0B1426),
                        onClick = onOpenPlayHistory,
                        testTagName = "home_play_history_button"
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                HomeTopBar(
                    settings = settings,
                    totalStars = totalStars,
                    onOpenUnlocks = onOpenHallOfFame,
                    onQuickFlipCamera = onQuickFlipCamera,
                    onOpenTutorial = onOpenTutorial,
                    onOpenSettings = onOpenSettings
                )
                Spacer(modifier = Modifier.height(14.dp))
                BowlerProfileRewardCard(
                    loadout = bowlerLoadout,
                    wallet = wallet,
                    cloudAccount = cloudAccount,
                    onClick = onOpenProShop
                )
                Spacer(modifier = Modifier.height(14.dp))
                HeroBannerCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(188.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                StatsRibbon(careerStats = careerStats, onClick = onOpenPlayHistory)
                Spacer(modifier = Modifier.height(16.dp))
                ArcadeActionButton(
                    text = stringResource(R.string.cta_play_match),
                    icon = Icons.Filled.PlayArrow,
                    containerColor = ArcadeCoral,
                    rimColor = ArcadeCoralDark,
                    onClick = onPlayMatch,
                    testTagName = "home_play_button"
                )
                Spacer(modifier = Modifier.height(10.dp))
                ArcadeActionButton(
                    text = stringResource(R.string.cta_play_court),
                    icon = Icons.Filled.SportsTennis,
                    containerColor = ArcadeMint,
                    rimColor = Color(0xFF0A8F5E),
                    contentColor = ArcadeNavy,
                    onClick = onPlayCourt,
                    testTagName = "home_play_court_button"
                )
                Spacer(modifier = Modifier.height(10.dp))
                ArcadeActionButton(
                    text = stringResource(R.string.cta_play_soccer),
                    icon = Icons.Filled.SportsSoccer,
                    containerColor = ArcadeAqua,
                    rimColor = ArcadeAquaDark,
                    onClick = onPlaySoccer,
                    testTagName = "home_play_soccer_button"
                )
                Spacer(modifier = Modifier.height(10.dp))
                ArcadeActionButton(
                    text = stringResource(R.string.cta_play_juglr),
                    icon = Icons.Filled.SportsVolleyball,
                    containerColor = ArcadeGold,
                    rimColor = Color(0xFFB38600),
                    contentColor = ArcadeNavy,
                    onClick = onPlayJuglr,
                    testTagName = "home_play_juglr_button"
                )
                Spacer(modifier = Modifier.height(10.dp))
                ArcadeActionButton(
                    text = stringResource(R.string.cta_play_airslash),
                    icon = Icons.Filled.Whatshot,
                    containerColor = ArcadeCoral,
                    rimColor = ArcadeCoralDark,
                    onClick = onPlayAirSlash,
                    testTagName = "home_play_airslash_button"
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ArcadeActionButton(
                        text = if (wallet.giftTokens > 0) "Gifts (${wallet.giftTokens})" else "Pro Shop",
                        icon = if (wallet.giftTokens > 0) Icons.Filled.Redeem else Icons.Filled.Storefront,
                        containerColor = ArcadeBerry,
                        rimColor = Color(0xFF9C1F68),
                        onClick = onOpenProShop,
                        testTagName = "home_pro_shop_button",
                        modifier = Modifier.weight(1f)
                    )
                    ArcadeActionButton(
                        text = stringResource(R.string.cta_hall_of_fame),
                        icon = Icons.Filled.EmojiEvents,
                        containerColor = ArcadeGold,
                        rimColor = ArcadeGoldDark,
                        contentColor = ArcadeNavy,
                        onClick = onOpenHallOfFame,
                        testTagName = "home_hall_of_fame_button",
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ArcadeActionButton(
                        text = stringResource(R.string.cta_play_history),
                        icon = Icons.Filled.History,
                        containerColor = ArcadeNavy,
                        rimColor = Color(0xFF0B1426),
                        onClick = onOpenPlayHistory,
                        testTagName = "home_play_history_button",
                        modifier = Modifier.weight(1f)
                    )
                    ArcadeActionButton(
                        text = stringResource(R.string.cta_camera_setup),
                        icon = Icons.Filled.Videocam,
                        containerColor = ArcadeAqua,
                        rimColor = ArcadeAquaDark,
                        onClick = onOpenSettings,
                        testTagName = "home_camera_setup_button",
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                TvStandTipCard(settings = settings, onClick = onOpenSettings)
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun BowlerProfileRewardCard(
    loadout: BowlerLoadout,
    wallet: WalletUiState,
    cloudAccount: CloudAccountState,
    onClick: () -> Unit
) {
    val titleName = CosmeticCatalog.byId(loadout.titleId)?.name ?: "Alley Rookie"
    val headingText = if (cloudAccount.displayName.isNotBlank() && cloudAccount.displayName != "Bowler") {
        "${cloudAccount.displayName} • $titleName"
    } else {
        titleName
    }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            2.dp,
            if (wallet.giftTokens > 0) ArcadeBerry else MaterialTheme.colorScheme.outline
        ),
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("home_bowler_profile_card")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            StylizedBowlerAvatar(
                loadout = loadout,
                mood = if (wallet.giftTokens > 0) AvatarMood.CHEER else AvatarMood.NEUTRAL,
                size = 64.dp,
                ringColor = if (wallet.giftTokens > 0) ArcadeBerry else ArcadeGold
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = headingText,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            val syncIcon = when (cloudAccount.syncStatus) {
                                CloudSyncStatus.SYNCED -> Icons.Filled.CloudDone
                                CloudSyncStatus.SYNCING -> Icons.Filled.CloudSync
                                CloudSyncStatus.OFFLINE_OR_ERROR -> Icons.Filled.CloudOff
                                CloudSyncStatus.IDLE -> Icons.Filled.CloudDone
                            }
                            val syncTint = when (cloudAccount.syncStatus) {
                                CloudSyncStatus.SYNCED -> ArcadeMint
                                CloudSyncStatus.SYNCING -> ArcadeAqua
                                CloudSyncStatus.OFFLINE_OR_ERROR -> ArcadeCoral
                                CloudSyncStatus.IDLE -> ArcadeAqua
                            }
                            Icon(
                                imageVector = syncIcon,
                                contentDescription = cloudAccount.syncStatus.label,
                                tint = syncTint,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${cloudAccount.syncStatus.label} • Tap for Pro Shop",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (wallet.giftTokens > 0) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ArcadeBerry
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "${wallet.giftTokens} GIFT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ArcadeGold.copy(alpha = 0.22f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = ArcadeGold, modifier = Modifier.size(15.dp))
                            Text(
                                text = "${wallet.strikeCoins} Coins",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Gift Meter ${wallet.rewardMeterPoints}/${RewardCalculator.POINTS_PER_GIFT_TOKEN}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LinearProgressIndicator(
                            progress = { (wallet.rewardMeterPoints / RewardCalculator.POINTS_PER_GIFT_TOKEN.toFloat()).coerceIn(0f, 1f) },
                            color = ArcadeMint,
                            trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTopBar(
    settings: AppSettings,
    totalStars: Int,
    onOpenUnlocks: () -> Unit,
    onQuickFlipCamera: () -> Unit,
    onOpenTutorial: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = stringResource(R.string.tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ArcadeGold,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenUnlocks)
                    .testTag("home_stars_chip")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = "Total Stars",
                        tint = ArcadeNavy,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "$totalStars",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArcadeNavy,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ArcadeNavy,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onQuickFlipCamera)
                    .testTag("home_flip_camera_chip")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Cameraswitch,
                        contentDescription = stringResource(R.string.cd_flip_camera),
                        tint = ArcadeAqua,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (settings.cameraLens == CameraLensOption.BACK) "Back" else "Front",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
            ) {
                IconButton(
                    onClick = onOpenTutorial,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("home_tutorial_icon")
                ) {
                    Icon(
                        imageVector = Icons.Filled.HelpOutline,
                        contentDescription = "How to Play Guide",
                        tint = ArcadeAqua
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
            ) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("home_settings_icon")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroBannerCard(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        shadowElevation = 6.dp,
        border = BorderStroke(3.dp, MaterialTheme.colorScheme.surface),
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_arcade_alley_1797353253193),
                contentDescription = stringResource(R.string.cd_hero_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, ArcadeNavy.copy(alpha = 0.72f)),
                            startY = 120f
                        )
                    )
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ArcadeMint
                    ) {
                        Text(
                            text = "MOTION CONTROLLER READY",
                            style = MaterialTheme.typography.labelSmall,
                            color = ArcadeNavy,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Swing Your Arm. Rule The Arena.",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun StatsRibbon(
    careerStats: CareerStatsSummary,
    onClick: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("home_stats_ribbon")
    ) {
        StatPillCard(
            icon = Icons.Filled.EmojiEvents,
            iconTint = ArcadeGold,
            label = "Best Score",
            value = careerStats.highScore.toString(),
            modifier = Modifier.weight(1f)
        )
        StatPillCard(
            icon = Icons.Outlined.Whatshot,
            iconTint = ArcadeCoral,
            label = "Strikes",
            value = careerStats.totalStrikes.toString(),
            modifier = Modifier.weight(1f)
        )
        StatPillCard(
            icon = Icons.Filled.SportsScore,
            iconTint = ArcadeAqua,
            label = "Matches",
            value = careerStats.totalMatches.toString(),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StatPillCard(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TvStandTipCard(settings: AppSettings, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ArcadeNavy,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("home_tv_tip_card")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(ArcadeAqua.copy(alpha = 0.22f))
            ) {
                Icon(
                    imageVector = Icons.Filled.Tv,
                    contentDescription = null,
                    tint = ArcadeAqua,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "TV Cast Living-Room Tip",
                    style = MaterialTheme.typography.titleSmall,
                    color = ArcadeGold
                )
                Text(
                    text = "Prop phone below your TV with ${settings.cameraLens.label}. Raise hand overhead to start hands-free!",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }
    }
}
