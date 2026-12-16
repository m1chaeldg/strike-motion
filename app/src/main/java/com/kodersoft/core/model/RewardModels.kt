package com.kodersoft.core.model

import androidx.compose.ui.graphics.Color
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeBerry
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import kotlin.random.Random

enum class CosmeticRarity(val label: String, val accentColor: Color) {
    COMMON("Common", ArcadeMint),
    RARE("Rare", ArcadeAqua),
    EPIC("Epic", ArcadeBerry),
    LEGENDARY("Legendary", ArcadeGold)
}

enum class CosmeticCategory(val label: String) {
    HAT("Hats"),
    COSTUME("Costumes"),
    EYEWEAR("Eyewear"),
    TITLE("Titles")
}

data class CosmeticItem(
    val id: String,
    val name: String,
    val description: String,
    val category: CosmeticCategory,
    val rarity: CosmeticRarity,
    val coinPrice: Int,
    val primaryColor: Color,
    val secondaryColor: Color,
    val isDefaultFree: Boolean = false,
    val boardId: String? = null,
    val isBoardGrandPrize: Boolean = false
)

data class GiftBoardDef(
    val id: String,
    val title: String,
    val subtitle: String,
    val accentColor: Color,
    val itemIds: List<String>,
    val grandPrizeItemId: String,
    val tokenCost: Int = 1,
    val coinFallbackCost: Int = 120
)

data class BowlerLoadout(
    val hatId: String = "hat_none",
    val costumeId: String = "costume_classic_polo",
    val eyewearId: String = "eye_none",
    val titleId: String = "title_rookie",
    val skinToneIndex: Int = 1,
    val hairColorIndex: Int = 0
)

enum class AvatarMood {
    NEUTRAL,
    FOCUSED,
    CHEER,
    COOL,
    SURPRISED
}

data class WalletUiState(
    val strikeCoins: Int = 0,
    val giftTokens: Int = 1,
    val rewardMeterPoints: Int = 0,
    val dailyStreak: Int = 0,
    val lastPlayEpochDay: Long = 0L,
    val ownedCosmeticIds: Set<String> = emptySet(),
    val boardUnlockedItems: Map<String, Set<String>> = emptyMap()
) {
    fun owns(itemId: String): Boolean {
        val item = CosmeticCatalog.byId(itemId)
        return (item?.isDefaultFree == true) || ownedCosmeticIds.contains(itemId)
    }

    fun ownsTheme(themeKey: String): Boolean = ownedCosmeticIds.contains(themeKey)
}

data class MatchRewardSummary(
    val baseCoins: Int = 0,
    val scoreCoins: Int = 0,
    val marksBonusCoins: Int = 0,
    val challengeBonusCoins: Int = 0,
    val dailyStreakBonusCoins: Int = 0,
    val totalCoinsEarned: Int = 0,
    val rewardPointsBefore: Int = 0,
    val rewardPointsAdded: Int = 0,
    val rewardPointsAfter: Int = 0,
    val giftTokensEarned: Int = 0,
    val newDailyStreak: Int = 1,
    val isFirstMatchToday: Boolean = false
)

data class GiftRevealResult(
    val boardId: String,
    val item: CosmeticItem,
    val grandPrizeUnlocked: CosmeticItem? = null,
    val bonusDuplicateCoins: Int = 0
)

object CosmeticCatalog {

    val skinTones: List<Color> = listOf(
        Color(0xFFFFE0C7),
        Color(0xFFF3C6A0),
        Color(0xFFD99B6C),
        Color(0xFFA76E44),
        Color(0xFF6F4428)
    )

    val hairColors: List<Color> = listOf(
        Color(0xFF232B3E),
        Color(0xFF6B3E26),
        Color(0xFFE0A738),
        Color(0xFFD9483B),
        Color(0xFF00B8D4),
        Color(0xFFE03E9D)
    )

    // Star-unlockable balls/lanes/pins can also be fast-tracked in the Pro Shop with Coins
    fun ballCoinKey(theme: BallTheme): String = "ball_theme_${theme.name}"
    fun laneCoinKey(theme: LaneTheme): String = "lane_theme_${theme.name}"
    fun pinCoinKey(theme: PinSetTheme): String = "pin_theme_${theme.name}"

    fun ballCoinPrice(theme: BallTheme): Int = theme.requiredStars * 30
    fun laneCoinPrice(theme: LaneTheme): Int = theme.requiredStars * 35
    fun pinCoinPrice(theme: PinSetTheme): Int = theme.requiredStars * 30

    val allItems: List<CosmeticItem> = listOf(
        // ---- HATS ----
        CosmeticItem(
            id = "hat_none",
            name = "No Hat",
            description = "Classic fresh hairstyle",
            category = CosmeticCategory.HAT,
            rarity = CosmeticRarity.COMMON,
            coinPrice = 0,
            primaryColor = Color(0xFF607D8B),
            secondaryColor = Color(0xFFCFD8DC),
            isDefaultFree = true
        ),
        CosmeticItem(
            id = "hat_arcade_cap",
            name = "Arcade Cap",
            description = "Sporty coral snapback for league nights",
            category = CosmeticCategory.HAT,
            rarity = CosmeticRarity.COMMON,
            coinPrice = 90,
            primaryColor = ArcadeCoral,
            secondaryColor = Color.White,
            boardId = "retro_lanes"
        ),
        CosmeticItem(
            id = "hat_retro_visor",
            name = "Sun Visor",
            description = "Breezy boardwalk tournament visor",
            category = CosmeticCategory.HAT,
            rarity = CosmeticRarity.COMMON,
            coinPrice = 100,
            primaryColor = ArcadeAqua,
            secondaryColor = ArcadeGold,
            boardId = "summer_resort"
        ),
        CosmeticItem(
            id = "hat_headband",
            name = "Turbo Headband",
            description = "Locked-in focus sweatband",
            category = CosmeticCategory.HAT,
            rarity = CosmeticRarity.COMMON,
            coinPrice = 85,
            primaryColor = ArcadeMint,
            secondaryColor = Color.White,
            boardId = "retro_lanes"
        ),
        CosmeticItem(
            id = "hat_beanie",
            name = "Cozy Beanie",
            description = "Ribbed knit cuff beanie",
            category = CosmeticCategory.HAT,
            rarity = CosmeticRarity.RARE,
            coinPrice = 140,
            primaryColor = ArcadeBerry,
            secondaryColor = Color(0xFFFFC1E3),
            boardId = "neon_nights"
        ),
        CosmeticItem(
            id = "hat_fedora",
            name = "Alley Fedora",
            description = "Smooth 1960s bowling hall style",
            category = CosmeticCategory.HAT,
            rarity = CosmeticRarity.RARE,
            coinPrice = 170,
            primaryColor = Color(0xFF3E2723),
            secondaryColor = ArcadeGold,
            boardId = "retro_lanes"
        ),
        CosmeticItem(
            id = "hat_bucket",
            name = "Resort Bucket",
            description = "Tropical striped bucket hat",
            category = CosmeticCategory.HAT,
            rarity = CosmeticRarity.RARE,
            coinPrice = 155,
            primaryColor = Color(0xFFFF8F00),
            secondaryColor = ArcadeAqua,
            boardId = "summer_resort"
        ),
        CosmeticItem(
            id = "hat_cyber_helm",
            name = "Cyber Visor Cap",
            description = "LED-rimmed cosmic bowling headgear",
            category = CosmeticCategory.HAT,
            rarity = CosmeticRarity.EPIC,
            coinPrice = 240,
            primaryColor = Color(0xFF1A1446),
            secondaryColor = Color(0xFF00F0FF),
            boardId = "neon_nights"
        ),
        CosmeticItem(
            id = "hat_party_cone",
            name = "Party Hat",
            description = "Striped celebration cone with gold pom",
            category = CosmeticCategory.HAT,
            rarity = CosmeticRarity.RARE,
            coinPrice = 130,
            primaryColor = ArcadeCoral,
            secondaryColor = ArcadeGold,
            boardId = "royal_champ"
        ),
        CosmeticItem(
            id = "hat_halo",
            name = "Strike Halo",
            description = "Floating golden aura for pure rollers",
            category = CosmeticCategory.HAT,
            rarity = CosmeticRarity.EPIC,
            coinPrice = 280,
            primaryColor = ArcadeGold,
            secondaryColor = Color(0xFFFFF8E1),
            boardId = "royal_champ"
        ),
        CosmeticItem(
            id = "hat_royal_crown",
            name = "Golden Legend Crown",
            description = "Grand Prize of the Royal Champion Collection",
            category = CosmeticCategory.HAT,
            rarity = CosmeticRarity.LEGENDARY,
            coinPrice = 480,
            primaryColor = ArcadeGold,
            secondaryColor = ArcadeCoral,
            boardId = "royal_champ",
            isBoardGrandPrize = true
        ),

        // ---- COSTUMES ----
        CosmeticItem(
            id = "costume_classic_polo",
            name = "League Polo",
            description = "Crisp starter bowling polo",
            category = CosmeticCategory.COSTUME,
            rarity = CosmeticRarity.COMMON,
            coinPrice = 0,
            primaryColor = ArcadeAqua,
            secondaryColor = Color.White,
            isDefaultFree = true
        ),
        CosmeticItem(
            id = "costume_retro_stripes",
            name = "Retro Pin-Stripe",
            description = "Classic split-panel bowling shirt",
            category = CosmeticCategory.COSTUME,
            rarity = CosmeticRarity.COMMON,
            coinPrice = 110,
            primaryColor = ArcadeCoral,
            secondaryColor = Color(0xFFFFF3DD),
            boardId = "retro_lanes"
        ),
        CosmeticItem(
            id = "costume_varsity",
            name = "Varsity Letterman",
            description = "Cream-sleeved championship jacket",
            category = CosmeticCategory.COSTUME,
            rarity = CosmeticRarity.RARE,
            coinPrice = 180,
            primaryColor = Color(0xFF1F3A8A),
            secondaryColor = ArcadeGold,
            boardId = "retro_lanes"
        ),
        CosmeticItem(
            id = "costume_tracksuit",
            name = "Mint Tracksuit",
            description = "Zip-up athletic lane warm-up",
            category = CosmeticCategory.COSTUME,
            rarity = CosmeticRarity.COMMON,
            coinPrice = 120,
            primaryColor = ArcadeMint,
            secondaryColor = Color.White,
            boardId = "summer_resort"
        ),
        CosmeticItem(
            id = "costume_flame_hoodie",
            name = "Flame Hoodie",
            description = "Hot-streak hoodie with gold drawstrings",
            category = CosmeticCategory.COSTUME,
            rarity = CosmeticRarity.RARE,
            coinPrice = 195,
            primaryColor = Color(0xFFD84315),
            secondaryColor = ArcadeGold,
            boardId = "neon_nights"
        ),
        CosmeticItem(
            id = "costume_aloha",
            name = "Boardwalk Aloha",
            description = "Sunny island shirt for breezy strikes",
            category = CosmeticCategory.COSTUME,
            rarity = CosmeticRarity.RARE,
            coinPrice = 175,
            primaryColor = Color(0xFF00ACC1),
            secondaryColor = Color(0xFFFFCA28),
            boardId = "summer_resort"
        ),
        CosmeticItem(
            id = "costume_royal_blazer",
            name = "Velvet Pro Blazer",
            description = "Tailored royal purple league blazer",
            category = CosmeticCategory.COSTUME,
            rarity = CosmeticRarity.EPIC,
            coinPrice = 260,
            primaryColor = Color(0xFF5E35B1),
            secondaryColor = ArcadeGold,
            boardId = "royal_champ"
        ),
        CosmeticItem(
            id = "costume_gold_jersey",
            name = "Champion Pro Jersey",
            description = "Gold-trimmed tournament finals jersey",
            category = CosmeticCategory.COSTUME,
            rarity = CosmeticRarity.EPIC,
            coinPrice = 275,
            primaryColor = Color(0xFF172542),
            secondaryColor = ArcadeGold,
            boardId = "royal_champ"
        ),
        CosmeticItem(
            id = "costume_neon_vest",
            name = "Cosmic Street Vest",
            description = "Glow-piped midnight arcade vest",
            category = CosmeticCategory.COSTUME,
            rarity = CosmeticRarity.EPIC,
            coinPrice = 250,
            primaryColor = Color(0xFF281B63),
            secondaryColor = Color(0xFFFF40C5),
            boardId = "neon_nights"
        ),
        CosmeticItem(
            id = "costume_vintage_tux",
            name = "Vintage King Tuxedo",
            description = "Grand Prize of the Retro Lanes Collection",
            category = CosmeticCategory.COSTUME,
            rarity = CosmeticRarity.LEGENDARY,
            coinPrice = 460,
            primaryColor = Color(0xFF1A2238),
            secondaryColor = ArcadeCoral,
            boardId = "retro_lanes",
            isBoardGrandPrize = true
        ),
        CosmeticItem(
            id = "costume_cyber_jacket",
            name = "Cyber Holo Jacket",
            description = "Grand Prize of the Neon Nightlife Collection",
            category = CosmeticCategory.COSTUME,
            rarity = CosmeticRarity.LEGENDARY,
            coinPrice = 490,
            primaryColor = Color(0xFF0D1B4C),
            secondaryColor = Color(0xFF00F0FF),
            boardId = "neon_nights",
            isBoardGrandPrize = true
        ),
        CosmeticItem(
            id = "costume_resort_legend",
            name = "Aloha Sunset Suit",
            description = "Grand Prize of the Summer Resort Collection",
            category = CosmeticCategory.COSTUME,
            rarity = CosmeticRarity.LEGENDARY,
            coinPrice = 470,
            primaryColor = Color(0xFFFF6F00),
            secondaryColor = Color(0xFF00E5FF),
            boardId = "summer_resort",
            isBoardGrandPrize = true
        ),

        // ---- EYEWEAR ----
        CosmeticItem(
            id = "eye_none",
            name = "No Eyewear",
            description = "Clear view of the pocket",
            category = CosmeticCategory.EYEWEAR,
            rarity = CosmeticRarity.COMMON,
            coinPrice = 0,
            primaryColor = Color(0xFF78909C),
            secondaryColor = Color.White,
            isDefaultFree = true
        ),
        CosmeticItem(
            id = "eye_aviators",
            name = "Gold Aviators",
            description = "Cool reflective shades",
            category = CosmeticCategory.EYEWEAR,
            rarity = CosmeticRarity.COMMON,
            coinPrice = 95,
            primaryColor = Color(0xFF263238),
            secondaryColor = ArcadeGold,
            boardId = "summer_resort"
        ),
        CosmeticItem(
            id = "eye_sport_wrap",
            name = "Pro Sport Shades",
            description = "Aerodynamic cyan wraparounds",
            category = CosmeticCategory.EYEWEAR,
            rarity = CosmeticRarity.RARE,
            coinPrice = 135,
            primaryColor = ArcadeAqua,
            secondaryColor = Color(0xFF172542),
            boardId = "summer_resort"
        ),
        CosmeticItem(
            id = "eye_star_frames",
            name = "Starburst Glasses",
            description = "Flashy gold star party frames",
            category = CosmeticCategory.EYEWEAR,
            rarity = CosmeticRarity.EPIC,
            coinPrice = 210,
            primaryColor = ArcadeGold,
            secondaryColor = ArcadeBerry,
            boardId = "royal_champ"
        ),
        CosmeticItem(
            id = "eye_pixel_visor",
            name = "8-Bit Deal Shades",
            description = "Blocky retro arcade pixel shades",
            category = CosmeticCategory.EYEWEAR,
            rarity = CosmeticRarity.RARE,
            coinPrice = 150,
            primaryColor = Color(0xFF111827),
            secondaryColor = Color.White,
            boardId = "retro_lanes"
        ),
        CosmeticItem(
            id = "eye_neon_goggles",
            name = "Neon Pulse Visor",
            description = "Wide glowing magenta cyber visor",
            category = CosmeticCategory.EYEWEAR,
            rarity = CosmeticRarity.EPIC,
            coinPrice = 225,
            primaryColor = Color(0xFFFF40C5),
            secondaryColor = Color(0xFF00F0FF),
            boardId = "neon_nights"
        ),
        CosmeticItem(
            id = "eye_monocle",
            name = "Golden Monocle",
            description = "Distinguished royal precision lens",
            category = CosmeticCategory.EYEWEAR,
            rarity = CosmeticRarity.EPIC,
            coinPrice = 220,
            primaryColor = ArcadeGold,
            secondaryColor = Color(0xFFD5F7FC),
            boardId = "royal_champ"
        ),
        CosmeticItem(
            id = "eye_heart_shades",
            name = "Coral Heart Shades",
            description = "Playful sunset resort frames",
            category = CosmeticCategory.EYEWEAR,
            rarity = CosmeticRarity.RARE,
            coinPrice = 145,
            primaryColor = ArcadeCoral,
            secondaryColor = Color(0xFFFFB29E),
            boardId = "summer_resort"
        ),

        // ---- TITLES ----
        CosmeticItem(
            id = "title_rookie",
            name = "Alley Rookie",
            description = "Starter player title",
            category = CosmeticCategory.TITLE,
            rarity = CosmeticRarity.COMMON,
            coinPrice = 0,
            primaryColor = ArcadeAqua,
            secondaryColor = Color.White,
            isDefaultFree = true
        ),
        CosmeticItem(
            id = "title_pin_crusher",
            name = "Pin Crusher",
            description = "Known for explosive pocket hits",
            category = CosmeticCategory.TITLE,
            rarity = CosmeticRarity.COMMON,
            coinPrice = 75,
            primaryColor = ArcadeCoral,
            secondaryColor = ArcadeGold,
            boardId = "retro_lanes"
        ),
        CosmeticItem(
            id = "title_curve_wizard",
            name = "Curve Wizard",
            description = "Master of late dry-board hook",
            category = CosmeticCategory.TITLE,
            rarity = CosmeticRarity.RARE,
            coinPrice = 115,
            primaryColor = ArcadeAqua,
            secondaryColor = ArcadeMint,
            boardId = "retro_lanes"
        ),
        CosmeticItem(
            id = "title_turkey_hunter",
            name = "Turkey Hunter",
            description = "Three strikes in a row specialist",
            category = CosmeticCategory.TITLE,
            rarity = CosmeticRarity.RARE,
            coinPrice = 130,
            primaryColor = ArcadeCoral,
            secondaryColor = Color.White,
            boardId = "retro_lanes"
        ),
        CosmeticItem(
            id = "title_cosmic_ace",
            name = "Cosmic Ace",
            description = "Shines brightest under neon lights",
            category = CosmeticCategory.TITLE,
            rarity = CosmeticRarity.RARE,
            coinPrice = 125,
            primaryColor = Color(0xFF7C4DFF),
            secondaryColor = Color(0xFF00F0FF),
            boardId = "neon_nights"
        ),
        CosmeticItem(
            id = "title_disco_roller",
            name = "Midnight Roller",
            description = "Late-night strike machine",
            category = CosmeticCategory.TITLE,
            rarity = CosmeticRarity.COMMON,
            coinPrice = 85,
            primaryColor = ArcadeBerry,
            secondaryColor = ArcadeGold,
            boardId = "neon_nights"
        ),
        CosmeticItem(
            id = "title_glow_pro",
            name = "Glow Circuit Pro",
            description = "Precision under ultraviolet lanes",
            category = CosmeticCategory.TITLE,
            rarity = CosmeticRarity.EPIC,
            coinPrice = 180,
            primaryColor = Color(0xFF00F0FF),
            secondaryColor = Color(0xFFFF40C5),
            boardId = "neon_nights"
        ),
        CosmeticItem(
            id = "title_neon_vip",
            name = "Neon VIP",
            description = "Exclusive after-hours VIP badge",
            category = CosmeticCategory.TITLE,
            rarity = CosmeticRarity.RARE,
            coinPrice = 135,
            primaryColor = Color(0xFFFF40C5),
            secondaryColor = Color.White,
            boardId = "neon_nights"
        ),
        CosmeticItem(
            id = "title_lane_monarch",
            name = "Lane Monarch",
            description = "Rules every tournament bracket",
            category = CosmeticCategory.TITLE,
            rarity = CosmeticRarity.EPIC,
            coinPrice = 190,
            primaryColor = ArcadeGold,
            secondaryColor = Color(0xFF5E35B1),
            boardId = "royal_champ"
        ),
        CosmeticItem(
            id = "title_golden_arm",
            name = "Golden Arm",
            description = "Silky smooth swing mechanics",
            category = CosmeticCategory.TITLE,
            rarity = CosmeticRarity.RARE,
            coinPrice = 140,
            primaryColor = ArcadeGold,
            secondaryColor = ArcadeCoral,
            boardId = "royal_champ"
        ),
        CosmeticItem(
            id = "title_spare_doctor",
            name = "Spare Doctor",
            description = "No split is safe",
            category = CosmeticCategory.TITLE,
            rarity = CosmeticRarity.RARE,
            coinPrice = 130,
            primaryColor = ArcadeMint,
            secondaryColor = ArcadeGold,
            boardId = "royal_champ"
        ),
        CosmeticItem(
            id = "title_island_pro",
            name = "Island Striker",
            description = "Laid-back boardwalk champion",
            category = CosmeticCategory.TITLE,
            rarity = CosmeticRarity.COMMON,
            coinPrice = 85,
            primaryColor = ArcadeAqua,
            secondaryColor = ArcadeGold,
            boardId = "summer_resort"
        ),
        CosmeticItem(
            id = "title_sun_chasers",
            name = "Sunset Bowler",
            description = "Golden hour clutch finisher",
            category = CosmeticCategory.TITLE,
            rarity = CosmeticRarity.RARE,
            coinPrice = 120,
            primaryColor = Color(0xFFFF7043),
            secondaryColor = ArcadeGold,
            boardId = "summer_resort"
        ),
        CosmeticItem(
            id = "title_wave_rider",
            name = "Wave Rider",
            description = "Hooks smoother than ocean swells",
            category = CosmeticCategory.TITLE,
            rarity = CosmeticRarity.RARE,
            coinPrice = 125,
            primaryColor = Color(0xFF00ACC1),
            secondaryColor = Color.White
        )
    )

    private val itemsByIdMap: Map<String, CosmeticItem> = allItems.associateBy { it.id }

    fun byId(id: String): CosmeticItem? = itemsByIdMap[id]

    fun byCategory(category: CosmeticCategory): List<CosmeticItem> =
        allItems.filter { it.category == category }

    val giftBoards: List<GiftBoardDef> = listOf(
        GiftBoardDef(
            id = "retro_lanes",
            title = "Retro Lanes",
            subtitle = "Classic bowling hall gear & vintage style",
            accentColor = ArcadeCoral,
            itemIds = listOf(
                "hat_arcade_cap",
                "hat_headband",
                "hat_fedora",
                "costume_retro_stripes",
                "costume_varsity",
                "eye_pixel_visor",
                "title_pin_crusher",
                "title_curve_wizard",
                "title_turkey_hunter"
            ),
            grandPrizeItemId = "costume_vintage_tux"
        ),
        GiftBoardDef(
            id = "neon_nights",
            title = "Neon Nightlife",
            subtitle = "Glow-in-the-dark cosmic alley fashion",
            accentColor = ArcadeBerry,
            itemIds = listOf(
                "hat_beanie",
                "hat_cyber_helm",
                "costume_flame_hoodie",
                "costume_neon_vest",
                "eye_neon_goggles",
                "title_cosmic_ace",
                "title_disco_roller",
                "title_glow_pro",
                "title_neon_vip"
            ),
            grandPrizeItemId = "costume_cyber_jacket"
        ),
        GiftBoardDef(
            id = "royal_champ",
            title = "Royal Champion",
            subtitle = "Gold-trimmed championship prestige gear",
            accentColor = ArcadeGold,
            itemIds = listOf(
                "hat_party_cone",
                "hat_halo",
                "costume_royal_blazer",
                "costume_gold_jersey",
                "eye_star_frames",
                "eye_monocle",
                "title_lane_monarch",
                "title_golden_arm",
                "title_spare_doctor"
            ),
            grandPrizeItemId = "hat_royal_crown"
        ),
        GiftBoardDef(
            id = "summer_resort",
            title = "Summer Resort",
            subtitle = "Sunny boardwalk shades & island vibes",
            accentColor = ArcadeAqua,
            itemIds = listOf(
                "hat_retro_visor",
                "hat_bucket",
                "costume_tracksuit",
                "costume_aloha",
                "eye_aviators",
                "eye_sport_wrap",
                "eye_heart_shades",
                "title_island_pro",
                "title_sun_chasers"
            ),
            grandPrizeItemId = "costume_resort_legend"
        )
    )

    fun boardById(id: String): GiftBoardDef? = giftBoards.firstOrNull { it.id == id }

    /**
     * Fun preset loadouts for local pass-and-play friends and AI bots so every player has personality.
     */
    fun presetLoadoutForPlayer(avatar: PlayerAvatar, isAi: Boolean): BowlerLoadout {
        if (isAi) {
            return BowlerLoadout(
                hatId = "hat_cyber_helm",
                costumeId = "costume_cyber_jacket",
                eyewearId = "eye_neon_goggles",
                titleId = "title_cosmic_ace",
                skinToneIndex = 0,
                hairColorIndex = 4
            )
        }
        return when (avatar) {
            PlayerAvatar.STRIKER -> BowlerLoadout("hat_arcade_cap", "costume_retro_stripes", "eye_none", "title_pin_crusher", 1, 0)
            PlayerAvatar.BOLT -> BowlerLoadout("hat_headband", "costume_varsity", "eye_sport_wrap", "title_curve_wizard", 2, 2)
            PlayerAvatar.WAVE -> BowlerLoadout("hat_retro_visor", "costume_aloha", "eye_aviators", "title_wave_rider", 1, 4)
            PlayerAvatar.MINT -> BowlerLoadout("hat_beanie", "costume_tracksuit", "eye_pixel_visor", "title_spare_doctor", 3, 1)
            PlayerAvatar.STAR -> BowlerLoadout("hat_party_cone", "costume_neon_vest", "eye_star_frames", "title_disco_roller", 0, 5)
            PlayerAvatar.CROWN -> BowlerLoadout("hat_royal_crown", "costume_royal_blazer", "eye_monocle", "title_lane_monarch", 2, 0)
            PlayerAvatar.FLAME -> BowlerLoadout("hat_fedora", "costume_flame_hoodie", "eye_heart_shades", "title_turkey_hunter", 4, 3)
            PlayerAvatar.ROBO -> BowlerLoadout("hat_cyber_helm", "costume_cyber_jacket", "eye_neon_goggles", "title_cosmic_ace", 0, 4)
        }
    }
}

object RewardCalculator {
    const val POINTS_PER_GIFT_TOKEN = 100

    fun calculateMatchReward(
        mode: GameMode,
        bestHumanScore: Int,
        strikes: Int,
        spares: Int,
        challengeCompleted: Boolean,
        previousRewardPoints: Int,
        previousDailyStreak: Int,
        lastPlayEpochDay: Long,
        currentEpochDay: Long
    ): MatchRewardSummary {
        val baseCoins = when (mode) {
            GameMode.QUICK_5 -> 30
            GameMode.PRACTICE -> 15
            GameMode.STANDARD -> 45
            GameMode.SPECIAL -> 55
            GameMode.KNOCKOUT -> 60
            GameMode.CHALLENGE -> 50
        }
        val scoreCoins = (bestHumanScore.coerceAtLeast(0) / 4).coerceAtMost(85)
        val streakHighlightBonus = if (strikes >= 5) 25 else if (strikes >= 3) 12 else 0
        val marksBonusCoins = (strikes * 12) + (spares * 6) + streakHighlightBonus
        val challengeBonusCoins = if (challengeCompleted) 65 else 0

        val isFirstMatchToday = currentEpochDay > lastPlayEpochDay
        val newDailyStreak = when {
            lastPlayEpochDay == 0L -> 1
            currentEpochDay == lastPlayEpochDay -> previousDailyStreak.coerceAtLeast(1)
            currentEpochDay == lastPlayEpochDay + 1L -> previousDailyStreak + 1
            else -> 1
        }
        val dailyStreakBonusCoins = if (isFirstMatchToday) {
            20 + (newDailyStreak.coerceAtMost(7) * 10)
        } else 0

        val totalCoinsEarned = baseCoins + scoreCoins + marksBonusCoins + challengeBonusCoins + dailyStreakBonusCoins

        val rawMeterGain = 45 +
            (strikes * 8) +
            (spares * 4) +
            (if (bestHumanScore >= 150) 20 else 0) +
            (if (challengeCompleted) 45 else 0) +
            (if (isFirstMatchToday) 35 else 0)

        val totalMeterPoints = previousRewardPoints.coerceIn(0, POINTS_PER_GIFT_TOKEN - 1) + rawMeterGain
        val giftTokensEarned = totalMeterPoints / POINTS_PER_GIFT_TOKEN
        val rewardPointsAfter = totalMeterPoints % POINTS_PER_GIFT_TOKEN

        return MatchRewardSummary(
            baseCoins = baseCoins,
            scoreCoins = scoreCoins,
            marksBonusCoins = marksBonusCoins,
            challengeBonusCoins = challengeBonusCoins,
            dailyStreakBonusCoins = dailyStreakBonusCoins,
            totalCoinsEarned = totalCoinsEarned,
            rewardPointsBefore = previousRewardPoints.coerceIn(0, POINTS_PER_GIFT_TOKEN - 1),
            rewardPointsAdded = rawMeterGain,
            rewardPointsAfter = rewardPointsAfter,
            giftTokensEarned = giftTokensEarned,
            newDailyStreak = newDailyStreak,
            isFirstMatchToday = isFirstMatchToday
        )
    }

    fun pickNextBoardGift(
        board: GiftBoardDef,
        unlockedBoardItemIds: Set<String>,
        random: Random = Random.Default
    ): GiftRevealResult? {
        val remaining = board.itemIds.filter { !unlockedBoardItemIds.contains(it) }
        if (remaining.isEmpty()) return null
        val chosenId = remaining[random.nextInt(remaining.size)]
        val chosenItem = CosmeticCatalog.byId(chosenId) ?: return null
        val completedBoardNow = (unlockedBoardItemIds + chosenId).containsAll(board.itemIds)
        val grandPrize = if (completedBoardNow) CosmeticCatalog.byId(board.grandPrizeItemId) else null
        return GiftRevealResult(
            boardId = board.id,
            item = chosenItem,
            grandPrizeUnlocked = grandPrize
        )
    }
}
