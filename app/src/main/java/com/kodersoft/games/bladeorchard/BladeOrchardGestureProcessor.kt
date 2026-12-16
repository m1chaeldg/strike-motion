package com.kodersoft.games.bladeorchard

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter

data class DwellButtonTarget(
    val id: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    fun contains(x: Float, y: Float): Boolean =
        x in left..right && y in top..bottom
}

data class CalibrationUpdate(
    val progress: Float,
    val completed: Boolean,
    val hint: String
)

data class DwellUpdate(
    val hoveredButtonId: String?,
    val progress: Float,
    val triggeredButtonId: String?
)

/**
 * Processes MediaPipe PoseSnapshots for Blade Orchard:
 * - 3-second calibration check requiring landmark confidence > 0.7
 * - One-Euro Filter smoothing on Wrists (15, 16) + Index Fingers (19, 20)
 * - Velocity calculation in SH/s (> 1.2 SH/s activates blade)
 * - 1.2s hands-free dwell-to-select over UI targets
 */
class BladeOrchardGestureProcessor {

    private class HandFilterState(
        val handId: String,
        val playerIndex: Int
    ) {
        val xFilter = OneEuroFilter(minCutoff = 1.6f, beta = 0.14f, dCutoff = 1.0f)
        val yFilter = OneEuroFilter(minCutoff = 1.6f, beta = 0.14f, dCutoff = 1.0f)
        var lastX: Float = 0.5f
        var lastY: Float = 0.5f
        var lastTimestampMs: Long = 0L
        val trail = ArrayDeque<BladeTrailPoint>()

        fun reset() {
            xFilter.reset()
            yFilter.reset()
            lastTimestampMs = 0L
            trail.clear()
        }
    }

    private val handStates = mapOf(
        "P1_L" to HandFilterState("P1_L", 1),
        "P1_R" to HandFilterState("P1_R", 1),
        "P2_L" to HandFilterState("P2_L", 2),
        "P2_R" to HandFilterState("P2_R", 2)
    )

    private var calibrationGoodAccumMs: Long = 0L
    private var lastCalibrationCheckMs: Long = 0L

    private var currentDwellId: String? = null
    private var dwellStartMs: Long = 0L
    private var dwellTriggeredId: String? = null

    fun resetAll() {
        handStates.values.forEach { it.reset() }
        resetCalibration()
        resetDwell()
    }

    fun resetCalibration() {
        calibrationGoodAccumMs = 0L
        lastCalibrationCheckMs = 0L
    }

    fun resetDwell() {
        currentDwellId = null
        dwellStartMs = 0L
        dwellTriggeredId = null
    }

    fun updateCalibration(
        p1Pose: PoseSnapshot?,
        p2Pose: PoseSnapshot?,
        requireTwoPlayers: Boolean,
        nowMs: Long
    ): CalibrationUpdate {
        val dtMs = if (lastCalibrationCheckMs == 0L) 0L else (nowMs - lastCalibrationCheckMs).coerceIn(0L, 200L)
        lastCalibrationCheckMs = nowMs

        if (p1Pose == null) {
            calibrationGoodAccumMs = (calibrationGoodAccumMs - dtMs * 2).coerceAtLeast(0L)
            return CalibrationUpdate(
                progress = (calibrationGoodAccumMs / CALIBRATION_DURATION_MS.toFloat()).coerceIn(0f, 1f),
                completed = false,
                hint = "Step into frame so the camera sees your shoulders & wrists"
            )
        }

        val p1Ready = hasConfidentUpperBody(p1Pose)
        val p2Ready = !requireTwoPlayers || (p2Pose != null && hasConfidentUpperBody(p2Pose))

        if (p1Ready && p2Ready) {
            calibrationGoodAccumMs = (calibrationGoodAccumMs + dtMs).coerceAtMost(CALIBRATION_DURATION_MS)
            val progress = (calibrationGoodAccumMs / CALIBRATION_DURATION_MS.toFloat()).coerceIn(0f, 1f)
            val remainingSec = ((CALIBRATION_DURATION_MS - calibrationGoodAccumMs) / 1000f).coerceAtLeast(0f)
            val hint = if (progress >= 1f) {
                "Dojo ready! Unsheathing blades..."
            } else {
                "Hold steady in frame • ${"%.1f".format(remainingSec)}s"
            }
            return CalibrationUpdate(
                progress = progress,
                completed = calibrationGoodAccumMs >= CALIBRATION_DURATION_MS,
                hint = hint
            )
        }

        calibrationGoodAccumMs = (calibrationGoodAccumMs - dtMs).coerceAtLeast(0L)
        val hint = when {
            !p1Ready -> "Raise both wrists slightly & keep confidence > 70%"
            requireTwoPlayers && p2Pose == null -> "Player 2: step into frame alongside Player 1"
            else -> "Player 2: keep shoulders & wrists clearly visible"
        }
        return CalibrationUpdate(
            progress = (calibrationGoodAccumMs / CALIBRATION_DURATION_MS.toFloat()).coerceIn(0f, 1f),
            completed = false,
            hint = hint
        )
    }

    private fun hasConfidentUpperBody(pose: PoseSnapshot): Boolean {
        val ls = pose.leftShoulder
        val rs = pose.rightShoulder
        val lw = pose.leftWrist
        val rw = pose.rightWrist
        val shouldersOk = (ls != null && ls.confidence > CONFIDENCE_THRESHOLD) &&
            (rs != null && rs.confidence > CONFIDENCE_THRESHOLD)
        val atLeastOneWristOk = (lw != null && lw.confidence > CONFIDENCE_THRESHOLD) ||
            (rw != null && rw.confidence > CONFIDENCE_THRESHOLD)
        return shouldersOk && atLeastOneWristOk
    }

    fun processPoses(
        p1Pose: PoseSnapshot?,
        p2Pose: PoseSnapshot?,
        twoPlayers: Boolean,
        aspectRatio: Float,
        nowMs: Long
    ): List<BladeCursor> {
        val activeCursors = mutableListOf<BladeCursor>()

        if (p1Pose != null) {
            processHand(
                state = handStates.getValue("P1_L"),
                wrist = p1Pose.leftWrist,
                index = p1Pose.leftIndex,
                aspectRatio = aspectRatio,
                nowMs = nowMs
            )?.let { activeCursors.add(it) }

            processHand(
                state = handStates.getValue("P1_R"),
                wrist = p1Pose.rightWrist,
                index = p1Pose.rightIndex,
                aspectRatio = aspectRatio,
                nowMs = nowMs
            )?.let { activeCursors.add(it) }
        } else {
            handStates.getValue("P1_L").reset()
            handStates.getValue("P1_R").reset()
        }

        if (twoPlayers && p2Pose != null) {
            processHand(
                state = handStates.getValue("P2_L"),
                wrist = p2Pose.leftWrist,
                index = p2Pose.leftIndex,
                aspectRatio = aspectRatio,
                nowMs = nowMs
            )?.let { activeCursors.add(it) }

            processHand(
                state = handStates.getValue("P2_R"),
                wrist = p2Pose.rightWrist,
                index = p2Pose.rightIndex,
                aspectRatio = aspectRatio,
                nowMs = nowMs
            )?.let { activeCursors.add(it) }
        } else {
            handStates.getValue("P2_L").reset()
            handStates.getValue("P2_R").reset()
        }

        return activeCursors
    }

    private fun processHand(
        state: HandFilterState,
        wrist: JointPoint?,
        index: JointPoint?,
        aspectRatio: Float,
        nowMs: Long
    ): BladeCursor? {
        val validWrist = wrist?.takeIf { it.confidence >= 0.35f }
        val validIndex = index?.takeIf { it.confidence >= 0.40f }
        if (validWrist == null && validIndex == null) {
            state.reset()
            return null
        }

        // Blend Wrist (15/16) and Index Finger (19/20) for responsive blade tip
        val rawX: Float
        val rawY: Float
        if (validWrist != null && validIndex != null) {
            rawX = (validWrist.x * 0.40f + validIndex.x * 0.60f).coerceIn(0f, 1f)
            rawY = (validWrist.y * 0.40f + validIndex.y * 0.60f).coerceIn(0f, 1f)
        } else {
            val pt = validIndex ?: validWrist!!
            rawX = pt.x.coerceIn(0f, 1f)
            rawY = pt.y.coerceIn(0f, 1f)
        }

        val filteredX = state.xFilter.filter(rawX, nowMs).coerceIn(0f, 1f)
        val filteredY = state.yFilter.filter(rawY, nowMs).coerceIn(0f, 1f)

        val prevX: Float
        val prevY: Float
        val speedSh: Float
        if (state.lastTimestampMs == 0L) {
            prevX = filteredX
            prevY = filteredY
            speedSh = 0f
        } else {
            val dtSec = ((nowMs - state.lastTimestampMs).coerceAtLeast(1L)) / 1000f
            prevX = state.lastX
            prevY = state.lastY
            speedSh = BladeOrchardPhysics.computeSpeedShPerSec(
                x0 = prevX,
                y0 = prevY,
                x1 = filteredX,
                y1 = filteredY,
                dtSec = dtSec,
                aspectRatio = aspectRatio
            )
        }

        state.lastX = filteredX
        state.lastY = filteredY
        state.lastTimestampMs = nowMs

        val isActive = speedSh >= BladeOrchardPhysics.BLADE_ACTIVE_THRESHOLD_SH_PER_SEC
        state.trail.addLast(
            BladeTrailPoint(
                x = filteredX,
                y = filteredY,
                timestampMs = nowMs,
                speedShPerSec = speedSh
            )
        )
        while (state.trail.isNotEmpty() && nowMs - state.trail.first().timestampMs > TRAIL_LIFETIME_MS) {
            state.trail.removeFirst()
        }

        return BladeCursor(
            handId = state.handId,
            playerIndex = state.playerIndex,
            x = filteredX,
            y = filteredY,
            prevX = prevX,
            prevY = prevY,
            speedShPerSec = speedSh,
            isActiveBlade = isActive,
            trail = state.trail.toList()
        )
    }

    fun updateDwellSelection(
        cursors: List<BladeCursor>,
        targets: List<DwellButtonTarget>,
        nowMs: Long
    ): DwellUpdate {
        if (targets.isEmpty() || cursors.isEmpty()) {
            resetDwell()
            return DwellUpdate(null, 0f, null)
        }

        var matchedId: String? = null
        for (cursor in cursors) {
            val hit = targets.firstOrNull { it.contains(cursor.x, cursor.y) }
            if (hit != null) {
                matchedId = hit.id
                break
            }
        }

        if (matchedId == null) {
            resetDwell()
            return DwellUpdate(null, 0f, null)
        }

        if (matchedId != currentDwellId) {
            currentDwellId = matchedId
            dwellStartMs = nowMs
            dwellTriggeredId = null
            return DwellUpdate(matchedId, 0f, null)
        }

        val heldMs = (nowMs - dwellStartMs).coerceAtLeast(0L)
        val progress = (heldMs / DWELL_SELECT_MS.toFloat()).coerceIn(0f, 1f)
        val triggered = if (heldMs >= DWELL_SELECT_MS && dwellTriggeredId != matchedId) {
            dwellTriggeredId = matchedId
            matchedId
        } else null

        return DwellUpdate(
            hoveredButtonId = matchedId,
            progress = progress,
            triggeredButtonId = triggered
        )
    }

    companion object {
        const val CALIBRATION_DURATION_MS = 3000L
        const val DWELL_SELECT_MS = 1200L
        const val CONFIDENCE_THRESHOLD = 0.70f
        const val TRAIL_LIFETIME_MS = 220L
    }
}
