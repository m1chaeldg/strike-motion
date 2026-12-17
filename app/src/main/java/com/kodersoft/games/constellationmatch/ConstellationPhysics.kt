package com.kodersoft.games.constellationmatch

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

object ConstellationPhysics {
    const val TOUCH_RADIUS = 0.11f

    fun generatePattern(level: Int): ConstellationPattern {
        val count = (4 + (level / 2)).coerceIn(4, 6)
        val names = listOf("Orion", "Cassiopeia", "Lyra", "Cygnus", "Draco", "Pegasus")
        val nodes = List(count) { idx ->
            val angle = (idx.toFloat() / count) * 2f * PI.toFloat() + level * 0.35f
            val r = 0.24f + (idx % 2) * 0.06f
            StarNode(
                index = idx,
                x = (0.5f + cos(angle) * r).coerceIn(0.18f, 0.82f),
                y = (0.52f + sin(angle) * r).coerceIn(0.22f, 0.82f),
                connected = false
            )
        }
        return ConstellationPattern(names[level % names.size], nodes)
    }

    fun updateTouchedNodes(
        nodes: List<StarNode>,
        anchors: List<Pair<Float, Float>>
    ): Pair<List<StarNode>, Int> {
        var newlyConnected = 0
        val updated = nodes.map { node ->
            if (node.connected) node
            else {
                val touched = anchors.any { (ax, ay) -> hypot(ax - node.x, ay - node.y) <= TOUCH_RADIUS }
                if (touched) {
                    newlyConnected++
                    node.copy(connected = true)
                } else node
            }
        }
        return updated to newlyConnected
    }
}
