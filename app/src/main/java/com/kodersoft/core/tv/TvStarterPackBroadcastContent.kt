package com.kodersoft.core.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.games.barnyardblitz.BarnyardBlitzArenaCanvas
import com.kodersoft.games.barnyardblitz.BarnyardPhase
import com.kodersoft.games.barnyardblitz.BarnyardUiState
import com.kodersoft.games.bonkburrow.BonkBurrowArenaCanvas
import com.kodersoft.games.bonkburrow.BonkBurrowGameMode
import com.kodersoft.games.bonkburrow.BonkBurrowPhase
import com.kodersoft.games.bonkburrow.BonkBurrowUiState
import com.kodersoft.games.clankbrawlers.ClankBrawlersArenaCanvas
import com.kodersoft.games.clankbrawlers.ClankPhase
import com.kodersoft.games.clankbrawlers.ClankUiState
import com.kodersoft.games.hoopstreak.HoopPhase
import com.kodersoft.games.hoopstreak.HoopStreakArenaCanvas
import com.kodersoft.games.hoopstreak.HoopUiState
import com.kodersoft.games.mazechomper.MazeChomperArenaCanvas
import com.kodersoft.games.mazechomper.MazePhase
import com.kodersoft.games.mazechomper.MazeUiState
import com.kodersoft.games.netguardian.NetGuardianArenaCanvas
import com.kodersoft.games.netguardian.NetGuardianGameMode
import com.kodersoft.games.netguardian.NetGuardianPhase
import com.kodersoft.games.netguardian.NetGuardianUiState
import com.kodersoft.games.quiverquest.QuiverPhase
import com.kodersoft.games.quiverquest.QuiverQuestArenaCanvas
import com.kodersoft.games.quiverquest.QuiverUiState
import com.kodersoft.games.reflexlab.ReflexLabArenaCanvas
import com.kodersoft.games.reflexlab.ReflexPhase
import com.kodersoft.games.reflexlab.ReflexUiState
import com.kodersoft.games.sketchinvaders.SketchInvadersArenaCanvas
import com.kodersoft.games.sketchinvaders.SketchPhase
import com.kodersoft.games.sketchinvaders.SketchUiState
import com.kodersoft.games.sluggerderby.SluggerDerbyArenaCanvas
import com.kodersoft.games.sluggerderby.SluggerPhase
import com.kodersoft.games.sluggerderby.SluggerUiState
import com.kodersoft.games.skyglider.SkyGliderArenaCanvas
import com.kodersoft.games.skyglider.SkyGliderPhase
import com.kodersoft.games.skyglider.SkyGliderUiState
import com.kodersoft.games.posemimic.PoseMimicArenaCanvas
import com.kodersoft.games.posemimic.PoseMimicPhase
import com.kodersoft.games.posemimic.PoseMimicUiState
import com.kodersoft.games.flamehop.FlameHopArenaCanvas
import com.kodersoft.games.flamehop.FlameHopPhase
import com.kodersoft.games.flamehop.FlameHopUiState
import com.kodersoft.games.fourinarow.FourInARowArenaCanvas
import com.kodersoft.games.fourinarow.FourInARowPhase
import com.kodersoft.games.fourinarow.FourInARowUiState
import com.kodersoft.games.chompfrenzy.ChompFrenzyArenaCanvas
import com.kodersoft.games.chompfrenzy.ChompFrenzyPhase
import com.kodersoft.games.chompfrenzy.ChompFrenzyUiState
import com.kodersoft.games.jumptrivia.JumpTriviaArenaCanvas
import com.kodersoft.games.jumptrivia.JumpTriviaPhase
import com.kodersoft.games.jumptrivia.JumpTriviaUiState
import com.kodersoft.games.swipe2048.Swipe2048ArenaCanvas
import com.kodersoft.games.swipe2048.Swipe2048Phase
import com.kodersoft.games.swipe2048.Swipe2048UiState
import com.kodersoft.games.constellationmatch.ConstellationArenaCanvas
import com.kodersoft.games.constellationmatch.ConstellationPhase
import com.kodersoft.games.constellationmatch.ConstellationUiState
import com.kodersoft.games.skyalphabet.SkyAlphabetArenaCanvas
import com.kodersoft.games.skyalphabet.SkyAlphabetPhase
import com.kodersoft.games.skyalphabet.SkyAlphabetUiState
import com.kodersoft.games.puddlehopper.PuddleHopperArenaCanvas
import com.kodersoft.games.puddlehopper.PuddleHopperPhase
import com.kodersoft.games.puddlehopper.PuddleHopperUiState

@Composable
private fun TvMiniGameBroadcastScaffold(
    backgroundColor: Color,
    statusText: String,
    statusColor: Color,
    tvIconColor: Color = statusColor,
    pillAlpha: Float = 0.72f,
    displayName: String,
    gameOverOverlay: (@Composable () -> Unit)? = null,
    canvasContent: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        canvasContent()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = pillAlpha)
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.titleMedium,
                    color = statusColor,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.72f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tv,
                        contentDescription = null,
                        tint = tvIconColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        }
        gameOverOverlay?.invoke()
    }
}

@Composable
internal fun TvBroadcastBonkBurrowContent(
    state: BonkBurrowUiState,
    liveArFrame: ImageBitmap?,
    displayName: String
) {
    val scoreText = if (state.setup.gameMode == BonkBurrowGameMode.COMPETITIVE_2P) {
        "${state.setup.player1Name}: ${state.p1Score}  |  ${state.setup.player2Name}: ${state.p2Score}"
    } else {
        "SCORE ${state.p1Score} • COMBO x${state.p1Combo}"
    }
    val modeTail = if (state.setup.gameMode.durationSec != null) {
        "TIME ${state.timeRemainingSec.toInt()}s"
    } else {
        "MISSES ${state.misses}/${state.maxMisses}"
    }
    TvMiniGameBroadcastScaffold(
        backgroundColor = Color(0xFF1A3A1E),
        statusText = "BONK BURROW • ${state.setup.gameMode.label.uppercase()} • $scoreText • $modeTail",
        statusColor = ArcadeGold,
        displayName = displayName,
        gameOverOverlay = if (state.phase == BonkBurrowPhase.GAME_OVER) {
            {
                val is2P = state.setup.gameMode == BonkBurrowGameMode.COMPETITIVE_2P
                TvGameOverBroadcastOverlay(
                    gameTitle = "BONK BURROW",
                    headline = if (is2P) {
                        when {
                            state.p1Score > state.p2Score -> "${state.setup.player1Name} WINS!"
                            state.p2Score > state.p1Score -> "${state.setup.player2Name} WINS!"
                            else -> "TIE GAME!"
                        }
                    } else "MATCH COMPLETE!",
                    subheadline = state.setup.gameMode.label,
                    stats = if (is2P) listOf(
                        TvMatchStatItem(state.setup.player1Name, "${state.p1Score}", ArcadeAqua),
                        TvMatchStatItem(state.setup.player2Name, "${state.p2Score}", ArcadeCoral)
                    ) else listOf(
                        TvMatchStatItem("Score", "${state.p1Score}", ArcadeGold),
                        TvMatchStatItem("Best Combo", "${state.p1BestCombo}x", ArcadeMint)
                    ),
                    accentColor = ArcadeGold,
                    displayName = displayName
                )
            }
        } else null
    ) {
        BonkBurrowArenaCanvas(
            state = state,
            liveArFrame = liveArFrame,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
internal fun TvBroadcastNetGuardianContent(
    state: NetGuardianUiState,
    liveArFrame: ImageBitmap?,
    displayName: String
) {
    val tail = if (state.setup.gameMode == NetGuardianGameMode.PENALTY_SHOOTOUT) {
        "SHOT ${state.shotsFaced}/${state.totalShootoutShots}"
    } else {
        "CONCEDED ${state.goalsConceded}/${state.maxConcededEndless}"
    }
    TvMiniGameBroadcastScaffold(
        backgroundColor = Color(0xFF0A192F),
        statusText = "NET GUARDIAN • SCORE ${state.score} • SAVES ${state.saves} • $tail",
        statusColor = ArcadeMint,
        displayName = displayName,
        gameOverOverlay = if (state.phase == NetGuardianPhase.GAME_OVER) {
            {
                TvGameOverBroadcastOverlay(
                    gameTitle = "NET GUARDIAN",
                    headline = "FULL TIME!",
                    subheadline = state.setup.gameMode.label,
                    stats = listOf(
                        TvMatchStatItem("Score", "${state.score}", ArcadeGold),
                        TvMatchStatItem("Saves", "${state.saves}", ArcadeMint),
                        TvMatchStatItem("Conceded", "${state.goalsConceded}", ArcadeCoral)
                    ),
                    accentColor = ArcadeMint,
                    displayName = displayName
                )
            }
        } else null
    ) {
        NetGuardianArenaCanvas(
            state = state,
            liveArFrame = liveArFrame,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
internal fun TvBroadcastBarnyardBlitzContent(
    state: BarnyardUiState,
    liveArFrame: ImageBitmap?,
    displayName: String
) {
    val title = state.currentMicroGame.title.uppercase()
    val scoreLine = "${state.setup.player1Name} ${state.p1Wins} – ${state.p2Wins} ${state.setup.player2Name}"
    TvMiniGameBroadcastScaffold(
        backgroundColor = Color(0xFF3E2723),
        statusText = "BARNYARD BLITZ • $title • $scoreLine",
        statusColor = ArcadeGold,
        displayName = displayName,
        gameOverOverlay = if (state.phase == BarnyardPhase.GAME_OVER) {
            {
                val headline = when {
                    state.p1Wins > state.p2Wins -> "${state.setup.player1Name} WINS!"
                    state.p2Wins > state.p1Wins -> "${state.setup.player2Name} WINS!"
                    else -> "TIE MATCH!"
                }
                TvGameOverBroadcastOverlay(
                    gameTitle = "BARNYARD BLITZ",
                    headline = headline,
                    subheadline = "Final Match Standings",
                    stats = listOf(
                        TvMatchStatItem(state.setup.player1Name, "${state.p1Wins} wins", ArcadeAqua),
                        TvMatchStatItem(state.setup.player2Name, "${state.p2Wins} wins", ArcadeCoral)
                    ),
                    accentColor = ArcadeGold,
                    displayName = displayName
                )
            }
        } else null
    ) {
        BarnyardBlitzArenaCanvas(
            state = state,
            liveArFrame = liveArFrame,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
internal fun TvBroadcastReflexLabContent(
    state: ReflexUiState,
    liveArFrame: ImageBitmap?,
    displayName: String
) {
    val drill = state.activeDrill.label.uppercase()
    TvMiniGameBroadcastScaffold(
        backgroundColor = Color(0xFF0A0F1E),
        statusText = "REFLEX LAB • $drill • SCORE ${state.score} • ${state.timeRemainingSec.toInt()}s",
        statusColor = ArcadeAqua,
        displayName = displayName,
        gameOverOverlay = if (state.phase == ReflexPhase.GAME_OVER) {
            {
                TvGameOverBroadcastOverlay(
                    gameTitle = "REFLEX LAB",
                    headline = "DRILL COMPLETE!",
                    subheadline = state.activeDrill.label,
                    stats = listOf(
                        TvMatchStatItem("Score", "${state.score}", ArcadeGold),
                        TvMatchStatItem("Combo", "${state.combo}x", ArcadeMint),
                        TvMatchStatItem("Best", "${state.bestScore}", ArcadeAqua)
                    ),
                    accentColor = ArcadeAqua,
                    displayName = displayName
                )
            }
        } else null
    ) {
        ReflexLabArenaCanvas(
            state = state,
            liveArFrame = liveArFrame,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
internal fun TvBroadcastQuiverQuestContent(
    state: QuiverUiState,
    liveArFrame: ImageBitmap?,
    displayName: String
) {
    TvMiniGameBroadcastScaffold(
        backgroundColor = Color(0xFF1B3A24),
        statusText = "QUIVER QUEST • SCORE ${state.p1Score} • HITS ${state.p1Hits} • ${state.timeRemainingSec.toInt()}s",
        statusColor = ArcadeMint,
        displayName = displayName,
        gameOverOverlay = if (state.phase == QuiverPhase.GAME_OVER) {
            {
                TvGameOverBroadcastOverlay(
                    gameTitle = "QUIVER QUEST",
                    headline = "ARCHERY COMPLETE!",
                    subheadline = state.setup.gameMode.label,
                    stats = listOf(
                        TvMatchStatItem("Score", "${state.p1Score}", ArcadeGold),
                        TvMatchStatItem("Hits", "${state.p1Hits}", ArcadeMint),
                        TvMatchStatItem("Best", "${state.bestScore}", ArcadeCoral)
                    ),
                    accentColor = ArcadeMint,
                    displayName = displayName
                )
            }
        } else null
    ) {
        QuiverQuestArenaCanvas(
            state = state,
            liveArFrame = liveArFrame,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
internal fun TvBroadcastSketchInvadersContent(
    state: SketchUiState,
    liveArFrame: ImageBitmap?,
    displayName: String
) {
    TvMiniGameBroadcastScaffold(
        backgroundColor = Color(0xFFFDF8E7),
        statusText = "SKETCH INVADERS • WAVE ${state.wave} • SCORE ${state.score} • ♥ ${state.lives}",
        statusColor = ArcadeGold,
        tvIconColor = ArcadeCoral,
        pillAlpha = 0.78f,
        displayName = displayName,
        gameOverOverlay = if (state.phase == SketchPhase.GAME_OVER) {
            {
                TvGameOverBroadcastOverlay(
                    gameTitle = "SKETCH INVADERS",
                    headline = "INVASION ENDED!",
                    subheadline = "Wave ${state.wave} Reached",
                    stats = listOf(
                        TvMatchStatItem("Score", "${state.score}", ArcadeGold),
                        TvMatchStatItem("Wave", "${state.wave}", ArcadeAqua)
                    ),
                    accentColor = ArcadeGold,
                    displayName = displayName
                )
            }
        } else null
    ) {
        SketchInvadersArenaCanvas(
            state = state,
            liveArFrame = liveArFrame,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
internal fun TvBroadcastMazeChomperContent(
    state: MazeUiState,
    displayName: String
) {
    val score = state.players.firstOrNull()?.score ?: 0
    TvMiniGameBroadcastScaffold(
        backgroundColor = Color(0xFF06091A),
        statusText = "MAZE CHOMPER • LV ${state.level} • SCORE $score • ♥ ${state.lives}",
        statusColor = ArcadeGold,
        pillAlpha = 0.78f,
        displayName = displayName,
        gameOverOverlay = if (state.phase == MazePhase.GAME_OVER) {
            {
                TvGameOverBroadcastOverlay(
                    gameTitle = "MAZE CHOMPER",
                    headline = "MAZE COMPLETE!",
                    subheadline = "Level ${state.level}",
                    stats = listOf(
                        TvMatchStatItem("Score", "$score", ArcadeGold),
                        TvMatchStatItem("Level", "${state.level}", ArcadeAqua)
                    ),
                    accentColor = ArcadeGold,
                    displayName = displayName
                )
            }
        } else null
    ) {
        MazeChomperArenaCanvas(
            state = state,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
internal fun TvBroadcastClankBrawlersContent(
    state: ClankUiState,
    displayName: String
) {
    val p1 = "${state.setup.player1Name} ${state.p1Wins} (${state.bot1.hp}%)"
    val p2 = "(${state.bot2.hp}%) ${state.p2Wins} ${state.setup.player2Name}"
    TvMiniGameBroadcastScaffold(
        backgroundColor = Color(0xFF1B1F2E),
        statusText = "CLANK BRAWLERS • $p1 – $p2",
        statusColor = ArcadeAqua,
        pillAlpha = 0.78f,
        displayName = displayName,
        gameOverOverlay = if (state.phase == ClankPhase.GAME_OVER) {
            {
                val headline = when {
                    state.p1Wins > state.p2Wins -> "${state.setup.player1Name} WINS!"
                    state.p2Wins > state.p1Wins -> "${state.setup.player2Name} WINS!"
                    else -> "MATCH OVER!"
                }
                TvGameOverBroadcastOverlay(
                    gameTitle = "CLANK BRAWLERS",
                    headline = headline,
                    subheadline = "Arena Knockout",
                    stats = listOf(
                        TvMatchStatItem(state.setup.player1Name, "${state.p1Wins} wins", ArcadeAqua),
                        TvMatchStatItem(state.setup.player2Name, "${state.p2Wins} wins", ArcadeCoral)
                    ),
                    accentColor = ArcadeAqua,
                    displayName = displayName
                )
            }
        } else null
    ) {
        ClankBrawlersArenaCanvas(
            state = state,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
internal fun TvBroadcastHoopStreakContent(
    state: HoopUiState,
    displayName: String
) {
    val fireSuffix = if (state.isOnFire) " (ON FIRE 2X!)" else ""
    TvMiniGameBroadcastScaffold(
        backgroundColor = Color(0xFF1A1423),
        statusText = "HOOP STREAK • SCORE ${state.p1Score} • STREAK ${state.streak}$fireSuffix",
        statusColor = ArcadeGold,
        tvIconColor = ArcadeCoral,
        pillAlpha = 0.78f,
        displayName = displayName,
        gameOverOverlay = if (state.phase == HoopPhase.GAME_OVER) {
            {
                TvGameOverBroadcastOverlay(
                    gameTitle = "HOOP STREAK",
                    headline = "BUZZER BEATER!",
                    subheadline = "Final Box Score",
                    stats = listOf(
                        TvMatchStatItem("Score", "${state.p1Score}", ArcadeGold),
                        TvMatchStatItem("Best Score", "${state.bestScore}", ArcadeCoral)
                    ),
                    accentColor = ArcadeGold,
                    displayName = displayName
                )
            }
        } else null
    ) {
        HoopStreakArenaCanvas(
            state = state,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
internal fun TvBroadcastSluggerDerbyContent(
    state: SluggerUiState,
    displayName: String
) {
    TvMiniGameBroadcastScaffold(
        backgroundColor = Color(0xFF0D2818),
        statusText = "SLUGGER DERBY • SCORE ${state.score} • HR ${state.homeRuns} • OUTS ${state.outs}/${state.maxOuts}",
        statusColor = ArcadeGold,
        tvIconColor = ArcadeMint,
        pillAlpha = 0.78f,
        displayName = displayName,
        gameOverOverlay = if (state.phase == SluggerPhase.GAME_OVER) {
            {
                TvGameOverBroadcastOverlay(
                    gameTitle = "SLUGGER DERBY",
                    headline = "DERBY COMPLETE!",
                    subheadline = "Final Scorecard",
                    stats = listOf(
                        TvMatchStatItem("Score", "${state.score}", ArcadeGold),
                        TvMatchStatItem("Home Runs", "${state.homeRuns}", ArcadeMint)
                    ),
                    accentColor = ArcadeMint,
                    displayName = displayName
                )
            }
        } else null
    ) {
        SluggerDerbyArenaCanvas(
            state = state,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
internal fun TvBroadcastSkyGliderContent(
    state: SkyGliderUiState,
    displayName: String
) {
    TvMiniGameBroadcastScaffold(
        backgroundColor = Color(0xFF0A1931),
        statusText = "SKY GLIDER • SCORE ${state.p1.score} • RINGS ${state.p1.ringsCleared} • ${state.p1.speedKts.toInt()} KTS",
        statusColor = ArcadeAqua,
        tvIconColor = ArcadeGold,
        pillAlpha = 0.78f,
        displayName = displayName,
        gameOverOverlay = if (state.phase == SkyGliderPhase.GAME_OVER) {
            {
                TvGameOverBroadcastOverlay(
                    gameTitle = "SKY GLIDER",
                    headline = "FLIGHT COMPLETE!",
                    subheadline = "Airspace Summary",
                    stats = listOf(
                        TvMatchStatItem("Score", "${state.p1.score}", ArcadeGold),
                        TvMatchStatItem("Rings", "${state.p1.ringsCleared}", ArcadeAqua)
                    ),
                    accentColor = ArcadeAqua,
                    displayName = displayName
                )
            }
        } else null
    ) {
        SkyGliderArenaCanvas(
            state = state,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
internal fun TvBroadcastPoseMimicContent(
    state: PoseMimicUiState,
    displayName: String
) {
    TvMiniGameBroadcastScaffold(
        backgroundColor = Color(0xFF1A0B2E),
        statusText = "POSE MIMIC • ${state.targetPose.name.uppercase()} • SCORE ${state.score} • MATCH ${(state.matchRatio * 100).toInt()}%",
        statusColor = ArcadeMint,
        tvIconColor = ArcadeGold,
        pillAlpha = 0.78f,
        displayName = displayName,
        gameOverOverlay = if (state.phase == PoseMimicPhase.GAME_OVER) {
            {
                TvGameOverBroadcastOverlay(
                    gameTitle = "POSE MIMIC",
                    headline = "SHOWTIME COMPLETE!",
                    subheadline = "Final Pose Score",
                    stats = listOf(
                        TvMatchStatItem("Score", "${state.score}", ArcadeGold),
                        TvMatchStatItem("Last Match", "${(state.matchRatio * 100).toInt()}%", ArcadeMint)
                    ),
                    accentColor = ArcadeMint,
                    displayName = displayName
                )
            }
        } else null
    ) {
        PoseMimicArenaCanvas(
            state = state,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
internal fun TvBroadcastFlameHopContent(
    state: FlameHopUiState,
    displayName: String
) {
    TvMiniGameBroadcastScaffold(
        backgroundColor = Color(0xFF1F0A0A),
        statusText = "FLAME HOP • SCORE ${state.score} • STREAK ${state.jumpStreak} • ALIVE ${state.players.count { it.alive }}/${state.players.size}",
        statusColor = ArcadeGold,
        tvIconColor = ArcadeCoral,
        pillAlpha = 0.78f,
        displayName = displayName,
        gameOverOverlay = if (state.phase == FlameHopPhase.GAME_OVER) {
            {
                TvGameOverBroadcastOverlay(
                    gameTitle = "FLAME HOP",
                    headline = "RUN COMPLETE!",
                    subheadline = "Lava Jump Results",
                    stats = listOf(
                        TvMatchStatItem("Score", "${state.score}", ArcadeGold),
                        TvMatchStatItem("Jump Streak", "${state.jumpStreak}", ArcadeCoral)
                    ),
                    accentColor = ArcadeCoral,
                    displayName = displayName
                )
            }
        } else null
    ) {
        FlameHopArenaCanvas(
            state = state,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
internal fun TvBroadcastFourInARowContent(
    state: FourInARowUiState,
    displayName: String
) {
    TvMiniGameBroadcastScaffold(
        backgroundColor = Color(0xFF0B132B),
        statusText = "FOUR-IN-A-ROW TOSS • P1 ${state.p1Wins} - ${state.p2Wins} • COL ${state.selectedCol + 1}",
        statusColor = ArcadeGold,
        tvIconColor = ArcadeCoral,
        pillAlpha = 0.78f,
        displayName = displayName,
        gameOverOverlay = if (state.phase == FourInARowPhase.GAME_OVER) {
            {
                val headline = when {
                    state.p1Wins > state.p2Wins -> "PLAYER 1 WINS!"
                    state.p2Wins > state.p1Wins -> "PLAYER 2 WINS!"
                    else -> "DRAW!"
                }
                TvGameOverBroadcastOverlay(
                    gameTitle = "FOUR-IN-A-ROW TOSS",
                    headline = headline,
                    subheadline = "Match Score",
                    stats = listOf(
                        TvMatchStatItem("Player 1", "${state.p1Wins}", ArcadeAqua),
                        TvMatchStatItem("Player 2", "${state.p2Wins}", ArcadeCoral)
                    ),
                    accentColor = ArcadeGold,
                    displayName = displayName
                )
            }
        } else null
    ) {
        FourInARowArenaCanvas(
            state = state,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
internal fun TvBroadcastChompFrenzyContent(
    state: ChompFrenzyUiState,
    displayName: String
) {
    val p1 = state.hippos.firstOrNull()?.score ?: 0
    TvMiniGameBroadcastScaffold(
        backgroundColor = Color(0xFF0F172A),
        statusText = "CHOMP FRENZY • YOU $p1 • TIME ${state.timeRemainingSec.toInt()}s",
        statusColor = ArcadeMint,
        tvIconColor = ArcadeGold,
        pillAlpha = 0.78f,
        displayName = displayName,
        gameOverOverlay = if (state.phase == ChompFrenzyPhase.GAME_OVER) {
            {
                TvGameOverBroadcastOverlay(
                    gameTitle = "CHOMP FRENZY",
                    headline = "FEEDING FRENZY OVER!",
                    subheadline = "Final Standings",
                    stats = state.hippos.take(4).mapIndexed { idx, h ->
                        TvMatchStatItem(if (idx == 0) "You" else "P${idx + 1}", "${h.score}", if (idx == 0) ArcadeMint else ArcadeAqua)
                    },
                    accentColor = ArcadeMint,
                    displayName = displayName
                )
            }
        } else null
    ) {
        ChompFrenzyArenaCanvas(
            state = state,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
internal fun TvBroadcastJumpTriviaContent(
    state: JumpTriviaUiState,
    displayName: String
) {
    TvMiniGameBroadcastScaffold(
        backgroundColor = Color(0xFF1E1B4B),
        statusText = "JUMP TRIVIA • Q${state.questionIndex + 1}/${state.totalQuestions} • SCORE ${state.score} • ${state.timeRemainingSec.toInt()}s",
        statusColor = ArcadeGold,
        tvIconColor = ArcadeAqua,
        pillAlpha = 0.78f,
        displayName = displayName,
        gameOverOverlay = if (state.phase == JumpTriviaPhase.GAME_OVER) {
            {
                TvGameOverBroadcastOverlay(
                    gameTitle = "JUMP TRIVIA",
                    headline = "QUIZ COMPLETE!",
                    subheadline = "${state.totalQuestions} Questions",
                    stats = listOf(
                        TvMatchStatItem("Score", "${state.score}", ArcadeGold),
                        TvMatchStatItem("Questions", "${state.totalQuestions}", ArcadeAqua)
                    ),
                    accentColor = ArcadeGold,
                    displayName = displayName
                )
            }
        } else null
    ) {
        JumpTriviaArenaCanvas(
            state = state,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
internal fun TvBroadcastSwipe2048Content(
    state: Swipe2048UiState,
    displayName: String
) {
    TvMiniGameBroadcastScaffold(
        backgroundColor = Color(0xFF0F172A),
        statusText = "SWIPE 2048 • SCORE ${state.score} • MAX TILE ${state.maxTile}",
        statusColor = ArcadeGold,
        tvIconColor = ArcadeAqua,
        pillAlpha = 0.78f,
        displayName = displayName,
        gameOverOverlay = if (state.phase == Swipe2048Phase.GAME_OVER) {
            {
                TvGameOverBroadcastOverlay(
                    gameTitle = "SWIPE 2048",
                    headline = if (state.maxTile >= 2048) "2048 REACHED!" else "GAME OVER!",
                    subheadline = "Puzzle Summary",
                    stats = listOf(
                        TvMatchStatItem("Score", "${state.score}", ArcadeGold),
                        TvMatchStatItem("Max Tile", "${state.maxTile}", ArcadeAqua)
                    ),
                    accentColor = ArcadeGold,
                    displayName = displayName
                )
            }
        } else null
    ) {
        Swipe2048ArenaCanvas(
            state = state,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
internal fun TvBroadcastConstellationContent(
    state: ConstellationUiState,
    displayName: String
) {
    TvMiniGameBroadcastScaffold(
        backgroundColor = Color(0xFF030712),
        statusText = "CONSTELLATION MATCH • ${state.pattern.name.uppercase()} • SCORE ${state.score} • ${state.timeRemainingSec.toInt()}s",
        statusColor = ArcadeAqua,
        tvIconColor = ArcadeGold,
        pillAlpha = 0.78f,
        displayName = displayName,
        gameOverOverlay = if (state.phase == ConstellationPhase.GAME_OVER) {
            {
                TvGameOverBroadcastOverlay(
                    gameTitle = "CONSTELLATION MATCH",
                    headline = "STARGAZE COMPLETE!",
                    subheadline = state.pattern.name,
                    stats = listOf(
                        TvMatchStatItem("Score", "${state.score}", ArcadeGold)
                    ),
                    accentColor = ArcadeAqua,
                    displayName = displayName
                )
            }
        } else null
    ) {
        ConstellationArenaCanvas(
            state = state,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
internal fun TvBroadcastSkyAlphabetContent(
    state: SkyAlphabetUiState,
    displayName: String
) {
    val targetChar = state.targetWord.getOrElse(state.letterProgressIndex) { 'A' }
    TvMiniGameBroadcastScaffold(
        backgroundColor = Color(0xFF0284C7),
        statusText = "SKY ALPHABET • TARGET '$targetChar' • SCORE ${state.score} • ${state.timeRemainingSec.toInt()}s",
        statusColor = ArcadeGold,
        tvIconColor = ArcadeAqua,
        pillAlpha = 0.78f,
        displayName = displayName,
        gameOverOverlay = if (state.phase == SkyAlphabetPhase.GAME_OVER) {
            {
                TvGameOverBroadcastOverlay(
                    gameTitle = "SKY ALPHABET",
                    headline = "WORD FLIGHT COMPLETE!",
                    subheadline = "Target: ${state.targetWord}",
                    stats = listOf(
                        TvMatchStatItem("Score", "${state.score}", ArcadeGold)
                    ),
                    accentColor = ArcadeGold,
                    displayName = displayName
                )
            }
        } else null
    ) {
        SkyAlphabetArenaCanvas(
            state = state,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
internal fun TvBroadcastPuddleHopperContent(
    state: PuddleHopperUiState,
    displayName: String
) {
    TvMiniGameBroadcastScaffold(
        backgroundColor = Color(0xFF0284C7),
        statusText = "PUDDLE HOPPER • SCORE ${state.score} • SPLASHES ${state.splashCount} • ${state.timeRemainingSec.toInt()}s",
        statusColor = ArcadeGold,
        tvIconColor = ArcadeMint,
        pillAlpha = 0.78f,
        displayName = displayName,
        gameOverOverlay = if (state.phase == PuddleHopperPhase.GAME_OVER) {
            {
                TvGameOverBroadcastOverlay(
                    gameTitle = "PUDDLE HOPPER",
                    headline = "SPLASH RUN COMPLETE!",
                    subheadline = "Final Score",
                    stats = listOf(
                        TvMatchStatItem("Score", "${state.score}", ArcadeGold),
                        TvMatchStatItem("Splashes", "${state.splashCount}", ArcadeMint)
                    ),
                    accentColor = ArcadeMint,
                    displayName = displayName
                )
            }
        } else null
    ) {
        PuddleHopperArenaCanvas(
            state = state,
            modifier = Modifier.fillMaxSize()
        )
    }
}
