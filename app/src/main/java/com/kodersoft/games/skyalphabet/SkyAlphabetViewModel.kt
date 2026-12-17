package com.kodersoft.games.skyalphabet

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kodersoft.core.audio.ArcadeSoundEngine
import com.kodersoft.core.data.SettingsRepository
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.PostGameGestureTracker
import com.kodersoft.games.registry.GameId
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

class SkyAlphabetViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val gestureProcessor = SkyAlphabetGestureProcessor()
    private val postGameTracker = PostGameGestureTracker()
    private val random = Random(System.currentTimeMillis())

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings()
    )

    private val _uiState = MutableStateFlow(SkyAlphabetUiState())
    val uiState: StateFlow<SkyAlphabetUiState> = _uiState.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var countdownJob: Job? = null
    private var nextCloudId = 1L
    private var targetSteerX = 0.5f
    private var flapQueued = false
    private var wordIndex = 0

    fun updateSetup(transform: (SkyAlphabetSetupConfig) -> SkyAlphabetSetupConfig) {
        _uiState.update { it.copy(setup = transform(it.setup)) }
    }

    fun startNewMatch(skipCalibration: Boolean = false) {
        stopGameLoop()
        gestureProcessor.resetAll()
        postGameTracker.reset()
        targetSteerX = 0.5f
        flapQueued = false
        wordIndex = 0
        val setup = _uiState.value.setup
        val firstWord = if (setup.gameMode == SkyAlphabetMode.WORD_BUILDER) {
            SkyAlphabetPhysics.cvcWords.first()
        } else {
            "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        }
        viewModelScope.launch {
            val best = settingsRepository.getGameBestScore(GameId.SKY_ALPHABET, setup.gameMode.name)
            val clouds = createCloudsForTarget(firstWord.first())
            _uiState.update {
                it.copy(
                    phase = if (skipCalibration) SkyAlphabetPhase.COUNTDOWN else SkyAlphabetPhase.CALIBRATING,
                    countdownSec = 3,
                    flyerX = 0.5f,
                    flyerY = 0.55f,
                    flyerVy = 0f,
                    targetWord = firstWord,
                    letterProgressIndex = 0,
                    score = 0,
                    wordsCleared = 0,
                    timeRemainingSec = 60f,
                    clouds = clouds,
                    bestScore = best,
                    calloutText = null,
                    calibrationProgress = if (skipCalibration) 1f else 0f
                )
            }
            if (skipCalibration) beginCountdown() else startLoop()
        }
    }

    fun skipCalibration() {
        if (_uiState.value.phase == SkyAlphabetPhase.CALIBRATING) beginCountdown()
    }

    fun togglePause() {
        val current = _uiState.value.phase
        if (current == SkyAlphabetPhase.PLAYING) _uiState.update { it.copy(phase = SkyAlphabetPhase.PAUSED) }
        else if (current == SkyAlphabetPhase.PAUSED) _uiState.update { it.copy(phase = SkyAlphabetPhase.PLAYING) }
    }

    fun toggleSound() {
        _uiState.update { it.copy(setup = it.setup.copy(soundEnabled = !it.setup.soundEnabled)) }
    }

    fun onTouchFlap(normX: Float) {
        if (_uiState.value.phase != SkyAlphabetPhase.PLAYING) return
        targetSteerX = normX.coerceIn(0.12f, 0.88f)
        flapQueued = true
    }

    fun onPoseDetected(pose: PoseSnapshot?) {
        val nowMs = System.currentTimeMillis()
        val state = _uiState.value
        _uiState.update { it.copy(p1Pose = pose) }

        when (state.phase) {
            SkyAlphabetPhase.CALIBRATING -> {
                val res = gestureProcessor.updateCalibration(pose, nowMs)
                _uiState.update { it.copy(calibrationProgress = res.progress, calibrationHint = res.hint) }
                if (res.completed) beginCountdown()
            }
            SkyAlphabetPhase.PLAYING -> {
                val input = gestureProcessor.processInput(pose, nowMs) ?: return
                targetSteerX = input.steerX
                if (input.flapped) flapQueued = true
            }
            SkyAlphabetPhase.GAME_OVER -> {
                if (state.setup.handsFreeMenuNav) {
                    val post = postGameTracker.update(pose, nowMs, allowOverhead = true, allowExitHome = true, handsFreeMode = true)
                    if (post.overheadConfirmed) startNewMatch(skipCalibration = true)
                    else if (post.exitHomeConfirmed) {
                        stopGameLoop()
                        _exitHomeEvents.tryEmit(Unit)
                    }
                }
            }
            else -> Unit
        }
    }

    private fun beginCountdown() {
        countdownJob?.cancel()
        _uiState.update { it.copy(phase = SkyAlphabetPhase.COUNTDOWN, countdownSec = 3) }
        countdownJob = viewModelScope.launch {
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(countdownSec = sec) }
                if (_uiState.value.setup.soundEnabled) soundEngine.playCountdownTick(sec == 1)
                delay(850L)
            }
            _uiState.update { it.copy(phase = SkyAlphabetPhase.PLAYING, calloutText = "FLAP TO FLY!") }
            startLoop()
        }
    }

    private fun startLoop() {
        if (loopJob?.isActive == true) return
        loopJob = viewModelScope.launch {
            while (isActive) {
                delay(16L)
                tick(0.016f)
            }
        }
    }

    private fun tick(dtSec: Float) {
        val s = _uiState.value
        if (s.phase != SkyAlphabetPhase.PLAYING) return

        val flapped = flapQueued
        flapQueued = false
        val (nx, ny, nvy) = SkyAlphabetPhysics.stepFlyer(s.flyerX, s.flyerY, s.flyerVy, targetSteerX, flapped, dtSec)

        val targetChar = s.targetWord.getOrElse(s.letterProgressIndex) { 'A' }
        var score = s.score
        var progressIdx = s.letterProgressIndex
        var word = s.targetWord
        var wordsCleared = s.wordsCleared
        var callout = s.calloutText
        var clouds = s.clouds.map { c ->
            var cx = c.x + c.vx * dtSec
            var cvx = c.vx
            if (cx < 0.14f || cx > 0.86f) {
                cvx = -cvx
                cx = cx.coerceIn(0.14f, 0.86f)
            }
            c.copy(x = cx, vx = cvx)
        }

        val hitCloud = clouds.firstOrNull { SkyAlphabetPhysics.isCloudHit(nx, ny, it) && it.letter == targetChar }
        if (hitCloud != null) {
            score += 100
            progressIdx++
            if (s.setup.soundEnabled) soundEngine.playTennisHit(true)
            if (progressIdx >= word.length) {
                wordsCleared++
                score += 200
                if (s.setup.gameMode == SkyAlphabetMode.WORD_BUILDER) {
                    wordIndex = (wordIndex + 1) % SkyAlphabetPhysics.cvcWords.size
                    word = SkyAlphabetPhysics.cvcWords[wordIndex]
                }
                progressIdx = 0
                callout = "GREAT JOB! +200"
                if (s.setup.soundEnabled) soundEngine.playStrikeFanfare()
            } else {
                callout = "FOUND '$targetChar'!"
            }
            clouds = createCloudsForTarget(word.getOrElse(progressIdx) { 'A' })
        }

        val nextTime = (s.timeRemainingSec - dtSec).coerceAtLeast(0f)
        if (nextTime <= 0f) {
            val best = maxOf(s.bestScore, score)
            _uiState.update {
                it.copy(
                    phase = SkyAlphabetPhase.GAME_OVER,
                    score = score,
                    wordsCleared = wordsCleared,
                    timeRemainingSec = 0f,
                    bestScore = best,
                    calloutText = "SKY HUNT COMPLETE!"
                )
            }
            if (s.setup.soundEnabled) soundEngine.playCourtMatchVictory()
            viewModelScope.launch {
                settingsRepository.updateGameBestScore(GameId.SKY_ALPHABET, s.setup.gameMode.name, score)
            }
        } else {
            _uiState.update {
                it.copy(
                    flyerX = nx,
                    flyerY = ny,
                    flyerVy = nvy,
                    targetWord = word,
                    letterProgressIndex = progressIdx,
                    score = score,
                    wordsCleared = wordsCleared,
                    timeRemainingSec = nextTime,
                    clouds = clouds,
                    calloutText = callout
                )
            }
        }
    }

    private fun createCloudsForTarget(target: Char): List<LetterCloud> {
        val distractors = ('A'..'Z').filter { it != target }.shuffled(random).take(2)
        val letters = (listOf(target) + distractors).shuffled(random)
        return letters.mapIndexed { idx, ch ->
            LetterCloud(
                id = nextCloudId++,
                letter = ch,
                x = 0.22f + idx * 0.28f,
                y = 0.26f + random.nextFloat() * 0.44f,
                vx = (if (idx % 2 == 0) 1f else -1f) * 0.08f
            )
        }
    }

    fun stopGameLoop() {
        loopJob?.cancel(); loopJob = null
        countdownJob?.cancel(); countdownJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopGameLoop()
        soundEngine.release()
    }
}
