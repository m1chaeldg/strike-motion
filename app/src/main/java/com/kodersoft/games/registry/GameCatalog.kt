package com.kodersoft.games.registry

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.SportsTennis
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeAquaDark
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeCoralDark
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeGoldDark
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy

enum class GameId(val storageKey: String) {
    BOWLING("bowling"),
    COURT("court"),
    SOCCER("soccer"),
    BALLOON("balloon"),
    JUGLR("juglr"),
    AIR_SLASH("airslash"),
    PADDLE_SMASH("paddlesmash"),
    BLADE_ORCHARD("bladeorchard"),
    BONK_BURROW("bonkburrow"),
    NET_GUARDIAN("netguardian"),
    BARNYARD_BLITZ("barnyardblitz"),
    REFLEX_LAB("reflexlab"),
    QUIVER_QUEST("quiverquest"),
    SKETCH_INVADERS("sketchinvaders"),
    MAZE_CHOMPER("mazechomper"),
    CLANK_BRAWLERS("clankbrawlers"),
    HOOP_STREAK("hoopstreak"),
    SLUGGER_DERBY("sluggerderby"),
    SKY_GLIDER("skyglider"),
    POSE_MIMIC("posemimic"),
    FLAME_HOP("flamehop"),
    FOUR_IN_A_ROW("fourinarow"),
    CHOMP_FRENZY("chompfrenzy"),
    JUMP_TRIVIA("jumptrivia"),
    SWIPE_2048("swipe2048"),
    CONSTELLATION_MATCH("constellationmatch"),
    SKY_ALPHABET("skyalphabet"),
    PUDDLE_HOPPER("puddlehopper"),
    SLAPSHOT_BLITZ("slapshotblitz"),
    COURT_SWING("courtswing"),
    STUNT_SHOT_ARENA("stuntshotarena"),
    COURT_KINGS("courtkings"),
    GRIDIRON_RUSH("gridironrush"),
    NEON_GRIND("neongrind"),
    WINGSUIT_DROP("wingsuitdrop"),
    KART_WHEELERS("kartwheelers"),
    ROOFTOP_RUNNER("rooftoprunner"),
    TURBO_SPRINT("turbosprint")
}

enum class DashboardLayoutMode(val label: String) {
    TILE("Tiles"),
    GRID("Grid"),
    LIST("List")
}

enum class DashboardSortMode(val label: String) {
    MOST_PLAYED("Most Played"),
    RECENTLY_PLAYED("Recent"),
    FEATURED("Featured"),
    ALPHABETICAL("A–Z"),
    CATEGORY("Category")
}

enum class DashboardBackgroundTheme(val label: String, val subtitle: String) {
    ARCADE_LOUNGE("Arcade Lounge", "Cozy living-room neon console floor"),
    STADIUM_NIGHT("Stadium Booth", "Twilight arena floodlights panorama"),
    COSMIC_NEON("Cosmic Grid", "Dynamic high-contrast arcade glow"),
    LIVE_CAMERA("Live Room Cam", "Use your room camera as the hub backdrop")
}

data class GameCatalogEntry(
    val id: GameId,
    val title: String,
    val subtitle: String,
    val category: String,
    val playerCapacityLabel: String,
    val controlHint: String,
    val primaryColor: Color,
    val rimColor: Color,
    val contentColor: Color,
    val icon: ImageVector,
    val featuredOrder: Int,
    val supportsTvCast: Boolean = true,
    val supportsMotion: Boolean = true
)

data class GameUsageRecord(
    val playCount: Int = 0,
    val lastPlayedMs: Long = 0L,
    val highlightStat: String = "Ready to play"
)

data class GameDashboardItem(
    val entry: GameCatalogEntry,
    val playCount: Int,
    val lastPlayedMs: Long,
    val highlightStat: String,
    val isMostPlayed: Boolean
)

data class DashboardPreferences(
    val layoutMode: DashboardLayoutMode = DashboardLayoutMode.TILE,
    val sortMode: DashboardSortMode = DashboardSortMode.MOST_PLAYED,
    val groupByCategory: Boolean = false,
    val selectedCategory: String? = null,
    val backgroundTheme: DashboardBackgroundTheme = DashboardBackgroundTheme.ARCADE_LOUNGE,
    val motionNavEnabled: Boolean = false,
    val launchCounts: Map<GameId, Int> = emptyMap(),
    val lastLaunchMs: Map<GameId, Long> = emptyMap()
)

data class DashboardCategoryGroup(
    val category: String,
    val items: List<GameDashboardItem>
)

data class DashboardTvState(
    val items: List<GameDashboardItem> = emptyList(),
    val layoutMode: DashboardLayoutMode = DashboardLayoutMode.TILE,
    val sortMode: DashboardSortMode = DashboardSortMode.MOST_PLAYED,
    val groupByCategory: Boolean = false,
    val selectedCategory: String? = null,
    val backgroundTheme: DashboardBackgroundTheme = DashboardBackgroundTheme.ARCADE_LOUNGE,
    val motionNavEnabled: Boolean = false,
    val hoveredGameId: GameId? = null,
    val dwellProgress: Float = 0f,
    val cursorX: Float = 0.5f,
    val cursorY: Float = 0.5f,
    val isHandTracked: Boolean = false,
    val motionHint: String = "Use phone or enable Motion TV Nav"
)

/**
 * Single registry for all playable motion games in StrikeMotion.
 * To add a new future game (e.g., Boxing, Golf, Archery), add a [GameId],
 * register its [GameCatalogEntry] here, and bind its launch route in MainActivity.
 */
object GameCatalog {

    val categoryOrder: List<String> = listOf(
        "Sports",
        "Action & Reflex",
        "Arcade & Rhythm",
        "Party & Board",
        "Puzzle & Kids"
    )

    fun categorySortRank(category: String): Int {
        val index = categoryOrder.indexOf(category)
        return if (index >= 0) index else categoryOrder.size
    }

    val entries: List<GameCatalogEntry> = listOf(
        GameCatalogEntry(
            id = GameId.BOWLING,
            title = "Bowling Alley",
            subtitle = "10-frame arcade lanes, Special Lanes, spin & AI matches",
            category = "Sports",
            playerCapacityLabel = "1–6P & AI",
            controlHint = "Arm Swing & Spin",
            primaryColor = ArcadeCoral,
            rimColor = ArcadeCoralDark,
            contentColor = Color.White,
            icon = Icons.Filled.SportsScore,
            featuredOrder = 0
        ),
        GameCatalogEntry(
            id = GameId.COURT,
            title = "Tennis & Badminton",
            subtitle = "Real-time rally physics, power smashes & 2P split-screen TV",
            category = "Sports",
            playerCapacityLabel = "1–2P & AI",
            controlHint = "Forehand & Smash",
            primaryColor = ArcadeMint,
            rimColor = Color(0xFF0A8F5E),
            contentColor = ArcadeNavy,
            icon = Icons.Filled.SportsTennis,
            featuredOrder = 1
        ),
        GameCatalogEntry(
            id = GameId.SOCCER,
            title = "Soccer Shootout",
            subtitle = "Penalty kicks with curve spin, top-bin targets & goalie AI",
            category = "Sports",
            playerCapacityLabel = "1–2P & AI",
            controlHint = "Leg Kick Motion",
            primaryColor = ArcadeAqua,
            rimColor = ArcadeAquaDark,
            contentColor = Color.White,
            icon = Icons.Filled.SportsSoccer,
            featuredOrder = 2
        ),
        GameCatalogEntry(
            id = GameId.BALLOON,
            title = "Pop the Balloon",
            subtitle = "Dual-hand reflex party mode with Live Room AR & Zen mode",
            category = "Action & Reflex",
            playerCapacityLabel = "1–4P Party",
            controlHint = "Dual-Hand Swat",
            primaryColor = ArcadeGold,
            rimColor = ArcadeGoldDark,
            contentColor = ArcadeNavy,
            icon = Icons.Filled.Celebration,
            featuredOrder = 3
        ),
        GameCatalogEntry(
            id = GameId.JUGLR,
            title = "Juglr",
            subtitle = "Full-body silhouette physics — keep balls aloft with hands, head & knees",
            category = "Arcade & Rhythm",
            playerCapacityLabel = "1–2P Body",
            controlHint = "Hands, Head & Knees",
            primaryColor = com.kodersoft.core.ui.theme.ArcadeBerry,
            rimColor = Color(0xFF831843),
            contentColor = Color.White,
            icon = Icons.Filled.AccessibilityNew,
            featuredOrder = 4
        ),
        GameCatalogEntry(
            id = GameId.AIR_SLASH,
            title = "AirSlash Rhythm",
            subtitle = "Beat-locked 3D Slash & 2D Catch motion rhythm tracks",
            category = "Arcade & Rhythm",
            playerCapacityLabel = "1–2P Rhythm",
            controlHint = "Slash & Catch",
            primaryColor = ArcadeCoral,
            rimColor = ArcadeCoralDark,
            contentColor = Color.White,
            icon = Icons.Filled.MusicNote,
            featuredOrder = 5
        ),
        GameCatalogEntry(
            id = GameId.PADDLE_SMASH,
            title = "Paddle Smash",
            subtitle = "Breakout-style neon brick buster with Multi-Ball, Wide Paddle & Twin Lasers",
            category = "Arcade & Rhythm",
            playerCapacityLabel = "1–2P",
            controlHint = "Hip or Wrist X",
            primaryColor = ArcadeAqua,
            rimColor = ArcadeAquaDark,
            contentColor = Color.White,
            icon = Icons.Filled.ViewModule,
            featuredOrder = 6
        ),
        GameCatalogEntry(
            id = GameId.BLADE_ORCHARD,
            title = "Blade Orchard",
            subtitle = "Katana fruit slicing, Combo Blitz & Arcade Freeze/Frenzy bananas",
            category = "Action & Reflex",
            playerCapacityLabel = "1–2P Co-op / Split",
            controlHint = "Wrist & Index Swipe",
            primaryColor = ArcadeCoral,
            rimColor = ArcadeCoralDark,
            contentColor = Color.White,
            icon = Icons.Filled.ContentCut,
            featuredOrder = 7
        ),
        GameCatalogEntry(
            id = GameId.BONK_BURROW,
            title = "Bonk Burrow",
            subtitle = "Whac-a-Mole reflex burrows, Golden 2x moles & 2P showdown",
            category = "Action & Reflex",
            playerCapacityLabel = "1–2P",
            controlHint = "Dual-Hand Mallet",
            primaryColor = ArcadeGold,
            rimColor = ArcadeGoldDark,
            contentColor = ArcadeNavy,
            icon = Icons.Filled.Celebration,
            featuredOrder = 8
        ),
        GameCatalogEntry(
            id = GameId.NET_GUARDIAN,
            title = "Net Guardian",
            subtitle = "Full-body goalkeeper saves, curveballs & 2P shared goal",
            category = "Sports",
            playerCapacityLabel = "1–2P Keeper",
            controlHint = "Full-Body Dive",
            primaryColor = ArcadeMint,
            rimColor = Color(0xFF0A8F5E),
            contentColor = ArcadeNavy,
            icon = Icons.Filled.SportsSoccer,
            featuredOrder = 9
        ),
        GameCatalogEntry(
            id = GameId.BARNYARD_BLITZ,
            title = "Barnyard Blitz",
            subtitle = "2P rapid-fire 15s party micro-games: squats, mud wipe & balance",
            category = "Party & Board",
            playerCapacityLabel = "2P Party",
            controlHint = "Full-Body Party",
            primaryColor = ArcadeGold,
            rimColor = ArcadeGoldDark,
            contentColor = ArcadeNavy,
            icon = Icons.Filled.Celebration,
            featuredOrder = 10
        ),
        GameCatalogEntry(
            id = GameId.REFLEX_LAB,
            title = "Reflex Lab",
            subtitle = "Active Arcade drills: Box Touch, Laser Dodge & Cone Sprint",
            category = "Action & Reflex",
            playerCapacityLabel = "1–2P",
            controlHint = "Full-Body Drills",
            primaryColor = ArcadeAqua,
            rimColor = ArcadeAquaDark,
            contentColor = Color.White,
            icon = Icons.Filled.AccessibilityNew,
            featuredOrder = 11
        ),
        GameCatalogEntry(
            id = GameId.QUIVER_QUEST,
            title = "Quiver Quest",
            subtitle = "Two-handed bow draw & release archery with crosswinds",
            category = "Action & Reflex",
            playerCapacityLabel = "1–2P",
            controlHint = "Bow Draw & Release",
            primaryColor = ArcadeMint,
            rimColor = Color(0xFF0A8F5E),
            contentColor = ArcadeNavy,
            icon = Icons.Filled.SportsScore,
            featuredOrder = 12
        ),
        GameCatalogEntry(
            id = GameId.SKETCH_INVADERS,
            title = "Sketch Invaders",
            subtitle = "Notebook doodle arcade shooter — dodge & raise hands to blast",
            category = "Action & Reflex",
            playerCapacityLabel = "1–2P",
            controlHint = "Head Dodge & Hands Up",
            primaryColor = ArcadeCoral,
            rimColor = ArcadeCoralDark,
            contentColor = Color.White,
            icon = Icons.Filled.Celebration,
            featuredOrder = 13
        ),
        GameCatalogEntry(
            id = GameId.MAZE_CHOMPER,
            title = "Maze Chomper",
            subtitle = "Neon maze-chase steered by arm joystick & jump-to-hop",
            category = "Arcade & Rhythm",
            playerCapacityLabel = "1–2P",
            controlHint = "Arm Joystick & Jump",
            primaryColor = ArcadeGold,
            rimColor = ArcadeGoldDark,
            contentColor = ArcadeNavy,
            icon = Icons.Filled.SportsScore,
            featuredOrder = 14
        ),
        GameCatalogEntry(
            id = GameId.CLANK_BRAWLERS,
            title = "Clank Brawlers",
            subtitle = "1v1 robot physics brawler & bot soccer driven by arm angles",
            category = "Arcade & Rhythm",
            playerCapacityLabel = "1–2P Brawler",
            controlHint = "Arm Angles & Lean",
            primaryColor = ArcadeAqua,
            rimColor = ArcadeAquaDark,
            contentColor = Color.White,
            icon = Icons.Filled.AccessibilityNew,
            featuredOrder = 15
        ),
        GameCatalogEntry(
            id = GameId.HOOP_STREAK,
            title = "Hoop Streak",
            subtitle = "Arc-based basketball shootout with On Fire 2x streaks",
            category = "Sports",
            playerCapacityLabel = "1–2P",
            controlHint = "Upward Shot & Flick",
            primaryColor = ArcadeCoral,
            rimColor = ArcadeCoralDark,
            contentColor = Color.White,
            icon = Icons.Filled.SportsScore,
            featuredOrder = 16
        ),
        GameCatalogEntry(
            id = GameId.SLUGGER_DERBY,
            title = "Slugger Derby",
            subtitle = "Two-handed baseball batting derby — crush 400+ ft home runs",
            category = "Sports",
            playerCapacityLabel = "1–2P",
            controlHint = "Two-Hand Bat Swing",
            primaryColor = ArcadeMint,
            rimColor = Color(0xFF0A8F5E),
            contentColor = ArcadeNavy,
            icon = Icons.Filled.SportsScore,
            featuredOrder = 17
        ),
        GameCatalogEntry(
            id = GameId.SKY_GLIDER,
            title = "Sky Glider",
            subtitle = "Aerial ring-flying racer — spread wings to bank & pitch",
            category = "Arcade & Rhythm",
            playerCapacityLabel = "1–2P",
            controlHint = "Wing Bank & Pitch",
            primaryColor = ArcadeAqua,
            rimColor = ArcadeAquaDark,
            contentColor = Color.White,
            icon = Icons.Filled.SportsScore,
            featuredOrder = 18
        ),
        GameCatalogEntry(
            id = GameId.POSE_MIMIC,
            title = "Pose Mimic",
            subtitle = "Fit your body into glowing silhouettes before time runs out",
            category = "Party & Board",
            playerCapacityLabel = "1–2P",
            controlHint = "Full-Body Pose",
            primaryColor = ArcadeMint,
            rimColor = Color(0xFF0A8F5E),
            contentColor = ArcadeNavy,
            icon = Icons.Filled.AccessibilityNew,
            featuredOrder = 19
        ),
        GameCatalogEntry(
            id = GameId.FLAME_HOP,
            title = "Flame Hop",
            subtitle = "1–4P survival jumper — hop over sweeping flame bars",
            category = "Party & Board",
            playerCapacityLabel = "1–4P",
            controlHint = "Vertical Jump",
            primaryColor = ArcadeGold,
            rimColor = ArcadeGoldDark,
            contentColor = ArcadeNavy,
            icon = Icons.Filled.Celebration,
            featuredOrder = 20
        ),
        GameCatalogEntry(
            id = GameId.FOUR_IN_A_ROW,
            title = "Four-in-a-Row Toss",
            subtitle = "Step left/right to aim & flick wrist to bounce discs into the grid",
            category = "Party & Board",
            playerCapacityLabel = "1–2P",
            controlHint = "Side-Step & Flick",
            primaryColor = ArcadeCoral,
            rimColor = ArcadeCoralDark,
            contentColor = Color.White,
            icon = Icons.Filled.ViewModule,
            featuredOrder = 21
        ),
        GameCatalogEntry(
            id = GameId.CHOMP_FRENZY,
            title = "Chomp Frenzy",
            subtitle = "Frantic arm-chomp marble pit showdown for 1–4 players",
            category = "Party & Board",
            playerCapacityLabel = "1–4P",
            controlHint = "Clap & Chomp",
            primaryColor = ArcadeMint,
            rimColor = Color(0xFF0A8F5E),
            contentColor = ArcadeNavy,
            icon = Icons.Filled.Celebration,
            featuredOrder = 22
        ),
        GameCatalogEntry(
            id = GameId.JUMP_TRIVIA,
            title = "Jump Trivia",
            subtitle = "Active TV trivia show — step to A/B/C/D and jump to buzz in",
            category = "Party & Board",
            playerCapacityLabel = "1–4P",
            controlHint = "Step & Jump Buzz",
            primaryColor = ArcadeGold,
            rimColor = ArcadeGoldDark,
            contentColor = ArcadeNavy,
            icon = Icons.Filled.Celebration,
            featuredOrder = 23
        ),
        GameCatalogEntry(
            id = GameId.SWIPE_2048,
            title = "Swipe 2048",
            subtitle = "Crisp directional arm-swipe sliding number puzzle",
            category = "Puzzle & Kids",
            playerCapacityLabel = "1P",
            controlHint = "Arm Swipe",
            primaryColor = ArcadeAqua,
            rimColor = ArcadeAquaDark,
            contentColor = Color.White,
            icon = Icons.Filled.ViewModule,
            featuredOrder = 24
        ),
        GameCatalogEntry(
            id = GameId.CONSTELLATION_MATCH,
            title = "Constellation Match",
            subtitle = "Touch & link glowing star nodes into geometric constellations",
            category = "Puzzle & Kids",
            playerCapacityLabel = "1–2P",
            controlHint = "Hand & Head Anchors",
            primaryColor = ArcadeAqua,
            rimColor = ArcadeAquaDark,
            contentColor = Color.White,
            icon = Icons.Filled.Celebration,
            featuredOrder = 25
        ),
        GameCatalogEntry(
            id = GameId.SKY_ALPHABET,
            title = "Sky Alphabet",
            subtitle = "Flap arms to fly and pop floating letter clouds to spell words",
            category = "Puzzle & Kids",
            playerCapacityLabel = "1–2P",
            controlHint = "Arm Flap & Steer",
            primaryColor = ArcadeGold,
            rimColor = ArcadeGoldDark,
            contentColor = ArcadeNavy,
            icon = Icons.Filled.Celebration,
            featuredOrder = 26
        ),
        GameCatalogEntry(
            id = GameId.PUDDLE_HOPPER,
            title = "Puddle Hopper",
            subtitle = "Jump in muddy puddles, pop bubbles & paint rainbows",
            category = "Puzzle & Kids",
            playerCapacityLabel = "1–2P",
            controlHint = "Jump & Wave",
            primaryColor = ArcadeMint,
            rimColor = Color(0xFF0A8F5E),
            contentColor = ArcadeNavy,
            icon = Icons.Filled.Celebration,
            featuredOrder = 27
        )
    ) + sportsActionCatalogEntries()

    fun buildSortedItems(
        usageByGame: Map<GameId, GameUsageRecord>,
        sortMode: DashboardSortMode
    ): List<GameDashboardItem> {
        val maxPlays = entries.maxOfOrNull { usageByGame[it.id]?.playCount ?: 0 } ?: 0
        val topPlayedId = if (maxPlays > 0) {
            entries
                .sortedWith(
                    compareByDescending<GameCatalogEntry> { usageByGame[it.id]?.playCount ?: 0 }
                        .thenByDescending { usageByGame[it.id]?.lastPlayedMs ?: 0L }
                        .thenBy { it.featuredOrder }
                )
                .firstOrNull()?.id
        } else {
            null
        }

        val unsorted = entries.map { entry ->
            val usage = usageByGame[entry.id] ?: GameUsageRecord()
            GameDashboardItem(
                entry = entry,
                playCount = usage.playCount,
                lastPlayedMs = usage.lastPlayedMs,
                highlightStat = usage.highlightStat,
                isMostPlayed = entry.id == topPlayedId
            )
        }

        return when (sortMode) {
            DashboardSortMode.MOST_PLAYED -> unsorted.sortedWith(
                compareByDescending<GameDashboardItem> { it.playCount }
                    .thenByDescending { it.lastPlayedMs }
                    .thenBy { it.entry.featuredOrder }
            )
            DashboardSortMode.RECENTLY_PLAYED -> unsorted.sortedWith(
                compareByDescending<GameDashboardItem> { it.lastPlayedMs }
                    .thenByDescending { it.playCount }
                    .thenBy { it.entry.featuredOrder }
            )
            DashboardSortMode.FEATURED -> unsorted.sortedBy { it.entry.featuredOrder }
            DashboardSortMode.ALPHABETICAL -> unsorted.sortedBy { it.entry.title.lowercase() }
            DashboardSortMode.CATEGORY -> unsorted.sortedWith(
                compareBy<GameDashboardItem> { categorySortRank(it.entry.category) }
                    .thenBy { it.entry.category.lowercase() }
                    .thenByDescending { it.playCount }
                    .thenByDescending { it.lastPlayedMs }
                    .thenBy { it.entry.featuredOrder }
            )
        }
    }

    fun filterItemsByCategory(
        items: List<GameDashboardItem>,
        selectedCategory: String?
    ): List<GameDashboardItem> {
        if (selectedCategory.isNullOrBlank()) return items
        return items.filter { it.entry.category == selectedCategory }
    }

    fun groupItemsByCategory(
        items: List<GameDashboardItem>,
        sortMode: DashboardSortMode,
        selectedCategory: String? = null
    ): List<DashboardCategoryGroup> {
        val filtered = filterItemsByCategory(items, selectedCategory)
        if (filtered.isEmpty()) return emptyList()

        val grouped = filtered.groupBy { it.entry.category }
        val orderedCategories = grouped.keys.sortedWith(
            compareBy<String> { categorySortRank(it) }.thenBy { it.lowercase() }
        )

        return orderedCategories.map { category ->
            val groupItems = grouped[category].orEmpty()
            val orderedItems = if (sortMode == DashboardSortMode.CATEGORY) {
                groupItems.sortedWith(
                    compareByDescending<GameDashboardItem> { it.playCount }
                        .thenByDescending { it.lastPlayedMs }
                        .thenBy { it.entry.featuredOrder }
                )
            } else {
                groupItems
            }
            DashboardCategoryGroup(category = category, items = orderedItems)
        }
    }
}
