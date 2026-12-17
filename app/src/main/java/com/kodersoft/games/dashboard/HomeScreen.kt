package com.kodersoft.games.dashboard

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.kodersoft.core.data.CareerStatsSummary
import com.kodersoft.games.registry.DashboardBackgroundTheme
import com.kodersoft.games.registry.DashboardLayoutMode
import com.kodersoft.games.registry.DashboardPreferences
import com.kodersoft.games.registry.DashboardSortMode
import com.kodersoft.games.registry.GameCatalog
import com.kodersoft.games.registry.GameDashboardItem
import com.kodersoft.games.registry.GameId
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.CloudAccountState
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.model.TrackingPhase
import com.kodersoft.core.model.WalletUiState
import com.kodersoft.core.motion.DashboardCursorFrame
import com.kodersoft.core.motion.DashboardMotionProcessor
import com.kodersoft.core.motion.PoseCameraView
import com.kodersoft.core.ui.components.DashboardAtmosphericBackground
import com.kodersoft.core.ui.components.DashboardControlsRibbon
import com.kodersoft.core.ui.components.DashboardProfileAndQuickActions
import com.kodersoft.core.ui.components.DashboardTopBar
import com.kodersoft.core.ui.components.GameGridTileCard
import com.kodersoft.core.ui.components.GameListRowCard
import com.kodersoft.core.ui.components.GameSpotlightTileCard
import com.kodersoft.core.ui.components.MotionAirCursorOverlay
import com.kodersoft.core.ui.components.MotionHitTarget
import com.kodersoft.core.ui.components.registerMotionTarget
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    settings: AppSettings,
    careerStats: CareerStatsSummary,
    totalStars: Int = 0,
    wallet: WalletUiState = WalletUiState(),
    bowlerLoadout: BowlerLoadout = BowlerLoadout(),
    cloudAccount: CloudAccountState = CloudAccountState(),
    dashboardPrefs: DashboardPreferences = DashboardPreferences(),
    dashboardGames: List<GameDashboardItem> = GameCatalog.buildSortedItems(emptyMap(), DashboardSortMode.MOST_PLAYED),
    isExternalTvActive: Boolean = false,
    onLaunchGame: (GameId) -> Unit = {},
    onSelectLayoutMode: (DashboardLayoutMode) -> Unit = {},
    onSelectSortMode: (DashboardSortMode) -> Unit = {},
    onToggleGroupByCategory: (Boolean) -> Unit = {},
    onSelectCategoryFilter: (String?) -> Unit = {},
    onSelectBackgroundTheme: (DashboardBackgroundTheme) -> Unit = {},
    onToggleMotionNav: (Boolean) -> Unit = {},
    onUpdateTvMotionState: (
        hoveredGameId: GameId?,
        dwellProgress: Float,
        cursorX: Float,
        cursorY: Float,
        isHandTracked: Boolean,
        motionHint: String
    ) -> Unit = { _, _, _, _, _, _ -> },
    onPlayMatch: () -> Unit,
    onPlayCourt: () -> Unit = {},
    onPlaySoccer: () -> Unit = {},
    onPlayBalloon: () -> Unit = {},
    onPlayJuglr: () -> Unit = {},
    onPlayAirSlash: () -> Unit = {},
    onPlayPaddleSmash: () -> Unit = {},
    onPlayBladeOrchard: () -> Unit = {},
    onPlayBonkBurrow: () -> Unit = {},
    onPlayNetGuardian: () -> Unit = {},
    onPlayBarnyardBlitz: () -> Unit = {},
    onPlayReflexLab: () -> Unit = {},
    onPlayQuiverQuest: () -> Unit = {},
    onPlaySketchInvaders: () -> Unit = {},
    onPlayMazeChomper: () -> Unit = {},
    onPlayClankBrawlers: () -> Unit = {},
    onPlayHoopStreak: () -> Unit = {},
    onPlaySluggerDerby: () -> Unit = {},
    onPlaySkyGlider: () -> Unit = {},
    onPlayPoseMimic: () -> Unit = {},
    onPlayFlameHop: () -> Unit = {},
    onPlayFourInARow: () -> Unit = {},
    onPlayChompFrenzy: () -> Unit = {},
    onPlayJumpTrivia: () -> Unit = {},
    onPlaySwipe2048: () -> Unit = {},
    onPlayConstellationMatch: () -> Unit = {},
    onPlaySkyAlphabet: () -> Unit = {},
    onPlayPuddleHopper: () -> Unit = {},
    onPlaySportsActionGame: (GameId) -> Unit = {},
    onOpenProShop: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHallOfFame: () -> Unit,
    onOpenPlayHistory: () -> Unit = {},
    onOpenTutorial: () -> Unit,
    onQuickFlipCamera: () -> Unit,
    onRetryCloudSync: () -> Unit = {}
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var pendingMotionNavAfterPermission by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted && pendingMotionNavAfterPermission) {
            onToggleMotionNav(true)
        }
        pendingMotionNavAfterPermission = false
    }

    val motionProcessor = remember { DashboardMotionProcessor() }
    var latestPose by remember { mutableStateOf<PoseSnapshot?>(null) }
    var cursorFrame by remember { mutableStateOf(DashboardCursorFrame()) }
    val hitTargets = remember { mutableStateMapOf<String, MotionHitTarget>() }
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }

    var hoveredTargetId by remember { mutableStateOf<String?>(null) }
    var hoveredGameId by remember { mutableStateOf<GameId?>(null) }
    var dwellProgress by remember { mutableFloatStateOf(0f) }
    var dwellStartMs by remember { mutableLongStateOf(0L) }
    var lastTriggerMs by remember { mutableLongStateOf(0L) }
    var lastOverheadQuickLaunchMs by remember { mutableLongStateOf(0L) }

    val scrollState = rememberScrollState()
    val latestGames by rememberUpdatedState(dashboardGames)

    val launchById: (GameId) -> Unit = { id ->
        onLaunchGame(id)
        when (id) {
            GameId.BOWLING -> onPlayMatch()
            GameId.COURT -> onPlayCourt()
            GameId.SOCCER -> onPlaySoccer()
            GameId.BALLOON -> onPlayBalloon()
            GameId.JUGLR -> onPlayJuglr()
            GameId.AIR_SLASH -> onPlayAirSlash()
            GameId.PADDLE_SMASH -> onPlayPaddleSmash()
            GameId.BLADE_ORCHARD -> onPlayBladeOrchard()
            GameId.BONK_BURROW -> onPlayBonkBurrow()
            GameId.NET_GUARDIAN -> onPlayNetGuardian()
            GameId.BARNYARD_BLITZ -> onPlayBarnyardBlitz()
            GameId.REFLEX_LAB -> onPlayReflexLab()
            GameId.QUIVER_QUEST -> onPlayQuiverQuest()
            GameId.SKETCH_INVADERS -> onPlaySketchInvaders()
            GameId.MAZE_CHOMPER -> onPlayMazeChomper()
            GameId.CLANK_BRAWLERS -> onPlayClankBrawlers()
            GameId.HOOP_STREAK -> onPlayHoopStreak()
            GameId.SLUGGER_DERBY -> onPlaySluggerDerby()
            GameId.SKY_GLIDER -> onPlaySkyGlider()
            GameId.POSE_MIMIC -> onPlayPoseMimic()
            GameId.FLAME_HOP -> onPlayFlameHop()
            GameId.FOUR_IN_A_ROW -> onPlayFourInARow()
            GameId.CHOMP_FRENZY -> onPlayChompFrenzy()
            GameId.JUMP_TRIVIA -> onPlayJumpTrivia()
            GameId.SWIPE_2048 -> onPlaySwipe2048()
            GameId.CONSTELLATION_MATCH -> onPlayConstellationMatch()
            GameId.SKY_ALPHABET -> onPlaySkyAlphabet()
            GameId.PUDDLE_HOPPER -> onPlayPuddleHopper()
            else -> onPlaySportsActionGame(id)
        }
    }

    val requestMotionNavToggle: () -> Unit = {
        if (dashboardPrefs.motionNavEnabled) {
            onToggleMotionNav(false)
        } else if (hasCameraPermission) {
            onToggleMotionNav(true)
        } else {
            pendingMotionNavAfterPermission = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val cycleBackgroundTheme: () -> Unit = {
        val themes = DashboardBackgroundTheme.entries
        val next = themes[(themes.indexOf(dashboardPrefs.backgroundTheme) + 1) % themes.size]
        if (next == DashboardBackgroundTheme.LIVE_CAMERA && !hasCameraPermission) {
            pendingMotionNavAfterPermission = false
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
        onSelectBackgroundTheme(next)
    }

    val isCameraActive = (dashboardPrefs.motionNavEnabled || dashboardPrefs.backgroundTheme == DashboardBackgroundTheme.LIVE_CAMERA) && hasCameraPermission

    DisposableEffect(isCameraActive) {
        if (!isCameraActive) {
            motionProcessor.reset()
            latestPose = null
            cursorFrame = DashboardCursorFrame()
            hoveredTargetId = null
            hoveredGameId = null
            dwellProgress = 0f
        }
        onDispose {
            motionProcessor.reset()
        }
    }

    // Motion cursor hit-testing, dwell selection, overhead quick-launch, and edge auto-scroll
    LaunchedEffect(isCameraActive) {
        if (!isCameraActive) return@LaunchedEffect
        while (true) {
            val now = System.currentTimeMillis()
            val frame = cursorFrame
            if (!frame.isHandTracked || rootSize.width <= 0 || rootSize.height <= 0) {
                hoveredTargetId = null
                hoveredGameId = null
                dwellProgress = 0f
                dwellStartMs = 0L
                onUpdateTvMotionState(null, 0f, 0.5f, 0.5f, false, frame.hint)
            } else {
                // Edge auto-scroll for tall phone dashboards
                if (frame.cursorY < 0.13f && scrollState.value > 0) {
                    scrollState.scrollTo((scrollState.value - 14).coerceAtLeast(0))
                } else if (frame.cursorY > 0.87f && scrollState.value < scrollState.maxValue) {
                    scrollState.scrollTo((scrollState.value + 14).coerceAtMost(scrollState.maxValue))
                }

                // Both-hands overhead quick-start for #1 sorted game
                if (frame.bothHandsOverheadProgress >= 1f && now - lastOverheadQuickLaunchMs > 1500L) {
                    lastOverheadQuickLaunchMs = now
                    latestGames.firstOrNull()?.let { topGame ->
                        launchById(topGame.entry.id)
                    }
                }

                val px = rootOrigin.x + frame.cursorX * rootSize.width
                val py = rootOrigin.y + frame.cursorY * rootSize.height
                val matched = hitTargets.values.firstOrNull { target ->
                    target.boundsInRoot.contains(Offset(px, py))
                }

                if (matched == null) {
                    hoveredTargetId = null
                    hoveredGameId = null
                    dwellProgress = 0f
                    dwellStartMs = 0L
                } else {
                    if (hoveredTargetId != matched.id) {
                        hoveredTargetId = matched.id
                        hoveredGameId = matched.gameId
                        dwellStartMs = now
                        dwellProgress = 0f
                    } else if (now - lastTriggerMs > 950L) {
                        val elapsed = (now - dwellStartMs).coerceAtLeast(0L)
                        val progress = (elapsed / 1050f).coerceIn(0f, 1f)
                        dwellProgress = progress
                        if (progress >= 1f) {
                            lastTriggerMs = now
                            dwellStartMs = now
                            dwellProgress = 0f
                            matched.onTrigger()
                        }
                    }
                }

                onUpdateTvMotionState(
                    hoveredGameId,
                    dwellProgress,
                    frame.cursorX,
                    frame.cursorY,
                    true,
                    frame.hint
                )
            }
            delay(40L)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                rootOrigin = coords.boundsInRoot().topLeft
                rootSize = coords.size
            }
    ) {
        val isWideTv = maxWidth > maxHeight && maxWidth >= 600.dp

        // Optional Live Camera Background Layer when LIVE_CAMERA is selected
        if (isCameraActive && dashboardPrefs.backgroundTheme == DashboardBackgroundTheme.LIVE_CAMERA) {
            PoseCameraView(
                cameraLens = settings.cameraLens,
                mirrorTracking = settings.mirrorTracking,
                activeHandedness = settings.calibration.dominantHand,
                trackingPhase = if (cursorFrame.isHandTracked) TrackingPhase.READY_POSE else TrackingPhase.AIMING,
                poseSnapshot = latestPose,
                onPoseDetected = { pose ->
                    latestPose = pose
                    cursorFrame = motionProcessor.process(pose, settings.swingSensitivity)
                },
                showSkeletonOverlay = false,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Atmospheric Background Layer
        DashboardAtmosphericBackground(
            theme = dashboardPrefs.backgroundTheme,
            isMotionCameraActive = isCameraActive && dashboardPrefs.backgroundTheme == DashboardBackgroundTheme.LIVE_CAMERA
        )

        // Foreground Dashboard Content
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            if (isWideTv) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 14.dp)
                ) {
                    // Left Column: Header + Bowler Profile + Motion/TV Tip
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .weight(0.86f)
                            .fillMaxHeight()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            DashboardTopBar(
                                settings = settings,
                                totalStars = totalStars,
                                motionNavEnabled = dashboardPrefs.motionNavEnabled,
                                isExternalTvActive = isExternalTvActive,
                                targets = hitTargets,
                                hoveredTargetId = hoveredTargetId,
                                onToggleMotionNav = requestMotionNavToggle,
                                onOpenUnlocks = onOpenHallOfFame,
                                onQuickFlipCamera = onQuickFlipCamera,
                                onOpenTutorial = onOpenTutorial,
                                onOpenSettings = onOpenSettings
                            )
                            DashboardProfileAndQuickActions(
                                loadout = bowlerLoadout,
                                wallet = wallet,
                                careerStats = careerStats,
                                cloudAccount = cloudAccount,
                                targets = hitTargets,
                                hoveredTargetId = hoveredTargetId,
                                onOpenProShop = onOpenProShop,
                                onOpenHallOfFame = onOpenHallOfFame,
                                onOpenPlayHistory = onOpenPlayHistory,
                                onRetryCloudSync = onRetryCloudSync
                            )
                        }

                        TvMotionHubTipCard(
                            settings = settings,
                            motionNavEnabled = dashboardPrefs.motionNavEnabled,
                            motionHint = cursorFrame.hint,
                            onClick = requestMotionNavToggle
                        )
                    }

                    // Right Column: Layout/Sort Ribbon + Scrollable Game Hub
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .weight(1.22f)
                            .fillMaxHeight()
                    ) {
                        DashboardControlsRibbon(
                            prefs = dashboardPrefs,
                            targets = hitTargets,
                            hoveredTargetId = hoveredTargetId,
                            allGames = dashboardGames,
                            onSelectLayoutMode = onSelectLayoutMode,
                            onSelectSortMode = onSelectSortMode,
                            onToggleGroupByCategory = onToggleGroupByCategory,
                            onSelectCategoryFilter = onSelectCategoryFilter,
                            onCycleBackgroundTheme = cycleBackgroundTheme
                        )

                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(scrollState)
                                .padding(bottom = if (isCameraActive) 86.dp else 8.dp)
                        ) {
                            DashboardGamesCollection(
                                items = dashboardGames,
                                layoutMode = dashboardPrefs.layoutMode,
                                sortMode = dashboardPrefs.sortMode,
                                groupByCategory = dashboardPrefs.groupByCategory,
                                selectedCategory = dashboardPrefs.selectedCategory,
                                gridColumns = 2,
                                hoveredGameId = hoveredGameId,
                                dwellProgress = dwellProgress,
                                targets = hitTargets,
                                onSelectCategoryFilter = onSelectCategoryFilter,
                                onLaunchGame = launchById
                            )
                        }
                    }
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    DashboardTopBar(
                        settings = settings,
                        totalStars = totalStars,
                        motionNavEnabled = dashboardPrefs.motionNavEnabled,
                        isExternalTvActive = isExternalTvActive,
                        targets = hitTargets,
                        hoveredTargetId = hoveredTargetId,
                        onToggleMotionNav = requestMotionNavToggle,
                        onOpenUnlocks = onOpenHallOfFame,
                        onQuickFlipCamera = onQuickFlipCamera,
                        onOpenTutorial = onOpenTutorial,
                        onOpenSettings = onOpenSettings
                    )

                    DashboardControlsRibbon(
                        prefs = dashboardPrefs,
                        targets = hitTargets,
                        hoveredTargetId = hoveredTargetId,
                        allGames = dashboardGames,
                        onSelectLayoutMode = onSelectLayoutMode,
                        onSelectSortMode = onSelectSortMode,
                        onToggleGroupByCategory = onToggleGroupByCategory,
                        onSelectCategoryFilter = onSelectCategoryFilter,
                        onCycleBackgroundTheme = cycleBackgroundTheme
                    )

                    DashboardGamesCollection(
                        items = dashboardGames,
                        layoutMode = dashboardPrefs.layoutMode,
                        sortMode = dashboardPrefs.sortMode,
                        groupByCategory = dashboardPrefs.groupByCategory,
                        selectedCategory = dashboardPrefs.selectedCategory,
                        gridColumns = 2,
                        hoveredGameId = hoveredGameId,
                        dwellProgress = dwellProgress,
                        targets = hitTargets,
                        onSelectCategoryFilter = onSelectCategoryFilter,
                        onLaunchGame = launchById
                    )

                    DashboardProfileAndQuickActions(
                        loadout = bowlerLoadout,
                        wallet = wallet,
                        careerStats = careerStats,
                        cloudAccount = cloudAccount,
                        targets = hitTargets,
                        hoveredTargetId = hoveredTargetId,
                        onOpenProShop = onOpenProShop,
                        onOpenHallOfFame = onOpenHallOfFame,
                        onOpenPlayHistory = onOpenPlayHistory,
                        onRetryCloudSync = onRetryCloudSync
                    )

                    TvMotionHubTipCard(
                        settings = settings,
                        motionNavEnabled = dashboardPrefs.motionNavEnabled,
                        motionHint = cursorFrame.hint,
                        onClick = requestMotionNavToggle
                    )

                    if (isCameraActive) {
                        Spacer(modifier = Modifier.height(112.dp))
                    } else {
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }

            // Compact Picture-in-Picture Motion Camera Tracker when Motion TV Nav is active
            if (isCameraActive) {
                MotionDashboardPipCard(
                    settings = settings,
                    latestPose = latestPose,
                    cursorFrame = cursorFrame,
                    showCameraFeedInsidePip = dashboardPrefs.backgroundTheme != DashboardBackgroundTheme.LIVE_CAMERA,
                    onPoseDetected = { pose ->
                        latestPose = pose
                        cursorFrame = motionProcessor.process(pose, settings.swingSensitivity)
                    },
                    onDisableMotion = { onToggleMotionNav(false) },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(14.dp)
                )
            }
        }

        // Full-Screen Air Pointer Overlay
        if (isCameraActive && dashboardPrefs.motionNavEnabled) {
            MotionAirCursorOverlay(
                cursorX = cursorFrame.cursorX,
                cursorY = cursorFrame.cursorY,
                isHandTracked = cursorFrame.isHandTracked,
                isHoveringTarget = hoveredTargetId != null,
                dwellProgress = dwellProgress,
                bothHandsOverheadProgress = cursorFrame.bothHandsOverheadProgress
            )
        }
    }
}

@Composable
private fun DashboardGamesCollection(
    items: List<GameDashboardItem>,
    layoutMode: DashboardLayoutMode,
    sortMode: DashboardSortMode,
    groupByCategory: Boolean,
    selectedCategory: String?,
    gridColumns: Int,
    hoveredGameId: GameId?,
    dwellProgress: Float,
    targets: MutableMap<String, MotionHitTarget>,
    onSelectCategoryFilter: (String?) -> Unit,
    onLaunchGame: (GameId) -> Unit
) {
    if (groupByCategory) {
        val groups = remember(items, sortMode, selectedCategory) {
            GameCatalog.groupItemsByCategory(
                items = items,
                sortMode = sortMode,
                selectedCategory = selectedCategory
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            groups.forEachIndexed { groupIndex, group ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val isFilteredToThis = selectedCategory == group.category
                    DashboardCategoryHeader(
                        category = group.category,
                        gameCount = group.items.size,
                        isSelected = isFilteredToThis,
                        onClick = {
                            onSelectCategoryFilter(if (isFilteredToThis) null else group.category)
                        }
                    )
                    DashboardFlatGamesBlock(
                        items = group.items,
                        layoutMode = layoutMode,
                        allowHeroFirstItem = groupIndex == 0,
                        gridColumns = gridColumns,
                        hoveredGameId = hoveredGameId,
                        dwellProgress = dwellProgress,
                        targets = targets,
                        onLaunchGame = onLaunchGame
                    )
                }
            }
        }
    } else {
        val visibleItems = remember(items, selectedCategory) {
            GameCatalog.filterItemsByCategory(items, selectedCategory)
        }
        DashboardFlatGamesBlock(
            items = visibleItems,
            layoutMode = layoutMode,
            allowHeroFirstItem = true,
            gridColumns = gridColumns,
            hoveredGameId = hoveredGameId,
            dwellProgress = dwellProgress,
            targets = targets,
            onLaunchGame = onLaunchGame
        )
    }
}

@Composable
private fun DashboardCategoryHeader(
    category: String,
    gameCount: Int,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val slug = category.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
    val accent = when (category) {
        "Sports" -> ArcadeMint
        "Action & Reflex" -> ArcadeGold
        "Arcade & Rhythm" -> ArcadeAqua
        "Party & Board" -> com.kodersoft.core.ui.theme.ArcadeCoral
        else -> ArcadeGold
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag("dashboard_category_header_$slug")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(20.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(accent)
            )
            Text(
                text = category,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (isSelected) accent else accent.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, accent.copy(alpha = if (isSelected) 1f else 0.45f))
        ) {
            Text(
                text = if (isSelected) {
                    "$gameCount games \u2022 Clear"
                } else if (gameCount == 1) {
                    "1 game"
                } else {
                    "$gameCount games"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (isSelected) ArcadeNavy else accent,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun DashboardFlatGamesBlock(
    items: List<GameDashboardItem>,
    layoutMode: DashboardLayoutMode,
    allowHeroFirstItem: Boolean,
    gridColumns: Int,
    hoveredGameId: GameId?,
    dwellProgress: Float,
    targets: MutableMap<String, MotionHitTarget>,
    onLaunchGame: (GameId) -> Unit
) {
    when (layoutMode) {
        DashboardLayoutMode.TILE -> {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items.forEachIndexed { index, item ->
                    val isHovered = hoveredGameId == item.entry.id
                    GameSpotlightTileCard(
                        item = item,
                        isHero = allowHeroFirstItem && index == 0,
                        isHovered = isHovered,
                        dwellProgress = if (isHovered) dwellProgress else 0f,
                        onClick = { onLaunchGame(item.entry.id) },
                        modifier = Modifier.registerMotionTarget(
                            id = "game_${item.entry.id.storageKey}",
                            gameId = item.entry.id,
                            targets = targets,
                            onTrigger = { onLaunchGame(item.entry.id) }
                        )
                    )
                }
            }
        }
        DashboardLayoutMode.GRID -> {
            val rows = items.chunked(gridColumns.coerceAtLeast(2))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { rowItems ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        rowItems.forEach { item ->
                            val isHovered = hoveredGameId == item.entry.id
                            GameGridTileCard(
                                item = item,
                                isHovered = isHovered,
                                dwellProgress = if (isHovered) dwellProgress else 0f,
                                onClick = { onLaunchGame(item.entry.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .registerMotionTarget(
                                        id = "game_${item.entry.id.storageKey}",
                                        gameId = item.entry.id,
                                        targets = targets,
                                        onTrigger = { onLaunchGame(item.entry.id) }
                                    )
                            )
                        }
                        repeat((gridColumns - rowItems.size).coerceAtLeast(0)) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        DashboardLayoutMode.LIST -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEach { item ->
                    val isHovered = hoveredGameId == item.entry.id
                    GameListRowCard(
                        item = item,
                        isHovered = isHovered,
                        dwellProgress = if (isHovered) dwellProgress else 0f,
                        onClick = { onLaunchGame(item.entry.id) },
                        modifier = Modifier.registerMotionTarget(
                            id = "game_${item.entry.id.storageKey}",
                            gameId = item.entry.id,
                            targets = targets,
                            onTrigger = { onLaunchGame(item.entry.id) }
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun MotionDashboardPipCard(
    settings: AppSettings,
    latestPose: PoseSnapshot?,
    cursorFrame: DashboardCursorFrame,
    showCameraFeedInsidePip: Boolean,
    onPoseDetected: (PoseSnapshot?) -> Unit,
    onDisableMotion: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ArcadeNavy.copy(alpha = 0.92f),
        border = BorderStroke(
            2.dp,
            if (cursorFrame.isHandTracked) ArcadeMint else ArcadeAqua
        ),
        shadowElevation = 10.dp,
        modifier = modifier
            .width(142.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onDisableMotion)
            .testTag("dashboard_motion_pip")
    ) {
        Column {
            if (showCameraFeedInsidePip) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(86.dp)
                ) {
                    PoseCameraView(
                        cameraLens = settings.cameraLens,
                        mirrorTracking = settings.mirrorTracking,
                        activeHandedness = Handedness.RIGHT,
                        trackingPhase = if (cursorFrame.isHandTracked) TrackingPhase.READY_POSE else TrackingPhase.AIMING,
                        poseSnapshot = latestPose,
                        onPoseDetected = onPoseDetected,
                        showSkeletonOverlay = true,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ArcadeNavy.copy(alpha = 0.78f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(5.dp)
                    ) {
                        Text(
                            text = if (cursorFrame.isHandTracked) "HAND LOCKED" else "SCANNING",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (cursorFrame.isHandTracked) ArcadeMint else ArcadeGold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.PanTool,
                    contentDescription = null,
                    tint = if (cursorFrame.isHandTracked) ArcadeMint else ArcadeAqua,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (cursorFrame.isHandTracked) "Hold 1s • Tap off" else "Wave hand",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TvMotionHubTipCard(
    settings: AppSettings,
    motionNavEnabled: Boolean,
    motionHint: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ArcadeNavy.copy(alpha = 0.88f),
        border = BorderStroke(
            1.5.dp,
            if (motionNavEnabled) ArcadeMint.copy(alpha = 0.8f) else ArcadeAqua.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("home_tv_tip_card")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background((if (motionNavEnabled) ArcadeMint else ArcadeAqua).copy(alpha = 0.20f))
            ) {
                Icon(
                    imageVector = if (motionNavEnabled) Icons.Filled.PanTool else Icons.Filled.Tv,
                    contentDescription = null,
                    tint = if (motionNavEnabled) ArcadeMint else ArcadeAqua,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (motionNavEnabled) "Hands-Free TV Motion Pointer Active" else "TV Motion Hub Ready",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (motionNavEnabled) ArcadeMint else ArcadeGold
                )
                Text(
                    text = if (motionNavEnabled) {
                        motionHint
                    } else {
                        "Tap Motion TV above to browse & launch games from your couch (${settings.cameraLens.label})"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.82f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
