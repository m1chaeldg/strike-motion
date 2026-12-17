package com.kodersoft.core.data

import com.kodersoft.core.model.BodyCalibration
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.FrameScore
import com.kodersoft.core.model.Handedness
import org.json.JSONArray
import org.json.JSONObject

/**
 * Serializes and deserializes scorecard frames, bowler loadouts, and body calibration signatures
 * to/from compact JSON stored in Room columns.
 */
object ScorecardSerializer {
    fun encodeFrames(frames: List<FrameScore>): String {
        val arr = JSONArray()
        frames.forEach { frame ->
            val obj = JSONObject()
            obj.put("n", frame.frameNumber)
            val rollsArr = JSONArray()
            frame.rolls.forEach { rollsArr.put(it) }
            obj.put("r", rollsArr)
            if (frame.cumulativeScore != null) {
                obj.put("c", frame.cumulativeScore)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeFrames(json: String): List<FrameScore> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val rollsArr = obj.optJSONArray("r") ?: JSONArray()
                val rolls = (0 until rollsArr.length()).map { rIdx -> rollsArr.getInt(rIdx) }
                val cumulative = if (obj.has("c") && !obj.isNull("c")) obj.getInt("c") else null
                FrameScore(
                    frameNumber = obj.optInt("n", i + 1),
                    rolls = rolls,
                    cumulativeScore = cumulative
                )
            }
        }.getOrDefault(emptyList())
    }

    fun encodeLoadout(loadout: BowlerLoadout): String {
        return JSONObject().apply {
            put("hat", loadout.hatId)
            put("costume", loadout.costumeId)
            put("eye", loadout.eyewearId)
            put("title", loadout.titleId)
            put("skin", loadout.skinToneIndex)
            put("hair", loadout.hairColorIndex)
        }.toString()
    }

    fun decodeLoadout(json: String): BowlerLoadout {
        if (json.isBlank()) return BowlerLoadout()
        return runCatching {
            val obj = JSONObject(json)
            BowlerLoadout(
                hatId = obj.optString("hat", "hat_none"),
                costumeId = obj.optString("costume", "costume_classic_polo"),
                eyewearId = obj.optString("eye", "eye_none"),
                titleId = obj.optString("title", "title_rookie"),
                skinToneIndex = obj.optInt("skin", 1).coerceIn(0, 4),
                hairColorIndex = obj.optInt("hair", 0).coerceIn(0, 5)
            )
        }.getOrDefault(BowlerLoadout())
    }

    fun encodeBodyCalibration(cal: BodyCalibration): String {
        if (!cal.isCalibrated) return ""
        return JSONObject().apply {
            put("cal", cal.isCalibrated)
            put("bh", cal.bodyHeightNorm.toDouble())
            put("sw", cal.shoulderWidthNorm.toDouble())
            put("hy", cal.standingHipYNorm.toDouble())
            put("dh", cal.dominantHand.name)
            put("fb", cal.fullBodyCaptured)
            put("st", cal.shoulderToTorsoRatio.toDouble())
            put("hs", cal.hipToShoulderRatio.toDouble())
            put("at", cal.armToTorsoRatio.toDouble())
            put("tl", cal.torsoToLegRatio.toDouble())
            put("hds", cal.headToShoulderRatio.toDouble())
            put("rgb", cal.torsoColorRgb)
            put("hasColor", cal.hasColorSignature)
            put("memAt", cal.memorizedAtMs)
        }.toString()
    }

    fun decodeBodyCalibration(json: String): BodyCalibration {
        if (json.isBlank()) return BodyCalibration()
        return runCatching {
            val obj = JSONObject(json)
            val handName = obj.optString("dh", "RIGHT")
            val dominantHand = Handedness.entries.firstOrNull { it.name == handName }
                ?: Handedness.RIGHT
            BodyCalibration(
                isCalibrated = obj.optBoolean("cal", false),
                bodyHeightNorm = obj.optDouble("bh", 0.0).toFloat(),
                shoulderWidthNorm = obj.optDouble("sw", 0.0).toFloat(),
                standingHipYNorm = obj.optDouble("hy", 0.0).toFloat(),
                dominantHand = dominantHand,
                fullBodyCaptured = obj.optBoolean("fb", false),
                shoulderToTorsoRatio = obj.optDouble("st", 0.0).toFloat(),
                hipToShoulderRatio = obj.optDouble("hs", 0.0).toFloat(),
                armToTorsoRatio = obj.optDouble("at", 0.0).toFloat(),
                torsoToLegRatio = obj.optDouble("tl", 0.0).toFloat(),
                headToShoulderRatio = obj.optDouble("hds", 0.0).toFloat(),
                torsoColorRgb = obj.optInt("rgb", 0),
                hasColorSignature = obj.optBoolean("hasColor", false),
                memorizedAtMs = obj.optLong("memAt", 0L)
            )
        }.getOrDefault(BodyCalibration())
    }
}
