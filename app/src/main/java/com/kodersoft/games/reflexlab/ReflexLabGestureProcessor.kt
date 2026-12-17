package com.kodersoft.games.reflexlab

import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter

data class ReflexCalibrationResult(val completed: Boolean, val progress: Float, val hint: String)

class ReflexLabGestureProcessor {
    companion object {
        const val CALIBRATION_CONFIDENCE = 0.7f
        const val CALIBRATION_DURATION_MS = 3000L
    }

    private val lwX = OneEuroFilter(1.6f, 0.14f)
    private val lwY = OneEuroFilter(1.6f, 0.14f)
    private val rwX = OneEuroFilter(1.6f, 0.14f)
    private val rwY = OneEuroFilter(1.6f, 0.14f)
    private val hipX = OneEuroFilter(1.4f, 0.10f)
    private val hipY = OneEuroFilter(1.4f, 0.10f)
    private val headY = OneEuroFilter(1.4f, 0.10f)

    private var calibAccumMs = 0L
    private var lastCalibMs = 0L

    fun resetAll() {
        lwX.reset(); lwY.reset(); rwX.reset(); rwY.reset()
        hipX.reset(); hipY.reset(); headY.reset()
        calibAccumMs = 0L; lastCalibMs = 0L
    }

    fun updateCalibration(pose: PoseSnapshot?, nowMs: Long): ReflexCalibrationResult {
        val ok = pose != null &&
            (pose.leftWrist?.confidence ?: 0f) > CALIBRATION_CONFIDENCE &&
            (pose.rightWrist?.confidence ?: 0f) > CALIBRATION_CONFIDENCE &&
            (pose.nose?.confidence ?: 0f) > CALIBRATION_CONFIDENCE
        if (!ok) {
            lastCalibMs = nowMs
            calibAccumMs = (calibAccumMs - 150L).coerceAtLeast(0L)
            return ReflexCalibrationResult(
                false,
                (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f),
                if (pose == null) "Step into camera view" else "Keep head & both wrists clearly visible"
            )
        }
        val dt = if (lastCalibMs == 0L) 33L else (nowMs - lastCalibMs).coerceIn(0L, 200L)
        lastCalibMs = nowMs
        calibAccumMs = (calibAccumMs + dt).coerceAtMost(CALIBRATION_DURATION_MS)
        val prog = (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
        return ReflexCalibrationResult(calibAccumMs >= CALIBRATION_DURATION_MS, prog, "Hold steady… ${(prog * 100).toInt()}%")
    }

    data class ExtractedBody(
        val wrists: List<Pair<Float, Float>>,
        val hipMid: Pair<Float, Float>?,
        val headPos: Pair<Float, Float>?
    )

    fun extractBody(pose: PoseSnapshot?, nowMs: Long): ExtractedBody {
        if (pose == null) return ExtractedBody(emptyList(), null, null)
        val ts = pose.timestampMs.takeIf { it > 0L } ?: nowMs
        val wrists = buildList {
            pose.leftWrist?.takeIf { it.confidence > 0.35f }?.let {
                add(lwX.filter(it.x, ts).coerceIn(0.03f, 0.97f) to lwY.filter(it.y, ts).coerceIn(0.05f, 0.95f))
            }
            pose.rightWrist?.takeIf { it.confidence > 0.35f }?.let {
                add(rwX.filter(it.x, ts).coerceIn(0.03f, 0.97f) to rwY.filter(it.y, ts).coerceIn(0.05f, 0.95f))
            }
        }
        val lh = pose.leftHip?.takeIf { it.confidence > 0.3f }
        val rh = pose.rightHip?.takeIf { it.confidence > 0.3f }
        val hipMid = if (lh != null && rh != null) {
            hipX.filter((lh.x + rh.x) * 0.5f, ts) to hipY.filter((lh.y + rh.y) * 0.5f, ts)
        } else null
        val head = pose.nose?.takeIf { it.confidence > 0.3f }?.let {
            it.x to headY.filter(it.y, ts)
        }
        return ExtractedBody(wrists, hipMid, head)
    }
}
