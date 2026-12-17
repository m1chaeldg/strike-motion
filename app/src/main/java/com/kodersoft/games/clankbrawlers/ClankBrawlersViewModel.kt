package com.kodersoft.games.clankbrawlers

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
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin

class ClankBrawlersViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val gestureProcessor = ClankBrawlersGestureProcessor()
    private val postGameTracker = PostGameGestureTracker()

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings()
    )

    private val _uiState = MutableStateFlow(ClankUiState())
    val uiState: StateFlow<ClankUiState> = _uiState.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var countdownJob: Job? = null
    private var nextId = 1L
    private var elapsed = 0f

    fun updateSetup(transform: (ClankSetupConfig) -> ClankSetupConfig) {
        _uiState.update { it.copy(setup = transform(it.setup)) }
    }

    fun setArenaAspectRatio(w: Int, h: Int) {
        if (w > 0 && h > 0) _uiState.update { it.copy(aspectRatio = (w.toFloat() / h.toFloat()).coerceIn(0.45f, 2.5f)) }
    }

    fun startNewMatch(skipCalibration: Boolean = false) {
        stopGameLoop()
        gestureProcessor.resetAll()
        postGameTracker.reset()
        elapsed = 0f
        val setup = _uiState.value.setup
        viewModelScope.launch {
            val best = settingsRepository.getGameBestScore(GameId.CLANK_BRAWLERS, setup.gameMode.name)
            _uiState.update {
                it.copy(
                    phase = if (skipCalibration) ClankPhase.COUNTDOWN else ClankPhase.CALIBRATING,
                    countdownSec = 3,
                    round = 1,
                    hazard = ClankHazard.NONE,
                    p1Wins = 0,
                    p2Wins = 0,
                    bestScore = best,
                    bot1 = ClankRobot(0, 0.28f, 0.68f),
                    bot2 = ClankRobot(1, 0.72f, 0.68f),
                    ballX = 0.5f,
                    ballY = 0.55f,
                    ballVx = 0f,
                    ballVy = 0f,
                    sparks = emptyList(),
                    koBanner = null,
                    calibrationProgress = if (skipCalibration) 1f else 0f
                )
            }
            if (skipCalibration) beginCountdown() else startLoop()
        }
    }

    fun skipCalibration() {
        if (_uiState.value.phase == ClankPhase.CALIBRATING) beginCountdown()
    }

    fun togglePause() {
        _uiState.update { s ->
            when (s.phase) {
                ClankPhase.PLAYING -> s.copy(phase = ClankPhase.PAUSED)
                ClankPhase.PAUSED -> s.copy(phase = ClankPhase.PLAYING)
                else -> s
            }
        }
    }

    fun toggleSound() { _uiState.update { it.copy(setup = it.setup.copy(soundEnabled = !it.setup.soundEnabled)) } }

    fun stopGameLoop() {
        loopJob?.cancel(); loopJob = null
        countdownJob?.cancel(); countdownJob = null
    }

    fun onTouchPunch(normX: Float) {
        val s = _uiState.value
        if (s.phase != ClankPhase.PLAYING) return
        val dir = if (normX > s.bot1.x) 0.22f else -0.22f
        _uiState.update {
            it.copy(
                bot1 = it.bot1.copy(
                    leanVx = dir,
                    targetRightAngleRad = if (dir > 0f) -0.15f else -2.9f,
                    targetLeftAngleRad = if (dir > 0f) 0.15f else -3.0f
                )
            )
        }
    }

    fun onPoseDetected(p1Pose: PoseSnapshot?, p2Pose: PoseSnapshot? = null) {
        val state = _uiState.value
        val nowMs = System.currentTimeMillis()
        if (state.phase == ClankPhase.CALIBRATING) {
            val calib = gestureProcessor.updateCalibration(p1Pose, nowMs)
            _uiState.update { it.copy(p1Pose = p1Pose, p2Pose = p2Pose, calibrationProgress = calib.progress, calibrationHint = calib.hint) }
            if (calib.completed) {
                if (state.setup.soundEnabled) soundEngine.playCalibrationSuccess()
                beginCountdown()
            }
            return
        }
        if (state.phase == ClankPhase.GAME_OVER && state.setup.handsFreeMenuNav) {
            val post = postGameTracker.update(p1Pose, nowMs, allowOverhead = true, allowExitHome = true, handsFreeMode = true)
            if (post.overheadConfirmed) { startNewMatch(skipCalibration = true); return }
            if (post.exitHomeConfirmed) { stopGameLoop(); _exitHomeEvents.tryEmit(Unit); return }
        }
        val c1 = gestureProcessor.extractControl(p1Pose, 0, nowMs)
        val c2 = gestureProcessor.extractControl(p2Pose, 1, nowMs)
        _uiState.update { s ->
            val b1 = if (c1 != null) s.bot1.copy(targetLeftAngleRad = c1.leftAngleRad, targetRightAngleRad = c1.rightAngleRad, leanVx = c1.leanVx) else s.bot1
            val b2 = if (c2 != null) s.bot2.copy(targetLeftAngleRad = c2.leftAngleRad, targetRightAngleRad = c2.rightAngleRad, leanVx = c2.leanVx) else s.bot2
            s.copy(p1Pose = p1Pose, p2Pose = p2Pose, bot1 = b1, bot2 = b2)
        }
    }

    private fun beginCountdown() {
        countdownJob?.cancel()
        if (loopJob == null) startLoop()
        countdownJob = viewModelScope.launch {
            _uiState.update { it.copy(phase = ClankPhase.COUNTDOWN, countdownSec = 3) }
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(countdownSec = sec) }
                if (_uiState.value.setup.soundEnabled) soundEngine.playCountdownTick(sec <= 1)
                delay(750L)
            }
            _uiState.update { it.copy(phase = ClankPhase.PLAYING, countdownSec = 0) }
        }
    }

    private fun startLoop() {
        loopJob?.cancel()
        loopJob = viewModelScope.launch {
            var lastNs = System.nanoTime()
            while (isActive) {
                delay(16L)
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.005f, 0.05f)
                lastNs = nowNs
                if (_uiState.value.phase == ClankPhase.PLAYING) stepPhysics(dt)
            }
        }
    }

    private fun stepPhysics(dt: Float) {
        elapsed += dt
        val s = _uiState.value
        val conveyorPush = if (s.hazard == ClankHazard.CONVEYOR) 0.07f * sin(elapsed * 1.4f) else 0f

        var b1 = s.bot1.copy(
            x = (s.bot1.x + (s.bot1.leanVx + conveyorPush) * dt).coerceIn(0.10f, 0.90f),
            leftArmAngleRad = ClankBrawlersPhysics.stepSpringArmAngle(s.bot1.leftArmAngleRad, s.bot1.targetLeftAngleRad, dt),
            rightArmAngleRad = ClankBrawlersPhysics.stepSpringArmAngle(s.bot1.rightArmAngleRad, s.bot1.targetRightAngleRad, dt)
        )

        // AI Bot 2 if no P2 pose
        var b2 = if (s.p2Pose == null) {
            val aiVx = if (s.bot2.x > b1.x + 0.16f) -0.14f else if (s.bot2.x < b1.x + 0.08f) 0.14f else 0f
            val swing = -2.8f + sin(elapsed * 4.5f) * 0.6f
            s.bot2.copy(
                x = (s.bot2.x + (aiVx + conveyorPush) * dt).coerceIn(0.10f, 0.90f),
                leftArmAngleRad = ClankBrawlersPhysics.stepSpringArmAngle(s.bot2.leftArmAngleRad, swing, dt),
                rightArmAngleRad = ClankBrawlersPhysics.stepSpringArmAngle(s.bot2.rightArmAngleRad, swing, dt)
            )
        } else {
            s.bot2.copy(
                x = (s.bot2.x + (s.bot2.leanVx + conveyorPush) * dt).coerceIn(0.10f, 0.90f),
                leftArmAngleRad = ClankBrawlersPhysics.stepSpringArmAngle(s.bot2.leftArmAngleRad, s.bot2.targetLeftAngleRad, dt),
                rightArmAngleRad = ClankBrawlersPhysics.stepSpringArmAngle(s.bot2.rightArmAngleRad, s.bot2.targetRightAngleRad, dt)
            )
        }

        val sparks = s.sparks.mapNotNull { sp -> if (sp.ageSec + dt > 0.35f) null else sp.copy(ageSec = sp.ageSec + dt) }.toMutableList()

        if (s.setup.gameMode == ClankGameMode.BOT_SOCCER) {
            var bx = s.ballX + s.ballVx * dt
            var by = s.ballY + s.ballVy * dt
            var bvx = s.ballVx * 0.985f
            var bvy = s.ballVy + (if (s.hazard == ClankHazard.LOW_GRAVITY) 0.25f else 0.55f) * dt
            if (by > 0.72f) { by = 0.72f; bvy = -abs(bvy) * 0.75f }
            if (hypot(bx - b1.x, by - b1.y) < 0.08f) { bvx = 0.45f; bvy = -0.35f; if (s.setup.soundEnabled) soundEngine.playBumperBoing() }
            if (hypot(bx - b2.x, by - b2.y) < 0.08f) { bvx = -0.45f; bvy = -0.35f; if (s.setup.soundEnabled) soundEngine.playBumperBoing() }

            if (bx <= 0.05f || bx >= 0.95f) {
                val p1Scored = bx >= 0.95f
                awardRound(if (p1Scored) 1 else 2, if (p1Scored) "${s.setup.player1Name} GOAL!" else "${s.setup.player2Name} GOAL!")
                return
            }
            _uiState.update { it.copy(bot1 = b1, bot2 = b2, ballX = bx, ballY = by, ballVx = bvx, ballVy = bvy, sparks = sparks) }
            return
        }

        // Brawl head-button smash checks
        val p1Fists = listOf(
            ClankBrawlersPhysics.fistPosition(b1, false, s.aspectRatio),
            ClankBrawlersPhysics.fistPosition(b1, true, s.aspectRatio)
        )
        val p2Fists = listOf(
            ClankBrawlersPhysics.fistPosition(b2, false, s.aspectRatio),
            ClankBrawlersPhysics.fistPosition(b2, true, s.aspectRatio)
        )

        if (p1Fists.any { (fx, fy) -> ClankBrawlersPhysics.hitsHeadButton(fx, fy, b2, s.aspectRatio) }) {
            b2 = b2.copy(hp = (b2.hp - 34).coerceAtLeast(0))
            sparks.add(ClankSpark(nextId++, b2.x, b2.y - ClankBrawlersPhysics.HEAD_BUTTON_OFFSET_SH))
            if (s.setup.soundEnabled) soundEngine.playPinCrash(4)
        }
        if (p2Fists.any { (fx, fy) -> ClankBrawlersPhysics.hitsHeadButton(fx, fy, b1, s.aspectRatio) }) {
            b1 = b1.copy(hp = (b1.hp - 34).coerceAtLeast(0))
            sparks.add(ClankSpark(nextId++, b1.x, b1.y - ClankBrawlersPhysics.HEAD_BUTTON_OFFSET_SH))
            if (s.setup.soundEnabled) soundEngine.playPinCrash(4)
        }

        _uiState.update { it.copy(bot1 = b1, bot2 = b2, sparks = sparks) }

        if (b2.hp <= 0) {
            awardRound(1, "${s.setup.player1Name} KNOCKOUT!")
        } else if (b1.hp <= 0) {
            awardRound(2, "${s.setup.player2Name} KNOCKOUT!")
        }
    }

    private fun awardRound(winnerSlot: Int, banner: String) {
        val s = _uiState.value
        val n1 = s.p1Wins + if (winnerSlot == 1) 1 else 0
        val n2 = s.p2Wins + if (winnerSlot == 2) 1 else 0
        val crowned = n1 >= s.setup.gameMode.winsToCrown || n2 >= s.setup.gameMode.winsToCrown
        if (s.setup.soundEnabled) soundEngine.playStrikeFanfare()

        _uiState.update {
            it.copy(
                phase = if (crowned) ClankPhase.GAME_OVER else ClankPhase.KO_SLOWMO,
                p1Wins = n1,
                p2Wins = n2,
                koBanner = banner
            )
        }

        if (crowned) {
            val scoreMetric = maxOf(n1, n2) * 100
            viewModelScope.launch {
                settingsRepository.updateGameBestScore(GameId.CLANK_BRAWLERS, s.setup.gameMode.name, scoreMetric)
            }
        } else {
            countdownJob?.cancel()
            countdownJob = viewModelScope.launch {
                delay(1800L)
                val nextRound = s.round + 1
                _uiState.update {
                    it.copy(
                        round = nextRound,
                        hazard = ClankBrawlersPhysics.hazardForRound(nextRound),
                        bot1 = ClankRobot(0, 0.28f, 0.68f),
                        bot2 = ClankRobot(1, 0.72f, 0.68f),
                        ballX = 0.5f,
                        ballY = 0.55f,
                        ballVx = 0f,
                        ballVy = 0f,
                        koBanner = null
                    )
                }
                beginCountdown()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopGameLoop()
        soundEngine.release()
    }
}
