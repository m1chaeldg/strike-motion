package com.kodersoft.games.quiverquest

import android.app.Application
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kodersoft.core.audio.ArcadeSoundEngine
import com.kodersoft.core.data.SettingsRepository
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.PostGameGestureTracker
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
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

class QuiverQuestViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val gestureProcessor = QuiverQuestGestureProcessor()
    private val postGameTracker = PostGameGestureTracker()
    private val random = Random(System.currentTimeMillis())

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings()
    )

    private val _uiState = MutableStateFlow(QuiverUiState())
    val uiState: StateFlow<QuiverUiState> = _uiState.asStateFlow()

    private val _liveArFrame = MutableStateFlow<ImageBitmap?>(null)
    val liveArFrame: StateFlow<ImageBitmap?> = _liveArFrame.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var countdownJob: Job? = null
    private var nextId = 1L
    private var spawnAcc = 0f

    fun updateSetup(transform: (QuiverSetupConfig) -> QuiverSetupConfig) {
        _uiState.update { it.copy(setup = transform(it.setup)) }
    }

    fun setArenaAspectRatio(w: Int, h: Int) {
        if (w > 0 && h > 0) _uiState.update { it.copy(aspectRatio = (w.toFloat() / h.toFloat()).coerceIn(0.45f, 2.5f)) }
    }

    fun updateLiveArFrame(frame: ImageBitmap?) { _liveArFrame.value = frame }

    fun applyLobbyCheckedInPlayers(names: List<String>) {
        if (names.isEmpty()) return
        _uiState.update { s ->
            val mode = if (names.size >= 2) QuiverGameMode.BULLSEYE_DUEL_2P else s.setup.gameMode
            s.copy(
                setup = s.setup.copy(
                    player1Name = names.firstOrNull()?.takeIf { it.isNotBlank() } ?: s.setup.player1Name,
                    player2Name = names.getOrNull(1)?.takeIf { it.isNotBlank() } ?: s.setup.player2Name,
                    gameMode = mode
                )
            )
        }
    }

    fun startNewMatch(skipCalibration: Boolean = false) {
        stopGameLoop()
        gestureProcessor.resetAll()
        postGameTracker.reset()
        spawnAcc = 1.0f
        val setup = _uiState.value.setup
        viewModelScope.launch {
            val best = settingsRepository.getGameBestScore(GameId.QUIVER_QUEST, setup.gameMode.name)
            _uiState.update {
                it.copy(
                    phase = if (skipCalibration) QuiverPhase.COUNTDOWN else QuiverPhase.CALIBRATING,
                    countdownSec = 3,
                    elapsedSec = 0f,
                    timeRemainingSec = QuiverQuestPhysics.DURATION_SEC,
                    windX = (random.nextFloat() - 0.5f) * 0.4f,
                    p1Score = 0,
                    p2Score = 0,
                    p1Hits = 0,
                    bestScore = best,
                    targets = emptyList(),
                    arrows = emptyList(),
                    reticles = emptyList(),
                    calibrationProgress = if (skipCalibration) 1f else 0f
                )
            }
            if (skipCalibration) beginCountdown() else startLoop()
        }
    }

    fun skipCalibration() {
        if (_uiState.value.phase == QuiverPhase.CALIBRATING) beginCountdown()
    }

    fun togglePause() {
        _uiState.update { s ->
            when (s.phase) {
                QuiverPhase.PLAYING -> s.copy(phase = QuiverPhase.PAUSED)
                QuiverPhase.PAUSED -> s.copy(phase = QuiverPhase.PLAYING)
                else -> s
            }
        }
    }

    fun toggleSound() { _uiState.update { it.copy(setup = it.setup.copy(soundEnabled = !it.setup.soundEnabled)) } }

    fun toggleBackdrop() {
        _uiState.update { s ->
            val next = if (s.setup.backdrop == QuiverBackdrop.FOREST_RANGE) QuiverBackdrop.LIVE_AR else QuiverBackdrop.FOREST_RANGE
            s.copy(setup = s.setup.copy(backdrop = next))
        }
    }

    fun stopGameLoop() {
        loopJob?.cancel(); loopJob = null
        countdownJob?.cancel(); countdownJob = null
        _liveArFrame.value = null
    }

    fun onTouchShoot(normX: Float, normY: Float) {
        val state = _uiState.value
        if (state.phase != QuiverPhase.PLAYING) return
        val slot = if (state.setup.gameMode == QuiverGameMode.BULLSEYE_DUEL_2P && normX >= 0.5f) 1 else 0
        fireArrow(slot, normX.coerceIn(0.05f, 0.95f), normY.coerceIn(0.08f, 0.92f), tension = 0.85f)
    }

    private fun fireArrow(slot: Int, x: Float, y: Float, tension: Float) {
        val state = _uiState.value
        val arrow = FlyingArrow(
            id = nextId++,
            ownerSlot = slot,
            x = x,
            y = y,
            z = QuiverQuestPhysics.ARROW_START_Z,
            speedZ = QuiverQuestPhysics.arrowSpeedZForTension(tension),
            windDriftX = state.windX * 0.08f,
            gravityDropY = 0.06f * (1.2f - tension)
        )
        _uiState.update { it.copy(arrows = it.arrows + arrow) }
        if (state.setup.soundEnabled) soundEngine.playRollRelease()
    }

    fun onPoseDetected(p1Pose: PoseSnapshot?, p2Pose: PoseSnapshot? = null) {
        val state = _uiState.value
        val nowMs = System.currentTimeMillis()
        val is2P = state.setup.gameMode == QuiverGameMode.BULLSEYE_DUEL_2P

        if (state.phase == QuiverPhase.CALIBRATING) {
            val calib = gestureProcessor.updateCalibration(p1Pose, p2Pose, is2P, nowMs)
            _uiState.update { it.copy(p1Pose = p1Pose, p2Pose = p2Pose, calibrationProgress = calib.progress, calibrationHint = calib.hint) }
            if (calib.completed) {
                if (state.setup.soundEnabled) soundEngine.playCalibrationSuccess()
                beginCountdown()
            }
            return
        }

        if (state.phase == QuiverPhase.GAME_OVER && state.setup.handsFreeMenuNav) {
            val post = postGameTracker.update(p1Pose, nowMs, allowOverhead = true, allowExitHome = true, handsFreeMode = true)
            if (post.overheadConfirmed) { startNewMatch(skipCalibration = true); return }
            if (post.exitHomeConfirmed) { stopGameLoop(); _exitHomeEvents.tryEmit(Unit); return }
        }

        val u1 = gestureProcessor.processBow(p1Pose, 0, state.aspectRatio, nowMs)
        val u2 = if (is2P) gestureProcessor.processBow(p2Pose, 1, state.aspectRatio, nowMs) else QuiverQuestGestureProcessor.BowUpdate(null)
        val reticles = listOfNotNull(u1.reticle, u2.reticle)
        _uiState.update { it.copy(p1Pose = p1Pose, p2Pose = p2Pose, reticles = reticles) }

        if (state.phase == QuiverPhase.PLAYING) {
            if (u1.reticle != null && u1.releasedTension != null) {
                fireArrow(0, u1.reticle.x, u1.reticle.y, u1.releasedTension)
            }
            if (u2.reticle != null && u2.releasedTension != null) {
                fireArrow(1, u2.reticle.x, u2.reticle.y, u2.releasedTension)
            }
        }
    }

    private fun beginCountdown() {
        countdownJob?.cancel()
        if (loopJob == null) startLoop()
        countdownJob = viewModelScope.launch {
            _uiState.update { it.copy(phase = QuiverPhase.COUNTDOWN, countdownSec = 3) }
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(countdownSec = sec) }
                if (_uiState.value.setup.soundEnabled) soundEngine.playCountdownTick(sec <= 1)
                delay(750L)
            }
            _uiState.update { it.copy(phase = QuiverPhase.PLAYING, countdownSec = 0) }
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
                if (_uiState.value.phase == QuiverPhase.PLAYING) stepPhysics(dt)
            }
        }
    }

    private fun stepPhysics(dt: Float) {
        val current = _uiState.value
        val nextElapsed = current.elapsedSec + dt
        val nextRem = (current.timeRemainingSec - dt).coerceAtLeast(0f)

        val targets = current.targets.map { t ->
            var nx = t.x + t.vx * dt
            var nvx = t.vx
            if (nx < 0.12f || nx > 0.88f) {
                nvx = -nvx
                nx = nx.coerceIn(0.12f, 0.88f)
            }
            t.copy(x = nx, vx = nvx)
        }.toMutableList()

        var p1Score = current.p1Score
        var p2Score = current.p2Score
        var p1Hits = current.p1Hits

        val remainingArrows = mutableListOf<FlyingArrow>()
        for (arrow in current.arrows) {
            val adv = QuiverQuestPhysics.advanceArrow(arrow, dt)
            if (adv.z <= 0f) {
                val hitTarget = targets.firstOrNull { tgt ->
                    QuiverQuestPhysics.evaluateHitScore(adv.x, adv.y, tgt, current.aspectRatio) > 0
                }
                if (hitTarget != null) {
                    val pts = QuiverQuestPhysics.evaluateHitScore(adv.x, adv.y, hitTarget, current.aspectRatio)
                    if (adv.ownerSlot == 0) {
                        p1Score += pts
                        p1Hits++
                    } else {
                        p2Score += pts
                    }
                    targets.remove(hitTarget)
                    if (current.setup.soundEnabled) soundEngine.playBalloonPop(if (pts >= 35) 5 else 2)
                }
            } else {
                remainingArrows.add(adv)
            }
        }

        val isBalloon = current.setup.gameMode == QuiverGameMode.BALLOON_BLITZ
        spawnAcc += dt
        if (spawnAcc >= 1.0f && targets.size < 5) {
            spawnAcc = 0f
            val colors = listOf(ArcadeCoral, ArcadeAqua, ArcadeGold, ArcadeMint)
            val r = QuiverQuestPhysics.targetRadiusForElapsed(nextElapsed, isBalloon)
            val speed = (0.08f + (nextElapsed / 60f) * 0.14f) * (if (random.nextBoolean()) 1f else -1f)
            targets.add(
                ArcheryTarget(
                    id = nextId++,
                    ownerSlot = 0,
                    x = 0.18f + random.nextFloat() * 0.64f,
                    y = 0.24f + random.nextFloat() * 0.50f,
                    vx = speed,
                    radiusSh = r,
                    isBalloon = isBalloon,
                    color = colors[random.nextInt(colors.size)]
                )
            )
        }

        _uiState.update {
            it.copy(
                elapsedSec = nextElapsed,
                timeRemainingSec = nextRem,
                p1Score = p1Score,
                p2Score = p2Score,
                p1Hits = p1Hits,
                targets = targets,
                arrows = remainingArrows
            )
        }

        if (nextRem <= 0f) finishMatch()
    }

    private fun finishMatch() {
        stopGameLoop()
        val s = _uiState.value
        val top = maxOf(s.p1Score, s.p2Score)
        val best = maxOf(s.bestScore, top)
        _uiState.update { it.copy(phase = QuiverPhase.GAME_OVER, bestScore = best) }
        if (s.setup.soundEnabled) soundEngine.playCourtMatchVictory()
        viewModelScope.launch {
            settingsRepository.updateGameBestScore(GameId.QUIVER_QUEST, s.setup.gameMode.name, top)
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopGameLoop()
        soundEngine.release()
    }
}
