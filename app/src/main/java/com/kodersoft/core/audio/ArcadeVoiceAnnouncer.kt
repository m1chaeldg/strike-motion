package com.kodersoft.core.audio

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.kodersoft.core.model.PinState
import java.util.Locale
import kotlin.random.Random

/**
 * Lightweight on-device sports announcer powered by Android's built-in TextToSpeech engine.
 * Uses QUEUE_FLUSH so rapid throws never backlog stale callouts, supports per-utterance volume,
 * notifies the audio director to duck background music while speaking, and fails gracefully if
 * a device/emulator has no TTS voice installed.
 */
class ArcadeVoiceAnnouncer(
    context: Context,
    private val onSpeakingStateChanged: ((Boolean) -> Unit)? = null
) : TextToSpeech.OnInitListener {

    @Volatile
    private var tts: TextToSpeech? = null

    @Volatile
    private var isReady: Boolean = false

    @Volatile
    var voiceVolume: Float = 0.90f

    init {
        try {
            tts = TextToSpeech(context.applicationContext, this)
        } catch (_: Throwable) {
            tts = null
            isReady = false
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            try {
                val engine = tts ?: return
                val langResult = engine.setLanguage(Locale.US)
                if (langResult == TextToSpeech.LANG_MISSING_DATA ||
                    langResult == TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    engine.language = Locale.getDefault()
                }
                engine.setPitch(1.08f)
                engine.setSpeechRate(1.08f)
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        onSpeakingStateChanged?.invoke(true)
                    }

                    override fun onDone(utteranceId: String?) {
                        onSpeakingStateChanged?.invoke(false)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        onSpeakingStateChanged?.invoke(false)
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        onSpeakingStateChanged?.invoke(false)
                    }
                })
                isReady = true
            } catch (_: Throwable) {
                isReady = false
            }
        } else {
            isReady = false
        }
    }

    fun announceStrike(streak: Int, playerName: String) {
        val line = when {
            streak >= 5 -> "Unstoppable! ${streak} strikes in a row by $playerName!"
            streak == 4 -> "Four-bagger! $playerName is on fire!"
            streak == 3 -> "Turkey! Three straight strikes!"
            streak == 2 -> "Double strike! Keep that momentum rolling!"
            else -> strikePhrases[Random.nextInt(strikePhrases.size)]
        }
        speak(line)
    }

    fun announceSpare(playerName: String) {
        val line = sparePhrases[Random.nextInt(sparePhrases.size)].replace("{name}", playerName)
        speak(line)
    }

    fun announceSplit(standingPinNumbers: List<Int>) {
        val sorted = standingPinNumbers.sorted()
        val line = when {
            sorted == listOf(7, 10) -> "Ooh! The seven-ten split!"
            sorted.size == 2 -> "Tough ${sorted[0]}-${sorted[1]} split!"
            else -> "Tricky split left on the deck!"
        }
        speak(line)
    }

    fun announceGutter() {
        speak(gutterPhrases[Random.nextInt(gutterPhrases.size)])
    }

    fun announceSlideBoost() {
        speak("Power slide boost!")
    }

    fun announceKnockoutEliminated(playerName: String) {
        speak("$playerName has been knocked out!")
    }

    fun announceMatchWinner(winnerName: String, score: Int) {
        speak("Game over! $winnerName wins with $score points!")
    }

    fun announceCourtLine(line: String) {
        if (line.isNotBlank()) speak(line)
    }

    fun announceCourtSmash() {
        speak("Power smash!")
    }

    fun announceSoccerGoal(isTopBin: Boolean, isGolden: Boolean, isPower: Boolean) {
        val line = when {
            isGolden -> "Golden goal! Double points!"
            isTopBin -> "What a screamer! Right in the top corner!"
            isPower -> "Rocket strike! Goal!"
            else -> listOf("Goal! Back of the net!", "Clinical finish! Goal!", "What a penalty!").random()
        }
        speak(line)
    }

    fun announceSoccerSave() {
        speak(listOf("Denied! Huge save by the keeper!", "What a stop!").random())
    }

    fun announceSoccerPost(isCrossbar: Boolean) {
        speak(if (isCrossbar) "Off the crossbar!" else "Clang! Off the goalpost!")
    }

    fun announceSoccerWinner(summaryLine: String) {
        speak(summaryLine)
    }

    fun announceBalloonCombo(combo: Int) {
        val line = when {
            combo >= 15 -> "Unbelievable! $combo balloon streak!"
            combo >= 10 -> "Super popper! $combo in a row!"
            combo >= 5 -> "Awesome combo! Keep popping!"
            else -> return
        }
        speak(line)
    }

    fun announceBalloonFever() {
        speak("Rainbow fever! Pop everything!")
    }

    fun announceBalloonNextPlayer(playerName: String) {
        speak("Up next, $playerName! Get ready to pop!")
    }

    fun announceBalloonWinner(summaryLine: String) {
        speak(summaryLine)
    }

    fun announceJuglrBodyCallout(text: String) {
        if (text.isNotBlank()) speak(text)
    }

    fun announceJuglrPowerUp(powerUpName: String) {
        speak("$powerUpName activated!")
    }

    fun announceJuglrWinner(summaryLine: String) {
        speak(summaryLine)
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Throwable) {
        }
        onSpeakingStateChanged?.invoke(false)
    }

    fun release() {
        isReady = false
        onSpeakingStateChanged?.invoke(false)
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Throwable) {
        } finally {
            tts = null
        }
    }

    private fun speak(text: String) {
        val vol = voiceVolume.coerceIn(0f, 1f)
        if (!isReady || vol <= 0.01f) return
        try {
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, vol)
            }
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, "sm_${System.nanoTime()}")
        } catch (_: Throwable) {
        }
    }

    companion object {
        private val strikePhrases = listOf(
            "Strike! Right in the pocket!",
            "Boom! Pure strike!",
            "Strike! Every pin crushed!",
            "What a shot! Strike!"
        )

        private val sparePhrases = listOf(
            "Spare! Clean pickup!",
            "Nice spare, {name}!",
            "Clutch spare conversion!"
        )

        private val gutterPhrases = listOf(
            "Gutter ball! Shake it off!",
            "Into the channel! Dial it back in."
        )

        /**
         * Horizontal column index for standard 10-pin rack:
         * 7(-3), 4(-2), 2(-1), 8(-1), 1(0), 5(0), 3(1), 9(1), 6(2), 10(3)
         */
        private fun pinColumn(pinId: Int): Int = when (pinId) {
            7 -> -3
            4 -> -2
            2, 8 -> -1
            1, 5 -> 0
            3, 9 -> 1
            6 -> 2
            10 -> 3
            else -> 0
        }

        /**
         * Returns true when the headpin (#1) is down, at least 2 pins remain standing,
         * and there is an open horizontal column gap between standing pins (standard split).
         */
        fun isSplitLeave(pins: List<PinState>): Boolean {
            val standingIds = pins.filter { it.isStanding }.map { it.number }
            if (standingIds.size < 2 || standingIds.contains(1)) return false
            val sortedCols = standingIds.map { pinColumn(it) }.distinct().sorted()
            if (sortedCols.size < 2) return false
            for (i in 0 until sortedCols.lastIndex) {
                if (sortedCols[i + 1] - sortedCols[i] >= 2) return true
            }
            return false
        }
    }
}
