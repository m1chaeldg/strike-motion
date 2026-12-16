package com.kodersoft.games.bonkburrow

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter

data class BonkCalibrationResult(
    val completed: Boolean,
    val progress: Float,
    val hint: String
)

data class BonkDwellTarget(
    val id: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

data class BonkDwellResult(
    val hoveredTargetId: String? = null,
    val progress: Float = 0f,
    val confirmedTargetId: String? = null
)

class BonkBurrowGestureProcessor {

    companion object {
        const val CALIBRATION_CONFIDENCE_THRESHOLD = 0.7f
        const val CALIBRATION_DURATION_MS = 3000L
        const val DWELL_DURATION_MS = 1200L
        const val TRACKING_CONFIDENCE_THRESHOLD = 0.35f
    }

    private class PlayerFilters {
        val lwX = OneEuroFilter(minCutoff = 1.6f, beta = 0.14f)
        val lwY = OneEuroFilter(minCutoff = 1.6f, beta = 0.14f)
        val rwX = OneEuroFilter(minCutoff = 1.6f, beta = 0.14f)
        val rwY = OneEuroFilter(minCutoff = 1.6f, beta = 0.14f)

        fun reset() {
            lwX.reset(); lwY.reset(); rwX.reset(); rwY.reset()
        }
    }

    private val p1Filters = PlayerFilters()
    private val p2Filters = PlayerFilters()

    private var calibrationAccumMs: Long = 0L
    private var lastCalibTimestampMs: Long = 0L

    private var dwellTargetId: String? = null
    private var dwellStartMs: Long = 0L

    fun resetAll() {
        p1Filters.reset()
        p2Filters.reset()
        resetCalibration()
        resetDwell()
    }

    fun resetCalibration() {
        calibrationAccumMs = 0L
        lastCalibTimestampMs = 0L
    }

    fun resetDwell() {
        dwellTargetId = null
        dwellStartMs = 0L
    }

    fun updateCalibration(
        p1Pose: PoseSnapshot?,
        p2Pose: PoseSnapshot?,
        requireTwoPlayers: Boolean,
        nowMs: Long
    ): BonkCalibrationResult {
        val p1Ok = hasCalibratedWrists(p1Pose)
        val p2Ok = !requireTwoPlayers || hasCalibratedWrists(p2Pose)

        if (!p1Ok || !p2Ok) {
            lastCalibTimestampMs = nowMs
            calibrationAccumMs = (calibrationAccumMs - 150L).coerceAtLeast(0L)
            val hint = when {
                p1Pose == null -> "Step into camera view (2–3 m back)"
                !p1Ok -> "Hold both wrists clearly in frame"
                else -> "Player 2: step into frame with both hands visible"
            }
            return BonkCalibrationResult(
                completed = false,
                progress = (calibrationAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f),
                hint = hint
            )
        }

        val dt = if (lastCalibTimestampMs == 0L) 33L else (nowMs - lastCalibTimestampMs).coerceIn(0L, 200L)
        lastCalibTimestampMs = nowMs
        calibrationAccumMs = (calibrationAccumMs + dt).coerceAtMost(CALIBRATION_DURATION_MS)
        val progress = (calibrationAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
        return BonkCalibrationResult(
            completed = calibrationAccumMs >= CALIBRATION_DURATION_MS,
            progress = progress,
            hint = if (progress >= 1f) "Mallets locked! Get ready!" else "Hold steady… ${(progress * 100).toInt()}%"
        )
    }

    private fun hasCalibratedWrists(pose: PoseSnapshot?): Boolean {
        if (pose == null) return false
        val lw = pose.leftWrist?.takeIf { it.confidence > CALIBRATION_CONFIDENCE_THRESHOLD }
        val rw = pose.rightWrist?.takeIf { it.confidence > CALIBRATION_CONFIDENCE_THRESHOLD }
        return lw != null && rw != null
    }

    fun extractMallets(
        p1Pose: PoseSnapshot?,
        p2Pose: PoseSnapshot?,
        isCompetitive2P: Boolean,
        nowMs: Long
    ): List<MalletCursor> {
        val out = mutableListOf<MalletCursor>()
        if (p1Pose != null) {
            addPlayerMallets(p1Pose, ownerSlot = 0, filters = p1Filters, isCompetitive2P = isCompetitive2P, nowMs = nowMs, out = out)
        }
        if (isCompetitive2P && p2Pose != null) {
            addPlayerMallets(p2Pose, ownerSlot = 1, filters = p2Filters, isCompetitive2P = true, nowMs = nowMs, out = out)
        }
        return out
    }

    private fun addPlayerMallets(
        pose: PoseSnapshot,
        ownerSlot: Int,
        filters: PlayerFilters,
        isCompetitive2P: Boolean,
        nowMs: Long,
        out: MutableList<MalletCursor>
    ) {
        val ts = pose.timestampMs.takeIf { it > 0L } ?: nowMs
        val lw = pose.leftWrist?.takeIf { it.confidence >= TRACKING_CONFIDENCE_THRESHOLD }
        val rw = pose.rightWrist?.takeIf { it.confidence >= TRACKING_CONFIDENCE_THRESHOLD }

        fun mapX(rawX: Float): Float {
            return if (!isCompetitive2P) rawX.coerceIn(0.03f, 0.97f)
            else if (ownerSlot == 0) (rawX * 0.48f + 0.02f).coerceIn(0.02f, 0.48f)
            else (rawX * 0.48f + 0.50f).coerceIn(0.52f, 0.98f)
        }

        if (lw != null) {
            val fx = filters.lwX.filter(mapX(lw.x), ts)
            val fy = filters.lwY.filter(lw.y.coerceIn(0.05f, 0.95f), ts)
            out.add(
                MalletCursor(
                    id = "p${ownerSlot}_L",
                    ownerSlot = ownerSlot,
                    x = fx,
                    y = fy,
                    radiusSh = BonkBurrowPhysics.MALLET_RADIUS_SH,
                    active = true
                )
            )
        }
        if (rw != null) {
            val fx = filters.rwX.filter(mapX(rw.x), ts)
            val fy = filters.rwY.filter(rw.y.coerceIn(0.05f, 0.95f), ts)
            out.add(
                MalletCursor(
                    id = "p${ownerSlot}_R",
                    ownerSlot = ownerSlot,
                    x = fx,
                    y = fy,
                    radiusSh = BonkBurrowPhysics.MALLET_RADIUS_SH,
                    active = true
                )
            )
        }
    }

    fun updateDwell(
        mallets: List<MalletCursor>,
        targets: List<BonkDwellTarget>,
        nowMs: Long
    ): BonkDwellResult {
        if (targets.isEmpty() || mallets.isEmpty()) {
            resetDwell()
            return BonkDwellResult()
        }

        val hitTarget = targets.firstOrNull { t ->
            mallets.any { m ->
                m.x in t.left..t.right && m.y in t.top..t.bottom
            }
        }

        if (hitTarget == null) {
            resetDwell()
            return BonkDwellResult()
        }

        if (dwellTargetId != hitTarget.id) {
            dwellTargetId = hitTarget.id
            dwellStartMs = nowMs
            return BonkDwellResult(hoveredTargetId = hitTarget.id, progress = 0f)
        }

        val elapsed = (nowMs - dwellStartMs).coerceAtLeast(0L)
        val progress = (elapsed.toFloat() / DWELL_DURATION_MS).coerceIn(0f, 1f)
        val confirmed = if (elapsed >= DWELL_DURATION_MS) {
            resetDwell()
            hitTarget.id
        } else null

        return BonkDwellResult(
            hoveredTargetId = hitTarget.id,
            progress = progress,
            confirmedTargetId = confirmed
        )
    }
}
