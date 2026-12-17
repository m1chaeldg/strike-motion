package com.kodersoft.games.registry

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material.icons.filled.SportsFootball
import androidx.compose.material.icons.filled.SportsHockey
import androidx.compose.material.icons.filled.SportsTennis
import androidx.compose.ui.graphics.Color
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeAquaDark
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeCoralDark
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeGoldDark
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy

internal fun sportsActionCatalogEntries(): List<GameCatalogEntry> = listOf(
    GameCatalogEntry(
        id = GameId.SLAPSHOT_BLITZ,
        title = "Slapshot Blitz",
        subtitle = "Fast-paced hockey shooting gallery & rebound one-timers",
        category = "Sports",
        playerCapacityLabel = "1–2P",
        controlHint = "Stick Swing & Aim",
        primaryColor = ArcadeAqua,
        rimColor = ArcadeAquaDark,
        contentColor = ArcadeNavy,
        icon = Icons.Filled.SportsHockey,
        featuredOrder = 28
    ),
    GameCatalogEntry(
        id = GameId.COURT_SWING,
        title = "Court Swing",
        subtitle = "Forehand, backhand & overhead smash tennis",
        category = "Sports",
        playerCapacityLabel = "1–2P",
        controlHint = "Footwork & Swing",
        primaryColor = ArcadeMint,
        rimColor = Color(0xFF0A8F5E),
        contentColor = ArcadeNavy,
        icon = Icons.Filled.SportsTennis,
        featuredOrder = 29
    ),
    GameCatalogEntry(
        id = GameId.STUNT_SHOT_ARENA,
        title = "Stunt Shot Arena",
        subtitle = "Physics trickshots off trampolines, fans & ramps",
        category = "Sports",
        playerCapacityLabel = "1–2P",
        controlHint = "Arm Aim & Throw",
        primaryColor = ArcadeGold,
        rimColor = ArcadeGoldDark,
        contentColor = ArcadeNavy,
        icon = Icons.Filled.AutoAwesome,
        featuredOrder = 30
    ),
    GameCatalogEntry(
        id = GameId.COURT_KINGS,
        title = "Court Kings 1v1",
        subtitle = "1v1 streetball with dribble, crossover & jump shots",
        category = "Sports",
        playerCapacityLabel = "1–2P",
        controlHint = "Dribble, Cross & Jump",
        primaryColor = ArcadeCoral,
        rimColor = ArcadeCoralDark,
        contentColor = ArcadeNavy,
        icon = Icons.Filled.SportsBasketball,
        featuredOrder = 31
    ),
    GameCatalogEntry(
        id = GameId.GRIDIRON_RUSH,
        title = "Gridiron Rush",
        subtitle = "QB passing, high-knee sprint & juke flag football",
        category = "Sports",
        playerCapacityLabel = "1–2P",
        controlHint = "Throw, Sprint & Lean",
        primaryColor = ArcadeMint,
        rimColor = Color(0xFF0A8F5E),
        contentColor = ArcadeNavy,
        icon = Icons.Filled.SportsFootball,
        featuredOrder = 32
    ),
    GameCatalogEntry(
        id = GameId.NEON_GRIND,
        title = "Neon Grind",
        subtitle = "Lean, jump & grind cyber rails while painting the city",
        category = "Action & Racing",
        playerCapacityLabel = "1–2P",
        controlHint = "Lean & Jump",
        primaryColor = ArcadeAqua,
        rimColor = ArcadeAquaDark,
        contentColor = ArcadeNavy,
        icon = Icons.Filled.DirectionsRun,
        featuredOrder = 33
    ),
    GameCatalogEntry(
        id = GameId.WINGSUIT_DROP,
        title = "Wingsuit Drop",
        subtitle = "Tuck to dive, spread to glide through sky hoops",
        category = "Action & Racing",
        playerCapacityLabel = "1–2P",
        controlHint = "Arm Span & Tilt",
        primaryColor = ArcadeGold,
        rimColor = ArcadeGoldDark,
        contentColor = ArcadeNavy,
        icon = Icons.Filled.Flight,
        featuredOrder = 34
    ),
    GameCatalogEntry(
        id = GameId.KART_WHEELERS,
        title = "Kart Wheelers",
        subtitle = "Air-wheel steering, drift boosts & item boxes",
        category = "Action & Racing",
        playerCapacityLabel = "1–2P",
        controlHint = "Steering Wheel & Lean",
        primaryColor = ArcadeCoral,
        rimColor = ArcadeCoralDark,
        contentColor = ArcadeNavy,
        icon = Icons.Filled.DirectionsCar,
        featuredOrder = 35
    ),
    GameCatalogEntry(
        id = GameId.ROOFTOP_RUNNER,
        title = "Rooftop Runner",
        subtitle = "3-lane parkour, jump, duck & grapple swings",
        category = "Action & Racing",
        playerCapacityLabel = "1–2P",
        controlHint = "Lean, Jump & Grapple",
        primaryColor = ArcadeMint,
        rimColor = Color(0xFF0A8F5E),
        contentColor = ArcadeNavy,
        icon = Icons.Filled.DirectionsRun,
        featuredOrder = 36
    ),
    GameCatalogEntry(
        id = GameId.TURBO_SPRINT,
        title = "Turbo Sprint",
        subtitle = "High-speed 3-lane ring dash & turbo boost",
        category = "Action & Racing",
        playerCapacityLabel = "1–2P",
        controlHint = "Lean, Jump & Boost",
        primaryColor = ArcadeGold,
        rimColor = ArcadeGoldDark,
        contentColor = ArcadeNavy,
        icon = Icons.Filled.Bolt,
        featuredOrder = 37
    )
)
