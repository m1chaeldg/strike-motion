package com.kodersoft.core.tv

import androidx.compose.ui.graphics.Color
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.LobbyCheckedInPlayer
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint

enum class TvLobbyGame(val title: String, val subtitle: String, val accent: Color) {
    BOWLING("Motion Bowling", "10-Frame, Spare & Knockout", ArcadeCoral),
    COURT("Court Rally", "Tennis, Badminton & Pickleball", ArcadeAqua),
    SOCCER("Penalty Kick", "Shootout & Golden Ball", ArcadeMint),
    JUGLR("AR Juglr", "Full-Body Reflex Juggling", ArcadeGold),
    AIRSLASH("AirSlash", "3D Slash & 2D Catch Rhythm", ArcadeCoral),
    PADDLE_SMASH("Paddle Smash", "Neon Motion Brick Buster", ArcadeAqua),
    BLADE_ORCHARD("Blade Orchard", "Katana Fruit Slicer & Combo Blitz", ArcadeCoral),
    BONK_BURROW("Bonk Burrow", "Whac-a-Mole Reflex Burrows", ArcadeGold),
    NET_GUARDIAN("Net Guardian", "Full-Body Goalkeeper Saves", ArcadeMint),
    BARNYARD_BLITZ("Barnyard Blitz", "2P Party Micro-Games", ArcadeGold),
    REFLEX_LAB("Reflex Lab", "Box Touch, Laser Dodge & Cone Sprint", ArcadeAqua),
    QUIVER_QUEST("Quiver Quest", "Two-Handed Bow Archery", ArcadeMint),
    SKETCH_INVADERS("Sketch Invaders", "Notebook Doodle Arcade Shooter", ArcadeCoral),
    MAZE_CHOMPER("Maze Chomper", "Neon Maze Arm-Joystick Chase", ArcadeGold),
    CLANK_BRAWLERS("Clank Brawlers", "1v1 Robot Physics Brawler", ArcadeAqua),
    HOOP_STREAK("Hoop Streak", "Arc Basketball Shootout", ArcadeCoral),
    SLUGGER_DERBY("Slugger Derby", "Baseball Home Run Derby", ArcadeMint),
    SKY_GLIDER("Sky Glider", "Aerial Ring-Flying Racer", ArcadeAqua),
    POSE_MIMIC("Pose Mimic", "Silhouette Pose Party", ArcadeMint),
    FLAME_HOP("Flame Hop", "1-4P Sweeping Flame Jumper", ArcadeGold),
    FOUR_IN_A_ROW("Four-in-a-Row", "Active Disc Toss Connect 4", ArcadeCoral),
    CHOMP_FRENZY("Chomp Frenzy", "1-4P Marble Pit Gobbler", ArcadeMint),
    JUMP_TRIVIA("Jump Trivia", "1-4P Active TV Quiz Show", ArcadeGold),
    SWIPE_2048("Swipe 2048", "Arm-Swipe 2048 Puzzle", ArcadeAqua),
    CONSTELLATION_MATCH("Constellation Match", "Star-Linking Speed Puzzle", ArcadeAqua),
    SKY_ALPHABET("Sky Alphabet", "Flap & Pop Letter Clouds", ArcadeGold),
    PUDDLE_HOPPER("Puddle Hopper", "Splash & Pop Kids Party", ArcadeMint),
    SLAPSHOT_BLITZ("Slapshot Blitz", "Hockey Shooting Gallery", ArcadeAqua),
    COURT_SWING("Court Swing", "Forehand & Smash Tennis", ArcadeMint),
    STUNT_SHOT_ARENA("Stunt Shot Arena", "Physics Trickshot Courses", ArcadeGold),
    COURT_KINGS("Court Kings 1v1", "Streetball 1v1 Duel", ArcadeCoral),
    GRIDIRON_RUSH("Gridiron Rush", "Arcade Flag Football", ArcadeMint),
    NEON_GRIND("Neon Grind", "Cyber Skate & Paint Racer", ArcadeAqua),
    WINGSUIT_DROP("Wingsuit Drop", "Skydiving Hoop Slalom", ArcadeGold),
    KART_WHEELERS("Kart Wheelers", "Air-Wheel Kart Racer", ArcadeCoral),
    ROOFTOP_RUNNER("Rooftop Runner", "Skyline Parkour Dash", ArcadeMint),
    TURBO_SPRINT("Turbo Sprint", "Supersonic Ring Racer", ArcadeGold)
}

data class TvLobbyUiState(
    val selectedGame: TvLobbyGame = TvLobbyGame.BOWLING,
    val isOnSetupScreen: Boolean = false,
    val setupGameTitle: String = "",
    val pose: PoseSnapshot? = null,
    val isFramed: Boolean = false,
    val launchProgress: Float = 0f,
    val prevGameProgress: Float = 0f,
    val nextGameProgress: Float = 0f,
    val checkInProgress: Float = 0f,
    val skipOrUndoProgress: Float = 0f,
    val backHomeProgress: Float = 0f,
    val checkedInPlayers: List<LobbyCheckedInPlayer> = emptyList(),
    val maxPlayers: Int = 6,
    val checkInBanner: String? = null
)
