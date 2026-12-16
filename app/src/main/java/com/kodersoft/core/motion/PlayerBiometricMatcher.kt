package com.kodersoft.core.motion

import com.kodersoft.core.model.BodyCalibration
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.PlayerIdentityStatus
import com.kodersoft.core.model.PlayerMatchState
import com.kodersoft.core.model.PoseSnapshot
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

data class BiometricSample(
    val timestampMs: Long,
    val centerX: Float,
    val shoulderY: Float,
    val bodyHeightNorm: Float,
    val shoulderWidthNorm: Float,
    val standingHipYNorm: Float,
    val fullBodyCaptured: Boolean,
    val shoulderToTorsoRatio: Float,
    val hipToShoulderRatio: Float,
    val armToTorsoRatio: Float,
    val torsoToLegRatio: Float,
    val headToShoulderRatio: Float,
    val torsoColorRgb: Int?
)

data class IdentityEvaluation(
    val status: PlayerIdentityStatus,
    val confidence: Float,
    val recognizedPlayerName: String? = null,
    val isWrongPlayerBlocked: Boolean = false,
    val sample: BiometricSample? = null
)

data class SavedProfileCandidate(
    val slotIndex: Int,
    val name: String,
    val calibration: BodyCalibration
)

data class LobbyCheckedInPlayer(
    val slotNumber: Int,
    val name: String,
    val matchedProfileSlot: Int? = null,
    val calibration: BodyCalibration = BodyCalibration()
)

sealed class LobbyCheckInOutcome {
    data class CheckedIn(
        val player: LobbyCheckedInPlayer,
        val matchedSavedProfile: Boolean
    ) : LobbyCheckInOutcome()

    data class AlreadyCheckedIn(val existingName: String) : LobbyCheckInOutcome()
    data object LobbyFull : LobbyCheckInOutcome()
}

object PlayerBiometricMatcher {

    fun resolveLobbyCheckIn(
        pose: PoseSnapshot?,
        savedCandidates: List<SavedProfileCandidate>,
        alreadyCheckedIn: List<LobbyCheckedInPlayer>,
        maxPlayers: Int,
        nowMs: Long = System.currentTimeMillis()
    ): LobbyCheckInOutcome {
        if (alreadyCheckedIn.size >= maxPlayers) {
            return LobbyCheckInOutcome.LobbyFull
        }
        val sample = extractSample(pose)
        if (sample != null) {
            val duplicate = alreadyCheckedIn
                .filter { it.calibration.hasBiometricSignature }
                .map { it to similarity(sample, it.calibration) }
                .maxByOrNull { it.second }
            if (duplicate != null && duplicate.second >= 0.78f) {
                return LobbyCheckInOutcome.AlreadyCheckedIn(duplicate.first.name)
            }

            val checkedProfileSlots = alreadyCheckedIn.mapNotNull { it.matchedProfileSlot }.toSet()
            val bestSaved = savedCandidates
                .filter { it.slotIndex !in checkedProfileSlots && it.calibration.hasBiometricSignature }
                .map { it to similarity(sample, it.calibration) }
                .maxByOrNull { it.second }
            if (bestSaved != null && bestSaved.second >= 0.66f) {
                val candidate = bestSaved.first
                return LobbyCheckInOutcome.CheckedIn(
                    player = LobbyCheckedInPlayer(
                        slotNumber = alreadyCheckedIn.size + 1,
                        name = candidate.name,
                        matchedProfileSlot = candidate.slotIndex,
                        calibration = candidate.calibration
                    ),
                    matchedSavedProfile = true
                )
            }
        }

        val nextSlot = alreadyCheckedIn.size + 1
        val guestCalibration = if (sample != null) {
            buildCalibration(
                samples = listOf(sample),
                dominantHand = Handedness.RIGHT,
                fullBodyCaptured = sample.fullBodyCaptured,
                nowMs = nowMs
            )
        } else {
            BodyCalibration()
        }
        return LobbyCheckInOutcome.CheckedIn(
            player = LobbyCheckedInPlayer(
                slotNumber = nextSlot,
                name = "Player $nextSlot",
                matchedProfileSlot = null,
                calibration = guestCalibration
            ),
            matchedSavedProfile = false
        )
    }

    fun extractSample(pose: PoseSnapshot?): BiometricSample? {
        if (pose == null) return null
        val ls = pose.leftShoulder?.takeIf { it.confidence >= 0.35f } ?: return null
        val rs = pose.rightShoulder?.takeIf { it.confidence >= 0.35f } ?: return null
        val lh = pose.leftHip?.takeIf { it.confidence >= 0.35f } ?: return null
        val rh = pose.rightHip?.takeIf { it.confidence >= 0.35f } ?: return null

        val shoulderWidth = hypot(
            (rs.x - ls.x).toDouble(),
            (rs.y - ls.y).toDouble()
        ).toFloat().coerceAtLeast(0.06f)

        val hipWidth = hypot(
            (rh.x - lh.x).toDouble(),
            (rh.y - lh.y).toDouble()
        ).toFloat().coerceAtLeast(0.03f)

        val shoulderCenterY = (ls.y + rs.y) * 0.5f
        val hipCenterY = (lh.y + rh.y) * 0.5f
        val centerX = (ls.x + rs.x) * 0.5f
        val torsoHeight = abs(hipCenterY - shoulderCenterY).coerceAtLeast(0.07f)

        val shoulderToTorsoRatio = (shoulderWidth / torsoHeight).coerceIn(0.35f, 1.85f)
        val hipToShoulderRatio = (hipWidth / shoulderWidth).coerceIn(0.35f, 1.45f)

        val rightArmLen = armLength(
            rs.x, rs.y,
            pose.rightElbow?.takeIf { it.confidence >= 0.30f },
            pose.rightWrist?.takeIf { it.confidence >= 0.30f }
        )
        val leftArmLen = armLength(
            ls.x, ls.y,
            pose.leftElbow?.takeIf { it.confidence >= 0.30f },
            pose.leftWrist?.takeIf { it.confidence >= 0.30f }
        )
        val armLengths = listOfNotNull(rightArmLen, leftArmLen)
        val armToTorsoRatio = if (armLengths.isNotEmpty()) {
            (armLengths.average().toFloat() / torsoHeight).coerceIn(0.4f, 2.2f)
        } else {
            0f
        }

        val la = pose.leftAnkle?.takeIf { it.confidence >= 0.35f }
        val ra = pose.rightAnkle?.takeIf { it.confidence >= 0.35f }
        val lk = pose.leftKnee?.takeIf { it.confidence >= 0.35f }
        val rk = pose.rightKnee?.takeIf { it.confidence >= 0.35f }

        val legHeight = when {
            la != null && ra != null -> abs(((la.y + ra.y) * 0.5f) - hipCenterY).coerceAtLeast(0.08f)
            lk != null && rk != null -> (abs(((lk.y + rk.y) * 0.5f) - hipCenterY) * 1.92f).coerceAtLeast(0.08f)
            else -> 0f
        }
        val torsoToLegRatio = if (legHeight > 0.08f) {
            (torsoHeight / legHeight).coerceIn(0.30f, 1.45f)
        } else {
            0f
        }

        val nose = pose.nose?.takeIf { it.confidence >= 0.40f }
        val headToShoulderRatio = if (nose != null) {
            (abs(shoulderCenterY - nose.y) / shoulderWidth).coerceIn(0.25f, 1.35f)
        } else {
            0f
        }

        val topY = nose?.y ?: (shoulderCenterY - shoulderWidth * 0.45f)
        val bodyHeightNorm = when {
            la != null && ra != null -> (((la.y + ra.y) * 0.5f) - topY) * 1.08f
            lk != null && rk != null -> (((lk.y + rk.y) * 0.5f) - topY) * 1.42f
            else -> shoulderWidth * 4.2f
        }.coerceIn(0.32f, 0.96f)

        return BiometricSample(
            timestampMs = pose.timestampMs,
            centerX = centerX,
            shoulderY = shoulderCenterY,
            bodyHeightNorm = bodyHeightNorm,
            shoulderWidthNorm = shoulderWidth,
            standingHipYNorm = hipCenterY,
            fullBodyCaptured = la != null && ra != null || lk != null && rk != null,
            shoulderToTorsoRatio = shoulderToTorsoRatio,
            hipToShoulderRatio = hipToShoulderRatio,
            armToTorsoRatio = armToTorsoRatio,
            torsoToLegRatio = torsoToLegRatio,
            headToShoulderRatio = headToShoulderRatio,
            torsoColorRgb = pose.torsoColorRgb
        )
    }

    fun buildCalibration(
        samples: List<BiometricSample>,
        dominantHand: Handedness,
        fullBodyCaptured: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): BodyCalibration {
        if (samples.isEmpty()) return BodyCalibration(dominantHand = dominantHand)
        val armSamples = samples.mapNotNull { it.armToTorsoRatio.takeIf { v -> v > 0.1f } }
        val legSamples = samples.mapNotNull { it.torsoToLegRatio.takeIf { v -> v > 0.1f } }
        val headSamples = samples.mapNotNull { it.headToShoulderRatio.takeIf { v -> v > 0.05f } }
        val rgbSamples = samples.mapNotNull { it.torsoColorRgb?.takeIf { c -> c != 0 } }

        val medianColor = if (rgbSamples.isNotEmpty()) medianRgb(rgbSamples) else 0
        return BodyCalibration(
            isCalibrated = true,
            bodyHeightNorm = median(samples.map { it.bodyHeightNorm }),
            shoulderWidthNorm = median(samples.map { it.shoulderWidthNorm }),
            standingHipYNorm = median(samples.map { it.standingHipYNorm }),
            dominantHand = dominantHand,
            fullBodyCaptured = fullBodyCaptured || samples.any { it.fullBodyCaptured },
            shoulderToTorsoRatio = median(samples.map { it.shoulderToTorsoRatio }),
            hipToShoulderRatio = median(samples.map { it.hipToShoulderRatio }),
            armToTorsoRatio = median(armSamples),
            torsoToLegRatio = median(legSamples),
            headToShoulderRatio = median(headSamples),
            torsoColorRgb = medianColor,
            hasColorSignature = medianColor != 0,
            memorizedAtMs = nowMs
        )
    }

    fun similarity(sample: BiometricSample, calibration: BodyCalibration): Float {
        if (!calibration.hasBiometricSignature) return 0f
        var weightedSum = 0f
        var totalWeight = 0f

        fun addMetric(a: Float, b: Float, weight: Float, sigma: Float, minValid: Float = 0.05f) {
            if (a >= minValid && b >= minValid) {
                val norm = (a - b) / sigma
                val score = exp((-0.5f * norm * norm).toDouble()).toFloat()
                weightedSum += score * weight
                totalWeight += weight
            }
        }

        addMetric(sample.shoulderToTorsoRatio, calibration.shoulderToTorsoRatio, weight = 2.2f, sigma = 0.16f)
        addMetric(sample.hipToShoulderRatio, calibration.hipToShoulderRatio, weight = 1.6f, sigma = 0.16f)
        addMetric(sample.armToTorsoRatio, calibration.armToTorsoRatio, weight = 1.4f, sigma = 0.22f, minValid = 0.15f)
        addMetric(sample.torsoToLegRatio, calibration.torsoToLegRatio, weight = 1.4f, sigma = 0.18f, minValid = 0.15f)
        addMetric(sample.headToShoulderRatio, calibration.headToShoulderRatio, weight = 1.1f, sigma = 0.16f)
        addMetric(sample.bodyHeightNorm, calibration.bodyHeightNorm, weight = 1.3f, sigma = 0.17f, minValid = 0.20f)

        val liveRgb = sample.torsoColorRgb
        if (calibration.hasColorSignature && calibration.torsoColorRgb != 0 && liveRgb != null && liveRgb != 0) {
            val colorScore = computeClothingSimilarity(liveRgb, calibration.torsoColorRgb)
            weightedSum += colorScore * 2.8f
            totalWeight += 2.8f
        }

        return if (totalWeight > 0f) (weightedSum / totalWeight).coerceIn(0f, 1f) else 0f
    }

    fun evaluateIdentity(
        pose: PoseSnapshot?,
        activePlayer: PlayerMatchState,
        allHumanPlayers: List<PlayerMatchState>,
        isTouchFallback: Boolean
    ): IdentityEvaluation {
        if (isTouchFallback || activePlayer.isAi) {
            return IdentityEvaluation(
                status = PlayerIdentityStatus.MATCHED,
                confidence = 1f,
                isWrongPlayerBlocked = false
            )
        }
        val activeEnrolled = activePlayer.calibration.hasBiometricSignature
        val sample = extractSample(pose)
        if (sample == null) {
            return IdentityEvaluation(
                status = if (activeEnrolled) PlayerIdentityStatus.MATCHED else PlayerIdentityStatus.UNENROLLED,
                confidence = if (activeEnrolled) 0.8f else 0f,
                isWrongPlayerBlocked = false,
                sample = null
            )
        }

        val otherEnrolled = allHumanPlayers.filter {
            it.id != activePlayer.id && !it.isAi && it.calibration.hasBiometricSignature
        }
        val bestOther = otherEnrolled
            .map { it to similarity(sample, it.calibration) }
            .maxByOrNull { it.second }

        if (activeEnrolled) {
            val simActive = similarity(sample, activePlayer.calibration)
            val stronglyMatchesOther = bestOther != null &&
                bestOther.second >= 0.65f &&
                bestOther.second > simActive + 0.11f
            val tooLowForActive = simActive < 0.56f

            if (tooLowForActive || stronglyMatchesOther) {
                val otherName = bestOther?.takeIf { it.second >= 0.58f }?.first?.name
                return IdentityEvaluation(
                    status = PlayerIdentityStatus.MISMATCH,
                    confidence = simActive,
                    recognizedPlayerName = otherName,
                    isWrongPlayerBlocked = true,
                    sample = sample
                )
            }
            return IdentityEvaluation(
                status = PlayerIdentityStatus.MATCHED,
                confidence = simActive,
                isWrongPlayerBlocked = false,
                sample = sample
            )
        } else {
            // Active player is NOT yet memorized: still block if someone ALREADY enrolled in another slot steps in!
            if (bestOther != null && bestOther.second >= 0.76f) {
                return IdentityEvaluation(
                    status = PlayerIdentityStatus.MISMATCH,
                    confidence = bestOther.second,
                    recognizedPlayerName = bestOther.first.name,
                    isWrongPlayerBlocked = true,
                    sample = sample
                )
            }
            return IdentityEvaluation(
                status = PlayerIdentityStatus.UNENROLLED,
                confidence = 0f,
                isWrongPlayerBlocked = false,
                sample = sample
            )
        }
    }

    /**
     * Combines lighting-normalized chromaticity similarity with soft luminance similarity so the same
     * shirt still matches under slight shadow/room-light changes while distinct colors separate clearly.
     */
    fun computeClothingSimilarity(rgbA: Int, rgbB: Int): Float {
        val r1 = ((rgbA ushr 16) and 0xFF) / 255f
        val g1 = ((rgbA ushr 8) and 0xFF) / 255f
        val b1 = (rgbA and 0xFF) / 255f

        val r2 = ((rgbB ushr 16) and 0xFF) / 255f
        val g2 = ((rgbB ushr 8) and 0xFF) / 255f
        val b2 = (rgbB and 0xFF) / 255f

        val luma1 = 0.299f * r1 + 0.587f * g1 + 0.114f * b1
        val luma2 = 0.299f * r2 + 0.587f * g2 + 0.114f * b2
        val lumaDiff = abs(luma1 - luma2)

        val sum1 = max(r1 + g1 + b1, 0.08f)
        val sum2 = max(r2 + g2 + b2, 0.08f)
        val nr1 = r1 / sum1
        val ng1 = g1 / sum1
        val nr2 = r2 / sum2
        val ng2 = g2 / sum2
        val chromaDist = hypot((nr1 - nr2).toDouble(), (ng1 - ng2).toDouble()).toFloat()

        // Low-saturation neutrals (black/gray/white) rely more on luma separation
        val sat1 = maxOf(r1, g1, b1) - minOf(r1, g1, b1)
        val sat2 = maxOf(r2, g2, b2) - minOf(r2, g2, b2)
        val neutralWeight = if (sat1 < 0.14f && sat2 < 0.14f) 0.72f else 0.34f

        val chromaScore = exp((-0.5f * (chromaDist / 0.14f) * (chromaDist / 0.14f)).toDouble()).toFloat()
        val lumaScore = exp((-0.5f * (lumaDiff / 0.26f) * (lumaDiff / 0.26f)).toDouble()).toFloat()
        return (chromaScore * (1f - neutralWeight) + lumaScore * neutralWeight).coerceIn(0f, 1f)
    }

    private fun armLength(
        shoulderX: Float,
        shoulderY: Float,
        elbow: com.kodersoft.core.model.JointPoint?,
        wrist: com.kodersoft.core.model.JointPoint?
    ): Float? {
        if (elbow == null || wrist == null) return null
        val upper = hypot((elbow.x - shoulderX).toDouble(), (elbow.y - shoulderY).toDouble()).toFloat()
        val forearm = hypot((wrist.x - elbow.x).toDouble(), (wrist.y - elbow.y).toDouble()).toFloat()
        val total = upper + forearm
        return total.takeIf { it > 0.04f }
    }

    private fun medianRgb(colors: List<Int>): Int {
        val rs = colors.map { (it ushr 16) and 0xFF }.sorted()
        val gs = colors.map { (it ushr 8) and 0xFF }.sorted()
        val bs = colors.map { it and 0xFF }.sorted()
        val mid = colors.size / 2
        val r = rs[mid]
        val g = gs[mid]
        val b = bs[mid]
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun median(values: List<Float>): Float {
        if (values.isEmpty()) return 0f
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 0) (sorted[mid - 1] + sorted[mid]) * 0.5f else sorted[mid]
    }
}

class AutoEnrollmentTracker {
    private val samples = mutableListOf<BiometricSample>()
    private var startMs: Long = 0L
    private var lastCenterX: Float = 0.5f
    private var lastShoulderY: Float = 0.3f

    fun reset() {
        samples.clear()
        startMs = 0L
    }

    /**
     * Accumulates steady samples for an unenrolled bowler and emits (progress, completedCalibration).
     */
    fun addSample(
        sample: BiometricSample?,
        dominantHand: Handedness
    ): Pair<Float, BodyCalibration?> {
        if (sample == null || sample.centerX !in 0.14f..0.86f || sample.shoulderWidthNorm !in 0.08f..0.52f) {
            reset()
            return 0f to null
        }

        val movement = hypot(
            (sample.centerX - lastCenterX).toDouble(),
            (sample.shoulderY - lastShoulderY).toDouble()
        ).toFloat()
        lastCenterX = sample.centerX
        lastShoulderY = sample.shoulderY

        if (samples.isNotEmpty() && movement > 0.055f) {
            // Keep brief wobble from resetting entirely, just trim window
            if (samples.size > 2) samples.removeAt(0)
            return (samples.size / 9f).coerceIn(0f, 0.9f) to null
        }

        if (startMs == 0L) startMs = sample.timestampMs
        samples.add(sample)
        val elapsed = (sample.timestampMs - startMs).coerceAtLeast(0L)
        val countProgress = (samples.size / 8f).coerceIn(0f, 1f)
        val timeProgress = (elapsed / 850f).coerceIn(0f, 1f)
        val progress = min(countProgress, timeProgress)

        if (samples.size >= 8 && elapsed >= 850L) {
            val calibration = PlayerBiometricMatcher.buildCalibration(
                samples = samples.toList(),
                dominantHand = dominantHand,
                fullBodyCaptured = samples.any { it.fullBodyCaptured },
                nowMs = sample.timestampMs
            )
            reset()
            return 1f to calibration
        }
        return progress to null
    }
}
