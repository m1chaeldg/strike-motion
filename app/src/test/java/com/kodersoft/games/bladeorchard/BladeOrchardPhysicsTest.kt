package com.kodersoft.games.bladeorchard

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BladeOrchardPhysicsTest {

    @Test
    fun sweptSegmentCollision_detectsFastSwipeAcrossFruit_withoutTunneling() {
        // Fast horizontal swipe from x=0.10 to x=0.90 at y=0.50, fruit at (0.50, 0.50)
        val hit = BladeOrchardPhysics.segmentIntersectsCircle(
            x0 = 0.10f,
            y0 = 0.50f,
            x1 = 0.90f,
            y1 = 0.50f,
            cx = 0.50f,
            cy = 0.50f,
            radiusSh = 0.055f,
            aspectRatio = 16f / 9f
        )
        assertTrue("Swept segment should hit fruit in middle of fast swipe", hit)
    }

    @Test
    fun sweptSegmentCollision_missesFruitOutsideRadius() {
        val hit = BladeOrchardPhysics.segmentIntersectsCircle(
            x0 = 0.10f,
            y0 = 0.20f,
            x1 = 0.90f,
            y1 = 0.20f,
            cx = 0.50f,
            cy = 0.50f,
            radiusSh = 0.055f,
            aspectRatio = 16f / 9f
        )
        assertFalse("Swipe far above fruit should not register hit", hit)
    }

    @Test
    fun speedShPerSec_matchesThresholdCalculation() {
        // Moving 0.30 SH vertically in 0.20s = 1.5 SH/s (> 1.2 SH/s threshold)
        val speed = BladeOrchardPhysics.computeSpeedShPerSec(
            x0 = 0.5f,
            y0 = 0.2f,
            x1 = 0.5f,
            y1 = 0.5f,
            dtSec = 0.20f,
            aspectRatio = 16f / 9f
        )
        assertEquals(1.5f, speed, 0.01f)
        assertTrue(speed >= BladeOrchardPhysics.BLADE_ACTIVE_THRESHOLD_SH_PER_SEC)
    }

    @Test
    fun difficultyScaling_bombRatioAndVolleyCountScaleOverTime() {
        assertEquals(0f, BladeOrchardPhysics.bombRatioForMode(BladeOrchardGameMode.ZEN, 60f), 0.0001f)
        assertEquals(0.10f, BladeOrchardPhysics.bombRatioForMode(BladeOrchardGameMode.CLASSIC, 0f), 0.001f)
        assertEquals(0.25f, BladeOrchardPhysics.bombRatioForMode(BladeOrchardGameMode.CLASSIC, 120f), 0.001f)

        val earlyCount = BladeOrchardPhysics.volleyCountForElapsed(0f, isFrenzy = false, random = Random(42))
        val lateCount = BladeOrchardPhysics.volleyCountForElapsed(120f, isFrenzy = false, random = Random(42))
        assertTrue("Early volley should be 2..3", earlyCount in 2..3)
        assertTrue("Late volley should be 4..8", lateCount in 4..8)
    }

    @Test
    fun gestureProcessor_calibrationRequires3SecondsAndHighConfidence() {
        val processor = BladeOrchardGestureProcessor()
        val goodPose = PoseSnapshot(
            timestampMs = 0L,
            leftShoulder = JointPoint(0.4f, 0.3f, 0.9f),
            rightShoulder = JointPoint(0.6f, 0.3f, 0.9f),
            leftWrist = JointPoint(0.35f, 0.5f, 0.85f),
            rightWrist = JointPoint(0.65f, 0.5f, 0.85f)
        )
        val first = processor.updateCalibration(goodPose, null, requireTwoPlayers = false, nowMs = 1000L)
        assertFalse(first.completed)

        // Note: dt is clamped to 200ms per call (30 FPS simulation), so step at 100ms increments
        var mid = first
        var t = 1100L
        while (t <= 2500L) {
            mid = processor.updateCalibration(goodPose, null, requireTwoPlayers = false, nowMs = t)
            t += 100L
        }
        assertFalse(mid.completed)
        assertTrue(mid.progress > 0.4f)

        var result = mid
        while (t <= 4500L && !result.completed) {
            result = processor.updateCalibration(goodPose, null, requireTwoPlayers = false, nowMs = t)
            t += 100L
        }
        assertTrue("Calibration should complete after 3s of steady high-confidence framing", result.completed)
        assertEquals(1f, result.progress, 0.01f)
    }

    @Test
    fun gestureProcessor_dwellSelectionTriggersAfter1200ms() {
        val processor = BladeOrchardGestureProcessor()
        val target = DwellButtonTarget("rematch", left = 0.3f, top = 0.4f, right = 0.7f, bottom = 0.6f)
        val cursor = BladeCursor("P1_R", 1, x = 0.5f, y = 0.5f, prevX = 0.5f, prevY = 0.5f, speedShPerSec = 0.1f, isActiveBlade = false)

        val start = processor.updateDwellSelection(listOf(cursor), listOf(target), nowMs = 1000L)
        assertEquals("rematch", start.hoveredButtonId)
        assertEquals(0f, start.progress, 0.01f)

        val triggered = processor.updateDwellSelection(listOf(cursor), listOf(target), nowMs = 2250L)
        assertNotNull(triggered.triggeredButtonId)
        assertEquals("rematch", triggered.triggeredButtonId)
        assertEquals(1f, triggered.progress, 0.01f)
    }
}
