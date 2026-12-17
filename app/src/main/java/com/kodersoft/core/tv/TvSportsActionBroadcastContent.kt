package com.kodersoft.core.tv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.games.courtkings.CourtKingsArenaCanvas
import com.kodersoft.games.courtkings.CourtKingsPhase
import com.kodersoft.games.courtkings.CourtKingsUiState
import com.kodersoft.games.courtswing.CourtSwingArenaCanvas
import com.kodersoft.games.courtswing.CourtSwingPhase
import com.kodersoft.games.courtswing.CourtSwingUiState
import com.kodersoft.games.gridironrush.GridironRushArenaCanvas
import com.kodersoft.games.gridironrush.GridironPhase
import com.kodersoft.games.gridironrush.GridironRushUiState
import com.kodersoft.games.kartwheelers.KartWheelersArenaCanvas
import com.kodersoft.games.kartwheelers.KartWheelersPhase
import com.kodersoft.games.kartwheelers.KartWheelersUiState
import com.kodersoft.games.rooftoprunner.RooftopPhase
import com.kodersoft.games.rooftoprunner.RooftopRunnerArenaCanvas
import com.kodersoft.games.rooftoprunner.RooftopRunnerUiState
import com.kodersoft.games.neongrind.NeonGrindArenaCanvas
import com.kodersoft.games.neongrind.NeonGrindPhase
import com.kodersoft.games.neongrind.NeonGrindUiState
import com.kodersoft.games.slapshotblitz.SlapshotBlitzArenaCanvas
import com.kodersoft.games.slapshotblitz.SlapshotBlitzPhase
import com.kodersoft.games.slapshotblitz.SlapshotBlitzUiState
import com.kodersoft.games.wingsuitdrop.WingsuitDropArenaCanvas
import com.kodersoft.games.wingsuitdrop.WingsuitDropPhase
import com.kodersoft.games.wingsuitdrop.WingsuitDropUiState
import com.kodersoft.games.stuntshotarena.StuntShotArenaCanvas
import com.kodersoft.games.stuntshotarena.StuntShotPhase
import com.kodersoft.games.turbosprint.TurboSprintArenaCanvas
import com.kodersoft.games.turbosprint.TurboSprintPhase
import com.kodersoft.games.turbosprint.TurboSprintUiState
import com.kodersoft.games.stuntshotarena.StuntShotUiState

@Composable
internal fun TvBroadcastSlapshotBlitzContent(
    state: SlapshotBlitzUiState,
    displayName: String
) {
    val winner = if (state.setup.mode.isTwoPlayer) {
        when {
            state.p1Score > state.p2Score -> "P1 WINS THE SHOOTOUT!"
            state.p2Score > state.p1Score -> "P2 WINS THE SHOOTOUT!"
            else -> "TIE GAME!"
        }
    } else {
        "FINAL SCORE: ${state.p1Score}"
    }
    TvArcadeBroadcastShell(
        title = "SLAPSHOT BLITZ",
        subtitle = "${state.setup.mode.label} • $displayName",
        accentColor = ArcadeAqua,
        gameOverOverlay = if (state.phase == SlapshotBlitzPhase.GAME_OVER) {
            {
                TvGameOverBroadcastOverlay(
                    headline = "FINAL HORN",
                    winnerText = winner,
                    scoreLine = "P1 ${state.p1Score}  •  Goals ${state.p1Goals}  •  Best ${state.bestScore}",
                    accentColor = ArcadeGold
                )
            }
        } else {
            null
        },
        hudBar = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        if (state.setup.mode.isTwoPlayer) {
                            "P1 ${state.p1Score}  |  P2 ${state.p2Score}"
                        } else {
                            "SCORE ${state.p1Score} • GOALS ${state.p1Goals}"
                        },
                        color = ArcadeGold,
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp
                    )
                    Text(
                        "Wave ${state.wave} • ${state.lastShotMph} MPH",
                        color = Color.White,
                        fontSize = 14.sp
                    )
                }
                Text(
                    "${state.timeRemainingSec.toInt()}s",
                    color = ArcadeAqua,
                    fontWeight = FontWeight.Black,
                    fontSize = 28.sp
                )
            }
        }
    ) {
        SlapshotBlitzArenaCanvas(state = state, modifier = Modifier.fillMaxSize())
    }
}

@Composable
internal fun TvBroadcastCourtSwingContent(
    state: CourtSwingUiState,
    displayName: String
) {
    TvArcadeBroadcastShell(
        title = "COURT SWING",
        subtitle = "${state.setup.mode.label} • $displayName",
        accentColor = ArcadeMint,
        gameOverOverlay = if (state.phase == CourtSwingPhase.GAME_OVER) {
            {
                TvGameOverBroadcastOverlay(
                    headline = "MATCH COMPLETE",
                    winnerText = if (state.p1Games >= state.p2Games) "P1 WINS THE MATCH!" else "P2 WINS THE MATCH!",
                    scoreLine = "Games ${state.p1Games}-${state.p2Games} • Best Rally ${state.bestRally}",
                    accentColor = ArcadeGold
                )
            }
        } else {
            null
        },
        hudBar = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "P1 ${state.tennisScoreLabel(state.p1Points)} (${state.p1Games})  |  P2 ${state.tennisScoreLabel(state.p2Points)} (${state.p2Games})",
                    color = ArcadeGold,
                    fontWeight = FontWeight.Black,
                    fontSize = 20.sp
                )
                Text("Rally ${state.rallyCount}", color = ArcadeMint, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        }
    ) {
        CourtSwingArenaCanvas(state = state, modifier = Modifier.fillMaxSize())
    }
}

@Composable
internal fun TvBroadcastStuntShotContent(
    state: StuntShotUiState,
    displayName: String
) {
    TvArcadeBroadcastShell(
        title = "STUNT SHOT ARENA",
        subtitle = "${state.setup.mode.label} • $displayName",
        accentColor = ArcadeGold,
        gameOverOverlay = if (state.phase == StuntShotPhase.GAME_OVER) {
            {
                TvGameOverBroadcastOverlay(
                    headline = "ARENA COMPLETE",
                    winnerText = "FINAL SCORE: ${state.p1Score}",
                    scoreLine = "Stage ${state.stageNumber} • Best ${state.bestScore}",
                    accentColor = ArcadeGold
                )
            }
        } else {
            null
        },
        hudBar = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("SCORE ${state.p1Score}", color = ArcadeGold, fontWeight = FontWeight.Black, fontSize = 22.sp)
                Text("Stage ${state.stageNumber} • Shots ${state.shotsRemaining}", color = Color.White, fontSize = 16.sp)
            }
        }
    ) {
        StuntShotArenaCanvas(state = state, modifier = Modifier.fillMaxSize())
    }
}

@Composable
internal fun TvBroadcastCourtKingsContent(
    state: CourtKingsUiState,
    displayName: String
) {
    TvArcadeBroadcastShell(
        title = "COURT KINGS 1V1",
        subtitle = "${state.setup.mode.label} • $displayName",
        accentColor = ArcadeGold,
        gameOverOverlay = if (state.phase == CourtKingsPhase.GAME_OVER) {
            {
                TvGameOverBroadcastOverlay(
                    headline = "FINAL BUZZER",
                    winnerText = if (state.p1Score >= state.p2Score) "P1 RULES THE COURT!" else "P2 RULES THE COURT!",
                    scoreLine = "P1 ${state.p1Score} - P2 ${state.p2Score}",
                    accentColor = ArcadeGold
                )
            }
        } else {
            null
        },
        hudBar = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("P1 ${state.p1Score}  |  P2 ${state.p2Score}", color = ArcadeGold, fontWeight = FontWeight.Black, fontSize = 22.sp)
                Text("Shot Clock ${state.shotClockSec.toInt()}s", color = Color.White, fontSize = 18.sp)
            }
        }
    ) {
        CourtKingsArenaCanvas(state = state, modifier = Modifier.fillMaxSize())
    }
}

@Composable
internal fun TvBroadcastGridironRushContent(
    state: GridironRushUiState,
    displayName: String
) {
    TvArcadeBroadcastShell(
        title = "GRIDIRON RUSH",
        subtitle = "${state.setup.mode.label} • $displayName",
        accentColor = ArcadeMint,
        gameOverOverlay = if (state.phase == GridironPhase.GAME_OVER) {
            {
                TvGameOverBroadcastOverlay(
                    headline = "GAME OVER",
                    winnerText = "SCORE: ${state.score}",
                    scoreLine = "Touchdowns ${state.touchdowns} • Best ${state.bestScore}",
                    accentColor = ArcadeGold
                )
            }
        } else {
            null
        },
        hudBar = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("SCORE ${state.score} • TDs ${state.touchdowns}", color = ArcadeGold, fontWeight = FontWeight.Black, fontSize = 22.sp)
                Text("${state.down} & ${state.yardsToGo} • ${state.ballOnYard} yd", color = Color.White, fontSize = 18.sp)
            }
        }
    ) {
        GridironRushArenaCanvas(state = state, modifier = Modifier.fillMaxSize())
    }
}

@Composable
internal fun TvBroadcastNeonGrindContent(
    state: NeonGrindUiState,
    displayName: String
) {
    TvArcadeBroadcastShell(
        title = "NEON GRIND",
        subtitle = "${state.setup.mode.label} • $displayName",
        accentColor = ArcadeAqua,
        gameOverOverlay = if (state.phase == NeonGrindPhase.GAME_OVER) {
            {
                TvGameOverBroadcastOverlay(
                    headline = "RUN COMPLETE",
                    winnerText = "SCORE: ${state.p1Score}",
                    scoreLine = "Paint ${state.paintCoveragePct}% • Best ${state.bestScore}",
                    accentColor = ArcadeGold
                )
            }
        } else {
            null
        },
        hudBar = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("SCORE ${state.p1Score} • Paint ${state.paintCoveragePct}%", color = ArcadeGold, fontWeight = FontWeight.Black, fontSize = 22.sp)
                Text("${state.timeRemainingSec.toInt()}s", color = ArcadeAqua, fontWeight = FontWeight.Black, fontSize = 24.sp)
            }
        }
    ) {
        NeonGrindArenaCanvas(state = state, modifier = Modifier.fillMaxSize())
    }
}

@Composable
internal fun TvBroadcastWingsuitDropContent(
    state: WingsuitDropUiState,
    displayName: String
) {
    TvArcadeBroadcastShell(
        title = "WINGSUIT DROP",
        subtitle = "${state.setup.mode.label} • $displayName",
        accentColor = ArcadeGold,
        gameOverOverlay = if (state.phase == WingsuitDropPhase.GAME_OVER) {
            {
                TvGameOverBroadcastOverlay(
                    headline = "TOUCHDOWN",
                    winnerText = "SCORE: ${state.p1Score}",
                    scoreLine = "Best ${state.bestScore}",
                    accentColor = ArcadeGold
                )
            }
        } else {
            null
        },
        hudBar = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("SCORE ${state.p1Score} • ${state.speedMph} MPH", color = ArcadeGold, fontWeight = FontWeight.Black, fontSize = 22.sp)
                Text("${state.altitudeMeters.toInt()}m", color = Color.White, fontSize = 20.sp)
            }
        }
    ) {
        WingsuitDropArenaCanvas(state = state, modifier = Modifier.fillMaxSize())
    }
}

@Composable
internal fun TvBroadcastKartWheelersContent(
    state: KartWheelersUiState,
    displayName: String
) {
    TvArcadeBroadcastShell(
        title = "KART WHEELERS",
        subtitle = "${state.setup.mode.label} • $displayName",
        accentColor = ArcadeGold,
        gameOverOverlay = if (state.phase == KartWheelersPhase.GAME_OVER) {
            {
                TvGameOverBroadcastOverlay(
                    headline = "CHECKERED FLAG",
                    winnerText = "FINISHED #${state.position}",
                    scoreLine = "Score ${state.p1Score} • Best ${state.bestScore}",
                    accentColor = ArcadeGold
                )
            }
        } else {
            null
        },
        hudBar = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("POS #${state.position} • LAP ${state.lap}/${state.maxLaps}", color = ArcadeGold, fontWeight = FontWeight.Black, fontSize = 22.sp)
                Text("${state.speedKmh} KM/H", color = Color.White, fontSize = 20.sp)
            }
        }
    ) {
        KartWheelersArenaCanvas(state = state, modifier = Modifier.fillMaxSize())
    }
}

@Composable
internal fun TvBroadcastRooftopRunnerContent(
    state: RooftopRunnerUiState,
    displayName: String
) {
    TvArcadeBroadcastShell(
        title = "ROOFTOP RUNNER",
        subtitle = "${state.setup.mode.label} • $displayName",
        accentColor = ArcadeMint,
        gameOverOverlay = if (state.phase == RooftopPhase.GAME_OVER) {
            {
                TvGameOverBroadcastOverlay(
                    headline = "RUN ENDED",
                    winnerText = "SCORE: ${state.score}",
                    scoreLine = "${state.distanceMeters}m • Best ${state.bestScore}",
                    accentColor = ArcadeGold
                )
            }
        } else {
            null
        },
        hudBar = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("SCORE ${state.score} • ${state.distanceMeters}m", color = ArcadeGold, fontWeight = FontWeight.Black, fontSize = 22.sp)
                Text("Lives ${state.lives} • Tokens ${state.tokens}", color = Color.White, fontSize = 18.sp)
            }
        }
    ) {
        RooftopRunnerArenaCanvas(state = state, modifier = Modifier.fillMaxSize())
    }
}

@Composable
internal fun TvBroadcastTurboSprintContent(
    state: TurboSprintUiState,
    displayName: String
) {
    TvArcadeBroadcastShell(
        title = "TURBO SPRINT",
        subtitle = "${state.setup.mode.label} • $displayName",
        accentColor = ArcadeGold,
        gameOverOverlay = if (state.phase == TurboSprintPhase.GAME_OVER) {
            {
                TvGameOverBroadcastOverlay(
                    headline = "FINISH LINE",
                    winnerText = "SCORE: ${state.p1Score}",
                    scoreLine = "${state.distanceMeters}m • Rings ${state.rings} • Best ${state.bestScore}",
                    accentColor = ArcadeGold
                )
            }
        } else {
            null
        },
        hudBar = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("POS #${state.placement} • ${state.distanceMeters}m", color = ArcadeGold, fontWeight = FontWeight.Black, fontSize = 22.sp)
                Text("Rings ${state.rings}", color = Color.White, fontSize = 18.sp)
            }
        }
    ) {
        TurboSprintArenaCanvas(state = state, modifier = Modifier.fillMaxSize())
    }
}
