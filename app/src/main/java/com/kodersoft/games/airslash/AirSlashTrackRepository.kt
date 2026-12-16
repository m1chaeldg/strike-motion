package com.kodersoft.games.airslash

import android.content.Context
import com.kodersoft.games.airslash.AirSlashBeatNote
import com.kodersoft.games.airslash.AirSlashHand
import com.kodersoft.games.airslash.AirSlashNoteType
import com.kodersoft.games.airslash.AirSlashSongTrack
import com.kodersoft.games.airslash.AirSlashTempoChange
import com.kodersoft.games.airslash.AirSlashWallZone
import org.json.JSONArray
import org.json.JSONObject

object AirSlashTrackRepository {

    fun loadTracks(context: Context): List<AirSlashSongTrack> {
        return runCatching {
            val jsonText = context.assets.open("airslash_tracks.json")
                .bufferedReader()
                .use { it.readText() }
            parseTracksJson(jsonText)
        }.getOrElse {
            defaultFallbackTracks()
        }
    }

    fun parseTracksJson(jsonText: String): List<AirSlashSongTrack> {
        val root = JSONObject(jsonText)
        val tracksArray = root.getJSONArray("tracks")
        val tracks = mutableListOf<AirSlashSongTrack>()
        var nextId = 1L

        for (i in 0 until tracksArray.length()) {
            val obj = tracksArray.getJSONObject(i)
            val tempoChanges = parseTempoChanges(obj.optJSONArray("tempo_changes"))
            val slashNotes = parseNotes(obj.optJSONArray("slash_notes")) { nextId++ }
            val catchNotes = parseNotes(obj.optJSONArray("catch_notes")) { nextId++ }

            tracks.add(
                AirSlashSongTrack(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    artist = obj.optString("artist", "KoderSynth"),
                    bpm = obj.getDouble("bpm").toFloat(),
                    offsetMs = obj.optInt("offset_ms", 0),
                    durationSec = obj.getDouble("duration_sec").toFloat(),
                    difficultyLevel = obj.optInt("difficulty_level", 4),
                    synthPreset = obj.optInt("synth_preset", i),
                    tempoChanges = tempoChanges,
                    slashNotes = slashNotes,
                    catchNotes = catchNotes
                )
            )
        }
        return tracks
    }

    private fun parseTempoChanges(array: JSONArray?): List<AirSlashTempoChange> {
        if (array == null) return emptyList()
        val list = mutableListOf<AirSlashTempoChange>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            list.add(
                AirSlashTempoChange(
                    beat = obj.getDouble("beat").toFloat(),
                    bpm = obj.getDouble("bpm").toFloat()
                )
            )
        }
        return list.sortedBy { it.beat }
    }

    private fun parseNotes(array: JSONArray?, nextId: () -> Long): List<AirSlashBeatNote> {
        if (array == null) return emptyList()
        val notes = mutableListOf<AirSlashBeatNote>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val type = when (obj.getString("type").lowercase()) {
                "slash" -> AirSlashNoteType.DIRECTIONAL_SLASH
                "cross" -> AirSlashNoteType.CROSS_SLASH
                "catch" -> AirSlashNoteType.CATCH_TAP
                "sustain" -> AirSlashNoteType.SUSTAIN_SLIDE
                "wheel" -> AirSlashNoteType.WHEEL_SPIRAL
                "drum" -> AirSlashNoteType.BIG_STAR_DRUM
                "wall" -> AirSlashNoteType.OBSTACLE_WALL
                else -> AirSlashNoteType.DIRECTIONAL_SLASH
            }
            val hand = when (obj.optString("hand", "R").uppercase()) {
                "L" -> AirSlashHand.LEFT
                "B" -> AirSlashHand.BOTH
                else -> AirSlashHand.RIGHT
            }
            val pos = obj.optJSONArray("pos")
            val posX = pos?.optDouble(0, 0.5)?.toFloat() ?: 0.5f
            val posY = pos?.optDouble(1, 0.5)?.toFloat() ?: 0.5f
            val endPos = obj.optJSONArray("end_pos")
            val endPosX = endPos?.optDouble(0, posX.toDouble())?.toFloat() ?: posX
            val endPosY = endPos?.optDouble(1, posY.toDouble())?.toFloat() ?: posY

            val wallZone = when (obj.optString("zone", "left_half").lowercase()) {
                "right_half" -> AirSlashWallZone.RIGHT_HALF
                "top_bar" -> AirSlashWallZone.TOP_BAR
                else -> AirSlashWallZone.LEFT_HALF
            }

            notes.add(
                AirSlashBeatNote(
                    id = nextId(),
                    beat = obj.getDouble("beat").toFloat(),
                    type = type,
                    hand = hand,
                    posX = posX.coerceIn(0.08f, 0.92f),
                    posY = posY.coerceIn(0.12f, 0.88f),
                    dirDeg = obj.optDouble("dir_deg", 90.0).toFloat(),
                    durationBeats = obj.optDouble("duration_beats", 0.0).toFloat(),
                    wallZone = wallZone,
                    endPosX = endPosX.coerceIn(0.08f, 0.92f),
                    endPosY = endPosY.coerceIn(0.12f, 0.88f)
                )
            )
        }
        return notes.sortedBy { it.beat }
    }

    private fun defaultFallbackTracks(): List<AirSlashSongTrack> = listOf(
        AirSlashSongTrack(
            id = "neon_overdrive",
            title = "Neon Overdrive",
            artist = "KoderSynth",
            bpm = 124f,
            offsetMs = 0,
            durationSec = 40f,
            difficultyLevel = 3,
            synthPreset = 0,
            slashNotes = listOf(
                AirSlashBeatNote(1L, 4f, AirSlashNoteType.DIRECTIONAL_SLASH, AirSlashHand.RIGHT, 0.72f, 0.45f, 90f),
                AirSlashBeatNote(2L, 6f, AirSlashNoteType.DIRECTIONAL_SLASH, AirSlashHand.LEFT, 0.28f, 0.45f, 90f),
                AirSlashBeatNote(3L, 8f, AirSlashNoteType.CROSS_SLASH, AirSlashHand.BOTH, 0.5f, 0.45f)
            ),
            catchNotes = listOf(
                AirSlashBeatNote(4L, 4f, AirSlashNoteType.CATCH_TAP, AirSlashHand.RIGHT, 0.72f, 0.45f),
                AirSlashBeatNote(5L, 6f, AirSlashNoteType.CATCH_TAP, AirSlashHand.LEFT, 0.28f, 0.45f)
            )
        )
    )
}
