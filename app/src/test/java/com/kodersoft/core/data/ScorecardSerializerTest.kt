package com.kodersoft.core.data

import com.kodersoft.core.model.BodyCalibration
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.FrameScore
import com.kodersoft.core.model.Handedness
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ScorecardSerializerTest {

    @Test
    fun encodeDecodeFrames_roundTripsAllFrames() {
        val frames = listOf(
            FrameScore(frameNumber = 1, rolls = listOf(10), cumulativeScore = 20),
            FrameScore(frameNumber = 2, rolls = listOf(7, 3), cumulativeScore = null)
        )
        val encoded = ScorecardSerializer.encodeFrames(frames)
        val decoded = ScorecardSerializer.decodeFrames(encoded)

        assertEquals(2, decoded.size)
        assertEquals(listOf(10), decoded[0].rolls)
        assertEquals(20, decoded[0].cumulativeScore)
        assertEquals(listOf(7, 3), decoded[1].rolls)
        assertEquals(null, decoded[1].cumulativeScore)
    }

    @Test
    fun decodeFrames_blankOrInvalidJson_returnsEmptyList() {
        assertTrue(ScorecardSerializer.decodeFrames("").isEmpty())
        assertTrue(ScorecardSerializer.decodeFrames("not-json").isEmpty())
    }

    @Test
    fun encodeDecodeLoadout_roundTripsAndClampsIndices() {
        val loadout = BowlerLoadout(
            hatId = "hat_crown",
            costumeId = "costume_pro",
            eyewearId = "eye_visor",
            titleId = "title_legend",
            skinToneIndex = 3,
            hairColorIndex = 4
        )
        val decoded = ScorecardSerializer.decodeLoadout(ScorecardSerializer.encodeLoadout(loadout))
        assertEquals(loadout, decoded)
    }

    @Test
    fun encodeBodyCalibration_uncalibrated_returnsEmptyString() {
        assertEquals("", ScorecardSerializer.encodeBodyCalibration(BodyCalibration(isCalibrated = false)))
        assertFalse(ScorecardSerializer.decodeBodyCalibration("").isCalibrated)
    }

    @Test
    fun encodeDecodeBodyCalibration_calibrated_roundTrips() {
        val cal = BodyCalibration(
            isCalibrated = true,
            bodyHeightNorm = 0.72f,
            shoulderWidthNorm = 0.28f,
            standingHipYNorm = 0.55f,
            dominantHand = Handedness.LEFT,
            fullBodyCaptured = true
        )
        val decoded = ScorecardSerializer.decodeBodyCalibration(
            ScorecardSerializer.encodeBodyCalibration(cal)
        )
        assertTrue(decoded.isCalibrated)
        assertEquals(Handedness.LEFT, decoded.dominantHand)
        assertEquals(0.72f, decoded.bodyHeightNorm, 0.001f)
    }
}
