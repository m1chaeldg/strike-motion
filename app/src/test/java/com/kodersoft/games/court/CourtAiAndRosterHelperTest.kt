package com.kodersoft.games.court

import com.kodersoft.core.model.BowlerLoadout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CourtAiAndRosterHelperTest {

    @Test
    fun buildRoster_singles_createsPlayerAndOpponent() {
        val cfg = CourtSetupConfig(playMode = CourtPlayMode.SINGLES_VS_AI, player1Name = "Alice")
        val roster = CourtAiAndRosterHelper.buildRoster(cfg, BowlerLoadout())

        assertEquals(2, roster.size)
        assertEquals("Alice", roster[0].name)
        assertEquals(CourtTeam.PLAYER, roster[0].team)
        assertTrue(roster[0].isHuman)
        assertEquals(CourtTeam.OPPONENT, roster[1].team)
    }

    @Test
    fun buildRoster_doubles_createsFourPlayers() {
        val cfg = CourtSetupConfig(playMode = CourtPlayMode.DOUBLES_COOP, player1Name = "A", player2Name = "B")
        val roster = CourtAiAndRosterHelper.buildRoster(cfg, BowlerLoadout())

        assertEquals(4, roster.size)
        assertEquals(2, roster.count { it.team == CourtTeam.PLAYER })
        assertEquals(2, roster.count { it.team == CourtTeam.OPPONENT })
    }

    @Test
    fun pickEligibleAiHitter_picksClosestAiOnReceivingTeam() {
        val roster = CourtAiAndRosterHelper.buildRoster(
            CourtSetupConfig(playMode = CourtPlayMode.DOUBLES_COOP),
            BowlerLoadout()
        )
        val proj = ProjectileState(
            x = 0.35f,
            y = 1.2f,
            z = 0.78f,
            isInFlight = true,
            lastHitterTeam = CourtTeam.PLAYER
        )
        val hitter = CourtAiAndRosterHelper.pickEligibleAiHitter(roster, proj, isDoubles = true)
        assertNotNull(hitter)
        assertEquals(CourtTeam.OPPONENT, hitter!!.team)
        assertEquals("Rival B", hitter.name)
    }
}
