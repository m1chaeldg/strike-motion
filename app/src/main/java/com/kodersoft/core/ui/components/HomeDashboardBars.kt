package com.kodersoft.core.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kodersoft.R
import com.kodersoft.core.data.CareerStatsSummary
import com.kodersoft.core.model.CloudSyncStatus
import com.kodersoft.games.registry.DashboardBackgroundTheme
import com.kodersoft.games.registry.DashboardLayoutMode
import com.kodersoft.games.registry.DashboardPreferences
import com.kodersoft.games.registry.DashboardSortMode
import com.kodersoft.games.registry.GameCatalog
import com.kodersoft.games.registry.GameDashboardItem
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.AvatarMood
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.CameraLensOption
import com.kodersoft.core.model.CloudAccountState
import com.kodersoft.core.model.CosmeticCatalog
import com.kodersoft.core.model.RewardCalculator
import com.kodersoft.core.model.WalletUiState
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeBerry
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy

@Composable
fun DashboardTopBar(
    settings: AppSettings,
    totalStars: Int,
    motionNavEnabled: Boolean,
    isExternalTvActive: Boolean,
    targets: MutableMap<String, MotionHitTarget>,
    hoveredTargetId: String?,
    onToggleMotionNav: () -> Unit,
    onOpenUnlocks: () -> Unit,
    onQuickFlipCamera: () -> Unit,
    onOpenTutorial: () -> Unit,
    onOpenSettings: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isCompactWidth = maxWidth < 560.dp

        if (isCompactWidth) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    DashboardTitleBlock(
                        isExternalTvActive = isExternalTvActive,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DashboardTutorialButton(
                            targets = targets,
                            hoveredTargetId = hoveredTargetId,
                            onOpenTutorial = onOpenTutorial
                        )
                        DashboardSettingsButton(
                            targets = targets,
                            hoveredTargetId = hoveredTargetId,
                            onOpenSettings = onOpenSettings
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    DashboardMotionNavChip(
                        motionNavEnabled = motionNavEnabled,
                        targets = targets,
                        hoveredTargetId = hoveredTargetId,
                        onToggleMotionNav = onToggleMotionNav
                    )
                    DashboardStarsChip(
                        totalStars = totalStars,
                        targets = targets,
                        hoveredTargetId = hoveredTargetId,
                        onOpenUnlocks = onOpenUnlocks
                    )
                    DashboardFlipCameraChip(
                        settings = settings,
                        targets = targets,
                        hoveredTargetId = hoveredTargetId,
                        onQuickFlipCamera = onQuickFlipCamera
                    )
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                DashboardTitleBlock(
                    isExternalTvActive = isExternalTvActive,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DashboardMotionNavChip(
                        motionNavEnabled = motionNavEnabled,
                        targets = targets,
                        hoveredTargetId = hoveredTargetId,
                        onToggleMotionNav = onToggleMotionNav
                    )
                    DashboardStarsChip(
                        totalStars = totalStars,
                        targets = targets,
                        hoveredTargetId = hoveredTargetId,
                        onOpenUnlocks = onOpenUnlocks
                    )
                    DashboardFlipCameraChip(
                        settings = settings,
                        targets = targets,
                        hoveredTargetId = hoveredTargetId,
                        onQuickFlipCamera = onQuickFlipCamera
                    )
                    DashboardTutorialButton(
                        targets = targets,
                        hoveredTargetId = hoveredTargetId,
                        onOpenTutorial = onOpenTutorial
                    )
                    DashboardSettingsButton(
                        targets = targets,
                        hoveredTargetId = hoveredTargetId,
                        onOpenSettings = onOpenSettings
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardTitleBlock(
    isExternalTvActive: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isExternalTvActive) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ArcadeMint.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, ArcadeMint)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.Filled.Tv, contentDescription = null, tint = ArcadeMint, modifier = Modifier.size(12.dp))
                        Text(
                            text = "TV",
                            style = MaterialTheme.typography.labelSmall,
                            color = ArcadeMint,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
        Text(
            text = stringResource(R.string.tagline),
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.72f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DashboardMotionNavChip(
    motionNavEnabled: Boolean,
    targets: MutableMap<String, MotionHitTarget>,
    hoveredTargetId: String?,
    onToggleMotionNav: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (motionNavEnabled) ArcadeMint else ArcadeNavy.copy(alpha = 0.88f),
        border = BorderStroke(
            1.5.dp,
            if (hoveredTargetId == "top_motion_nav") ArcadeGold
            else if (motionNavEnabled) Color.White
            else ArcadeAqua.copy(alpha = 0.65f)
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .registerMotionTarget("top_motion_nav", targets = targets, onTrigger = onToggleMotionNav)
            .clickable(onClick = onToggleMotionNav)
            .testTag("dashboard_motion_nav_toggle")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.PanTool,
                contentDescription = "Toggle Motion Navigation",
                tint = if (motionNavEnabled) ArcadeNavy else ArcadeMint,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = if (motionNavEnabled) "Motion ON" else "Motion TV",
                style = MaterialTheme.typography.labelMedium,
                color = if (motionNavEnabled) ArcadeNavy else Color.White,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun DashboardStarsChip(
    totalStars: Int,
    targets: MutableMap<String, MotionHitTarget>,
    hoveredTargetId: String?,
    onOpenUnlocks: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ArcadeGold,
        border = if (hoveredTargetId == "top_stars") BorderStroke(2.dp, Color.White) else null,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .registerMotionTarget("top_stars", targets = targets, onTrigger = onOpenUnlocks)
            .clickable(onClick = onOpenUnlocks)
            .testTag("home_stars_chip")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Icon(Icons.Filled.Star, contentDescription = "Total Stars", tint = ArcadeNavy, modifier = Modifier.size(16.dp))
            Text(
                text = "$totalStars",
                style = MaterialTheme.typography.labelLarge,
                color = ArcadeNavy,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun DashboardFlipCameraChip(
    settings: AppSettings,
    targets: MutableMap<String, MotionHitTarget>,
    hoveredTargetId: String?,
    onQuickFlipCamera: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ArcadeNavy.copy(alpha = 0.88f),
        border = BorderStroke(1.5.dp, if (hoveredTargetId == "top_flip_cam") ArcadeGold else Color.White.copy(alpha = 0.22f)),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .registerMotionTarget("top_flip_cam", targets = targets, onTrigger = onQuickFlipCamera)
            .clickable(onClick = onQuickFlipCamera)
            .testTag("home_flip_camera_chip")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Cameraswitch,
                contentDescription = stringResource(R.string.cd_flip_camera),
                tint = ArcadeAqua,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = if (settings.cameraLens == CameraLensOption.BACK) "Back" else "Front",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White
            )
        }
    }
}

@Composable
private fun DashboardTutorialButton(
    targets: MutableMap<String, MotionHitTarget>,
    hoveredTargetId: String?,
    onOpenTutorial: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = ArcadeNavy.copy(alpha = 0.88f),
        border = BorderStroke(1.5.dp, if (hoveredTargetId == "top_tutorial") ArcadeGold else Color.White.copy(alpha = 0.22f))
    ) {
        IconButton(
            onClick = onOpenTutorial,
            modifier = Modifier
                .size(48.dp)
                .registerMotionTarget("top_tutorial", targets = targets, onTrigger = onOpenTutorial)
                .testTag("home_tutorial_icon")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                contentDescription = "How to Play Guide",
                tint = ArcadeAqua
            )
        }
    }
}

@Composable
private fun DashboardSettingsButton(
    targets: MutableMap<String, MotionHitTarget>,
    hoveredTargetId: String?,
    onOpenSettings: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = ArcadeNavy.copy(alpha = 0.88f),
        border = BorderStroke(1.5.dp, if (hoveredTargetId == "top_settings") ArcadeGold else Color.White.copy(alpha = 0.22f))
    ) {
        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .size(48.dp)
                .registerMotionTarget("top_settings", targets = targets, onTrigger = onOpenSettings)
                .testTag("home_settings_icon")
        ) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = stringResource(R.string.cd_settings),
                tint = Color.White
            )
        }
    }
}

@Composable
fun DashboardControlsRibbon(
    prefs: DashboardPreferences,
    targets: MutableMap<String, MotionHitTarget>,
    hoveredTargetId: String?,
    allGames: List<GameDashboardItem> = emptyList(),
    onSelectLayoutMode: (DashboardLayoutMode) -> Unit,
    onSelectSortMode: (DashboardSortMode) -> Unit,
    onToggleGroupByCategory: (Boolean) -> Unit = {},
    onSelectCategoryFilter: (String?) -> Unit = {},
    onCycleBackgroundTheme: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isCompactWidth = maxWidth < 560.dp

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isCompactWidth) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    DashboardLayoutSwitcher(
                        selectedMode = prefs.layoutMode,
                        targets = targets,
                        hoveredTargetId = hoveredTargetId,
                        onSelectLayoutMode = onSelectLayoutMode
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState())
                    ) {
                        DashboardGroupToggleChip(
                            isGrouped = prefs.groupByCategory,
                            targets = targets,
                            hoveredTargetId = hoveredTargetId,
                            onToggleGroupByCategory = onToggleGroupByCategory
                        )
                        DashboardBackgroundChip(
                            theme = prefs.backgroundTheme,
                            targets = targets,
                            hoveredTargetId = hoveredTargetId,
                            onCycleBackgroundTheme = onCycleBackgroundTheme
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    DashboardSortPills(
                        selectedSortMode = prefs.sortMode,
                        targets = targets,
                        hoveredTargetId = hoveredTargetId,
                        onSelectSortMode = onSelectSortMode
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    DashboardLayoutSwitcher(
                        selectedMode = prefs.layoutMode,
                        targets = targets,
                        hoveredTargetId = hoveredTargetId,
                        onSelectLayoutMode = onSelectLayoutMode
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState())
                    ) {
                        DashboardGroupToggleChip(
                            isGrouped = prefs.groupByCategory,
                            targets = targets,
                            hoveredTargetId = hoveredTargetId,
                            onToggleGroupByCategory = onToggleGroupByCategory
                        )
                        DashboardSortPills(
                            selectedSortMode = prefs.sortMode,
                            targets = targets,
                            hoveredTargetId = hoveredTargetId,
                            onSelectSortMode = onSelectSortMode
                        )
                        DashboardBackgroundChip(
                            theme = prefs.backgroundTheme,
                            targets = targets,
                            hoveredTargetId = hoveredTargetId,
                            onCycleBackgroundTheme = onCycleBackgroundTheme
                        )
                    }
                }
            }

            if (prefs.groupByCategory || prefs.sortMode == DashboardSortMode.CATEGORY || prefs.selectedCategory != null) {
                DashboardCategoryFilterStrip(
                    allGames = allGames,
                    selectedCategory = prefs.selectedCategory,
                    targets = targets,
                    hoveredTargetId = hoveredTargetId,
                    onSelectCategoryFilter = onSelectCategoryFilter
                )
            }
        }
    }
}

@Composable
private fun DashboardLayoutSwitcher(
    selectedMode: DashboardLayoutMode,
    targets: MutableMap<String, MotionHitTarget>,
    hoveredTargetId: String?,
    onSelectLayoutMode: (DashboardLayoutMode) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ArcadeNavy.copy(alpha = 0.88f),
        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.18f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(4.dp)
        ) {
            DashboardLayoutMode.entries.forEach { mode ->
                val selected = selectedMode == mode
                val targetId = "layout_${mode.name}"
                val isHovered = hoveredTargetId == targetId
                val icon = when (mode) {
                    DashboardLayoutMode.TILE -> Icons.Filled.ViewAgenda
                    DashboardLayoutMode.GRID -> Icons.Filled.GridView
                    DashboardLayoutMode.LIST -> Icons.AutoMirrored.Filled.ViewList
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = when {
                        selected -> ArcadeAqua
                        isHovered -> ArcadeGold.copy(alpha = 0.3f)
                        else -> Color.Transparent
                    },
                    border = if (isHovered && !selected) BorderStroke(1.5.dp, ArcadeGold) else null,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .registerMotionTarget(targetId, targets = targets) { onSelectLayoutMode(mode) }
                        .clickable { onSelectLayoutMode(mode) }
                        .testTag("dashboard_layout_${mode.name.lowercase()}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = mode.label,
                            tint = if (selected) ArcadeNavy else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) ArcadeNavy else Color.White.copy(alpha = 0.85f),
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardGroupToggleChip(
    isGrouped: Boolean,
    targets: MutableMap<String, MotionHitTarget>,
    hoveredTargetId: String?,
    onToggleGroupByCategory: (Boolean) -> Unit
) {
    val isGroupHovered = hoveredTargetId == "toggle_group_category"
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isGrouped) ArcadeMint else ArcadeNavy.copy(alpha = 0.86f),
        border = BorderStroke(
            1.5.dp,
            if (isGroupHovered) Color.White else if (isGrouped) ArcadeMint else ArcadeMint.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .registerMotionTarget("toggle_group_category", targets = targets) {
                onToggleGroupByCategory(!isGrouped)
            }
            .clickable { onToggleGroupByCategory(!isGrouped) }
            .testTag("dashboard_group_category_toggle")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Category,
                contentDescription = "Group games by category",
                tint = if (isGrouped) ArcadeNavy else ArcadeMint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (isGrouped) "Grouped" else "Group",
                style = MaterialTheme.typography.labelMedium,
                color = if (isGrouped) ArcadeNavy else Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun DashboardSortPills(
    selectedSortMode: DashboardSortMode,
    targets: MutableMap<String, MotionHitTarget>,
    hoveredTargetId: String?,
    onSelectSortMode: (DashboardSortMode) -> Unit
) {
    DashboardSortMode.entries.forEach { sortMode ->
        val selected = selectedSortMode == sortMode
        val targetId = "sort_${sortMode.name}"
        val isHovered = hoveredTargetId == targetId
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (selected) ArcadeGold else ArcadeNavy.copy(alpha = 0.86f),
            border = BorderStroke(
                1.5.dp,
                if (isHovered) Color.White else if (selected) ArcadeGold else Color.White.copy(alpha = 0.18f)
            ),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .registerMotionTarget(targetId, targets = targets) { onSelectSortMode(sortMode) }
                .clickable { onSelectSortMode(sortMode) }
                .testTag("dashboard_sort_${sortMode.name.lowercase()}")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = sortMode.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) ArcadeNavy else Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun DashboardBackgroundChip(
    theme: DashboardBackgroundTheme,
    targets: MutableMap<String, MotionHitTarget>,
    hoveredTargetId: String?,
    onCycleBackgroundTheme: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ArcadeNavy.copy(alpha = 0.86f),
        border = BorderStroke(
            1.5.dp,
            if (hoveredTargetId == "cycle_bg") ArcadeGold else ArcadeAqua.copy(alpha = 0.55f)
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .registerMotionTarget("cycle_bg", targets = targets, onTrigger = onCycleBackgroundTheme)
            .clickable(onClick = onCycleBackgroundTheme)
            .testTag("dashboard_background_chip")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Wallpaper,
                contentDescription = "Cycle Dashboard Background",
                tint = ArcadeAqua,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = theme.label,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun DashboardCategoryFilterStrip(
    allGames: List<GameDashboardItem>,
    selectedCategory: String?,
    targets: MutableMap<String, MotionHitTarget>,
    hoveredTargetId: String?,
    onSelectCategoryFilter: (String?) -> Unit
) {
    val countsByCategory = allGames.groupingBy { it.entry.category }.eachCount()
    val totalCount = if (allGames.isNotEmpty()) allGames.size else GameCatalog.entries.size
    val fallbackCounts = GameCatalog.entries.groupingBy { it.category }.eachCount()

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        val allSelected = selectedCategory == null
        val allHovered = hoveredTargetId == "cat_filter_all"
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (allSelected) ArcadeAqua else ArcadeNavy.copy(alpha = 0.84f),
            border = BorderStroke(
                1.5.dp,
                if (allHovered) ArcadeGold else if (allSelected) ArcadeAqua else Color.White.copy(alpha = 0.22f)
            ),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .registerMotionTarget("cat_filter_all", targets = targets) { onSelectCategoryFilter(null) }
                .clickable { onSelectCategoryFilter(null) }
                .testTag("dashboard_category_filter_all")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "All ($totalCount)",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (allSelected) ArcadeNavy else Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        GameCatalog.categoryOrder.forEach { category ->
            val count = countsByCategory[category] ?: (fallbackCounts[category] ?: 0)
            if (count > 0) {
                val slug = category.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
                val selected = selectedCategory == category
                val targetId = "cat_filter_$slug"
                val isHovered = hoveredTargetId == targetId
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) ArcadeGold else ArcadeNavy.copy(alpha = 0.84f),
                    border = BorderStroke(
                        1.5.dp,
                        if (isHovered) Color.White else if (selected) ArcadeGold else Color.White.copy(alpha = 0.20f)
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .registerMotionTarget(targetId, targets = targets) {
                            onSelectCategoryFilter(if (selected) null else category)
                        }
                        .clickable { onSelectCategoryFilter(if (selected) null else category) }
                        .testTag("dashboard_category_filter_$slug")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "$category ($count)",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) ArcadeNavy else Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardProfileAndQuickActions(
    loadout: BowlerLoadout,
    wallet: WalletUiState,
    careerStats: CareerStatsSummary,
    cloudAccount: CloudAccountState,
    targets: MutableMap<String, MotionHitTarget>,
    hoveredTargetId: String?,
    onOpenProShop: () -> Unit,
    onOpenHallOfFame: () -> Unit,
    onOpenPlayHistory: () -> Unit,
    onRetryCloudSync: () -> Unit = {}
) {
    val titleName = CosmeticCatalog.byId(loadout.titleId)?.name ?: "Alley Rookie"
    val headingText = if (cloudAccount.displayName.isNotBlank() && cloudAccount.displayName != "Bowler") {
        "${cloudAccount.displayName} \u2022 $titleName"
    } else {
        titleName
    }
    val isSignedInCloudAccount = cloudAccount.userId.isNotBlank() &&
        cloudAccount.displayName != "Local Player"
    val (syncLabel, syncColor, syncIcon) = when {
        !isSignedInCloudAccount -> Triple("Local Mode", Color.White.copy(alpha = 0.7f), Icons.Filled.CloudOff)
        cloudAccount.syncStatus == CloudSyncStatus.SYNCED -> Triple("Cloud Synced", ArcadeMint, Icons.Filled.CloudDone)
        cloudAccount.syncStatus == CloudSyncStatus.SYNCING -> Triple("Syncing...", ArcadeAqua, Icons.Filled.CloudSync)
        else -> Triple("Sync Retry", ArcadeCoral, Icons.Filled.CloudOff)
    }
    val canTapRetry = isSignedInCloudAccount && cloudAccount.syncStatus == CloudSyncStatus.OFFLINE_OR_ERROR

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ArcadeNavy.copy(alpha = 0.86f),
        border = BorderStroke(
            1.5.dp,
            if (hoveredTargetId == "quick_pro_shop") ArcadeGold
            else if (wallet.giftTokens > 0) ArcadeBerry
            else Color.White.copy(alpha = 0.16f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .registerMotionTarget("quick_pro_shop", targets = targets, onTrigger = onOpenProShop)
            .clickable(onClick = onOpenProShop)
            .testTag("home_bowler_profile_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StylizedBowlerAvatar(
                    loadout = loadout,
                    mood = if (wallet.giftTokens > 0) AvatarMood.CHEER else AvatarMood.NEUTRAL,
                    size = 52.dp,
                    ringColor = if (wallet.giftTokens > 0) ArcadeBerry else ArcadeGold
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = headingText,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = syncColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, syncColor.copy(alpha = 0.45f)),
                            modifier = if (canTapRetry) {
                                Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onRetryCloudSync)
                                    .testTag("home_cloud_sync_badge")
                            } else {
                                Modifier.testTag("home_cloud_sync_badge")
                            }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = syncIcon,
                                    contentDescription = syncLabel,
                                    tint = syncColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = syncLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = syncColor,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = ArcadeGold, modifier = Modifier.size(14.dp))
                            Text(
                                text = "${wallet.strikeCoins}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ArcadeGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "\u2022 Best ${careerStats.highScore} \u2022 ${careerStats.totalMatches} Matches",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { (wallet.rewardMeterPoints / RewardCalculator.POINTS_PER_GIFT_TOKEN.toFloat()).coerceIn(0f, 1f) },
                        color = ArcadeMint,
                        trackColor = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }

                if (wallet.giftTokens > 0) {
                    Surface(shape = RoundedCornerShape(10.dp), color = ArcadeBerry) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Text(
                                text = "${wallet.giftTokens}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                QuickNavActionChip(
                    label = if (wallet.giftTokens > 0) "Gifts (${wallet.giftTokens})" else "Pro Shop",
                    icon = if (wallet.giftTokens > 0) Icons.Filled.Redeem else Icons.Filled.Storefront,
                    accent = ArcadeBerry,
                    isHovered = hoveredTargetId == "nav_pro_shop",
                    testTagName = "home_pro_shop_button",
                    modifier = Modifier
                        .weight(1f)
                        .registerMotionTarget("nav_pro_shop", targets = targets, onTrigger = onOpenProShop),
                    onClick = onOpenProShop
                )
                QuickNavActionChip(
                    label = "Hall of Fame",
                    icon = Icons.Filled.EmojiEvents,
                    accent = ArcadeGold,
                    isHovered = hoveredTargetId == "nav_hof",
                    testTagName = "home_hall_of_fame_button",
                    modifier = Modifier
                        .weight(1f)
                        .registerMotionTarget("nav_hof", targets = targets, onTrigger = onOpenHallOfFame),
                    onClick = onOpenHallOfFame
                )
                QuickNavActionChip(
                    label = "History",
                    icon = Icons.Filled.History,
                    accent = ArcadeAqua,
                    isHovered = hoveredTargetId == "nav_history",
                    testTagName = "home_play_history_button",
                    modifier = Modifier
                        .weight(1f)
                        .registerMotionTarget("nav_history", targets = targets, onTrigger = onOpenPlayHistory),
                    onClick = onOpenPlayHistory
                )
            }
        }
    }
}

@Composable
private fun QuickNavActionChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    isHovered: Boolean,
    testTagName: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.08f),
        border = BorderStroke(
            1.5.dp,
            if (isHovered) ArcadeGold else accent.copy(alpha = 0.55f)
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTagName)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
