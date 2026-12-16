package com.kodersoft.core.data

import android.content.Context
import com.kodersoft.core.model.LaneObstacle
import com.kodersoft.core.model.ObstacleTier
import com.kodersoft.core.model.ObstacleType
import com.kodersoft.core.model.SpecialLaneDef
import org.json.JSONArray

object SpecialLaneRepository {

    private var cachedLanes: List<SpecialLaneDef>? = null

    fun loadAllLanes(context: Context?): List<SpecialLaneDef> {
        cachedLanes?.let { return it }
        val jsonText = try {
            context?.assets?.open("special_lanes.json")?.bufferedReader()?.use { it.readText() }
        } catch (_: Throwable) {
            null
        }
        val parsed = if (!jsonText.isNullOrBlank()) parseLanesJson(jsonText) else fallbackLanes()
        cachedLanes = parsed
        return parsed
    }

    fun getLaneById(context: Context?, id: String): SpecialLaneDef? {
        return loadAllLanes(context).firstOrNull { it.id == id }
    }

    fun getLanesForTier(context: Context?, tier: ObstacleTier): List<SpecialLaneDef> {
        return loadAllLanes(context).filter { it.tier == tier }
    }

    fun parseLanesJson(rawJson: String): List<SpecialLaneDef> {
        val arr = JSONArray(rawJson)
        val result = ArrayList<SpecialLaneDef>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val id = obj.getString("id")
            val name = obj.optString("name", id)
            val tierStr = obj.optString("tier", "beginner").lowercase()
            val tier = when (tierStr) {
                "beginner" -> ObstacleTier.BEGINNER
                "intermediate" -> ObstacleTier.INTERMEDIATE
                "advanced" -> ObstacleTier.ADVANCED
                else -> ObstacleTier.BEGINNER
            }
            val description = obj.optString("description", "")
            val obsArr = obj.optJSONArray("obstacles") ?: JSONArray()
            val obstacles = ArrayList<LaneObstacle>(obsArr.length())
            for (j in 0 until obsArr.length()) {
                val o = obsArr.getJSONObject(j)
                val typeStr = o.optString("type", "block").lowercase()
                val type = when (typeStr) {
                    "block" -> ObstacleType.BLOCK
                    "slider" -> ObstacleType.SLIDER
                    "gate_pair", "gate" -> ObstacleType.GATE_PAIR
                    "spinner" -> ObstacleType.SPINNER
                    "post" -> ObstacleType.POST
                    "conveyor", "conveyor_strip" -> ObstacleType.CONVEYOR
                    "boost_pad", "boost" -> ObstacleType.BOOST_PAD
                    else -> ObstacleType.BLOCK
                }
                val z = o.optDouble("z", 7.0).toFloat()
                val x0 = o.optDouble("x0", 0.0).toFloat()
                val width = o.optDouble("width", 0.28).toFloat()
                val depth = o.optDouble("depth", o.optDouble("length", 0.30)).toFloat()
                val amp = o.optDouble("amp", 0.0).toFloat()
                val period = o.optDouble("period", if (type == ObstacleType.GATE_PAIR) 2.5 else 3.0).toFloat()
                val phase = o.optDouble("phase", 0.0).toFloat()
                val gapWidth = o.optDouble("gapWidth", 0.30).toFloat()
                val speedDegPerSec = o.optDouble("speedDegPerSec", 90.0).toFloat()
                val radius = o.optDouble("radius", 0.12).toFloat()
                val lateralVel = o.optDouble("lateralVel", 1.2).toFloat()
                val boostFactor = o.optDouble("boostFactor", 1.20).toFloat()

                obstacles.add(
                    LaneObstacle(
                        id = j + 1,
                        type = type,
                        x = x0,
                        z = z,
                        halfWidth = if (type == ObstacleType.POST) radius else width * 0.5f,
                        halfDepth = if (type == ObstacleType.POST) radius else depth * 0.5f,
                        baseX = x0,
                        amplitude = amp,
                        periodSec = period,
                        phaseOffset = phase,
                        gapWidth = gapWidth,
                        angleDeg = Math.toDegrees(phase.toDouble()).toFloat(),
                        speedDegPerSec = speedDegPerSec,
                        radius = radius,
                        lateralVel = lateralVel,
                        boostFactor = boostFactor
                    )
                )
            }
            result.add(
                SpecialLaneDef(
                    id = id,
                    name = name,
                    tier = tier,
                    description = description,
                    obstacles = obstacles
                )
            )
        }
        return result
    }

    private fun fallbackLanes(): List<SpecialLaneDef> {
        return listOf(
            SpecialLaneDef(
                id = "B1",
                name = "Twin Pillars",
                tier = ObstacleTier.BEGINNER,
                description = "Two staggered static blocks with wide 45 cm passing lanes.",
                obstacles = listOf(
                    LaneObstacle(id = 1, type = ObstacleType.BLOCK, x = -0.26f, z = 6.5f, halfWidth = 0.12f, halfDepth = 0.175f, baseX = -0.26f),
                    LaneObstacle(id = 2, type = ObstacleType.BLOCK, x = 0.26f, z = 10.5f, halfWidth = 0.12f, halfDepth = 0.175f, baseX = 0.26f)
                )
            ),
            SpecialLaneDef(
                id = "B2",
                name = "Slow Slider",
                tier = ObstacleTier.BEGINNER,
                description = "One gentle mid-lane slider on a 3-second rhythm.",
                obstacles = listOf(
                    LaneObstacle(id = 1, type = ObstacleType.SLIDER, x = 0f, z = 6.0f, halfWidth = 0.15f, halfDepth = 0.15f, baseX = 0f, amplitude = 0.30f, periodSec = 3.0f)
                )
            ),
            SpecialLaneDef(
                id = "I1",
                name = "Rhythm Gates",
                tier = ObstacleTier.INTERMEDIATE,
                description = "Timed sliding gate pair backed by a sweeping mid-lane slider.",
                obstacles = listOf(
                    LaneObstacle(id = 1, type = ObstacleType.GATE_PAIR, x = 0f, z = 6.0f, halfWidth = 0.525f, halfDepth = 0.14f, gapWidth = 0.34f, periodSec = 2.5f),
                    LaneObstacle(id = 2, type = ObstacleType.SLIDER, x = 0f, z = 11.0f, halfWidth = 0.15f, halfDepth = 0.14f, amplitude = 0.30f, periodSec = 2.6f, phaseOffset = 0.8f)
                )
            ),
            SpecialLaneDef(
                id = "A1",
                name = "Pinball Hook",
                tier = ObstacleTier.ADVANCED,
                description = "Hook around a center pinball post, slip the gate, and beat the slider.",
                obstacles = listOf(
                    LaneObstacle(id = 1, type = ObstacleType.POST, x = 0f, z = 5.2f, halfWidth = 0.14f, halfDepth = 0.14f, radius = 0.14f),
                    LaneObstacle(id = 2, type = ObstacleType.GATE_PAIR, x = 0f, z = 8.8f, halfWidth = 0.525f, halfDepth = 0.14f, gapWidth = 0.24f, periodSec = 2.5f),
                    LaneObstacle(id = 3, type = ObstacleType.SLIDER, x = 0f, z = 12.6f, halfWidth = 0.15f, halfDepth = 0.13f, amplitude = 0.30f, periodSec = 2.1f, phaseOffset = 1.2f)
                )
            )
        )
    }
}
