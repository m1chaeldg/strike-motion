package com.kodersoft.games.sketchinvaders

import android.app.Application
import androidx.compose.ui.graphics.ImageBitmap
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

class SketchInvadersViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val gestureProcessor = SketchInvadersGestureProcessor()
    private val postGameTracker = PostGameGestureTracker()
    private val random = Random(System.currentTimeMillis())

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings()
    )

    private val _uiState = MutableStateFlow(SketchUiState())
    val uiState: StateFlow<SketchUiState> = _uiState.asStateFlow()

    private val _liveArFrame = MutableStateFlow<ImageBitmap?>(null)
    val liveArFrame: StateFlow<ImageBitmap?> = _liveArFrame.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var countdownJob: Job? = null
    private var nextId = 1L
    private var fireAcc = 0f
    private var enemyFireAcc = 0f

    fun updateSetup(transform: (SketchSetupConfig) -> SketchSetupConfig) {
        _uiState.update { it.copy(setup = transform(it.setup)) }
    }

    fun setArenaAspectRatio(w: Int, h: Int) {
        if (w > 0 && h > 0) _uiState.update { it.copy(aspectRatio = (w.toFloat() / h.toFloat()).coerceIn(0.45f, 2.5f)) }
    }

    fun updateLiveArFrame(frame: ImageBitmap?) { _liveArFrame.value = frame }

    fun startNewMatch(skipCalibration: Boolean = false) {
        stopGameLoop()
        gestureProcessor.resetAll()
        postGameTracker.reset()
        fireAcc = 0f
        enemyFireAcc = 0f
        val setup = _uiState.value.setup
        val wave1 = SketchInvadersPhysics.buildWave(1, setup.gameMode == SketchGameMode.BOSS_RUSH)
        viewModelScope.launch {
            val best = settingsRepository.getGameBestScore(GameId.SKETCH_INVADERS, setup.gameMode.name)
            _uiState.update {
                it.copy(
                    phase = if (skipCalibration) SketchPhase.COUNTDOWN else SketchPhase.CALIBRATING,
                    countdownSec = 3,
                    wave = 1,
                    lives = 5,
                    score = 0,
                    bestScore = best,
                    ships = if (setup.gameMode == SketchGameMode.COOP_2P) listOf(SketchShip(0, 0.3f), SketchShip(1, 0.7f)) else listOf(SketchShip(0, 0.5f)),
                    bullets = emptyList(),
                    enemies = wave1,
                    calibrationProgress = if (skipCalibration) 1f else 0f
                )
            }
            if (skipCalibration) beginCountdown() else startLoop()
        }
    }

    fun skipCalibration() {
        if (_uiState.value.phase == SketchPhase.CALIBRATING) beginCountdown()
    }

    fun togglePause() {
        _uiState.update { s ->
            when (s.phase) {
                SketchPhase.PLAYING -> s.copy(phase = SketchPhase.PAUSED)
                SketchPhase.PAUSED -> s.copy(phase = SketchPhase.PLAYING)
                else -> s
            }
        }
    }

    fun toggleSound() { _uiState.update { it.copy(setup = it.setup.copy(soundEnabled = !it.setup.soundEnabled)) } }

    fun toggleBackdrop() {
        _uiState.update { s ->
            val next = if (s.setup.backdrop == SketchBackdrop.NOTEBOOK) SketchBackdrop.LIVE_AR else SketchBackdrop.NOTEBOOK
            s.copy(setup = s.setup.copy(backdrop = next))
        }
    }

    fun stopGameLoop() {
        loopJob?.cancel(); loopJob = null
        countdownJob?.cancel(); countdownJob = null
        _liveArFrame.value = null
    }

    fun onTouchControl(normX: Float) {
        val state = _uiState.value
        if (state.phase != SketchPhase.PLAYING) return
        val x = normX.coerceIn(0.08f, 0.92f)
        val bullet = SketchBullet(nextId++, 0, x, 0.80f, vy = -0.85f)
        _uiState.update {
            it.copy(
                ships = listOf(SketchShip(0, x, isFiring = true)),
                bullets = it.bullets + bullet
            )
        }
        if (state.setup.soundEnabled) soundEngine.playLaserShoot()
    }

    fun onPoseDetected(p1Pose: PoseSnapshot?, p2Pose: PoseSnapshot? = null) {
        val state = _uiState.value
        val nowMs = System.currentTimeMillis()
        val is2P = state.setup.gameMode == SketchGameMode.COOP_2P

        if (state.phase == SketchPhase.CALIBRATING) {
            val calib = gestureProcessor.updateCalibration(p1Pose, p2Pose, is2P, nowMs)
            _uiState.update { it.copy(p1Pose = p1Pose, p2Pose = p2Pose, calibrationProgress = calib.progress, calibrationHint = calib.hint) }
            if (calib.completed) {
                if (state.setup.soundEnabled) soundEngine.playCalibrationSuccess()
                beginCountdown()
            }
            return
        }

        if (state.phase == SketchPhase.GAME_OVER && state.setup.handsFreeMenuNav) {
            val post = postGameTracker.update(p1Pose, nowMs, allowOverhead = true, allowExitHome = true, handsFreeMode = true)
            if (post.overheadConfirmed) { startNewMatch(skipCalibration = true); return }
            if (post.exitHomeConfirmed) { stopGameLoop(); _exitHomeEvents.tryEmit(Unit); return }
        }

        val s1 = gestureProcessor.extractShip(p1Pose, 0, is2P, nowMs)
        val s2 = if (is2P) gestureProcessor.extractShip(p2Pose, 1, true, nowMs) else null
        val ships = listOfNotNull(s1, s2).ifEmpty { state.ships }
        _uiState.update { it.copy(p1Pose = p1Pose, p2Pose = p2Pose, ships = ships) }
    }

    private fun beginCountdown() {
        countdownJob?.cancel()
        if (loopJob == null) startLoop()
        countdownJob = viewModelScope.launch {
            _uiState.update { it.copy(phase = SketchPhase.COUNTDOWN, countdownSec = 3) }
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(countdownSec = sec) }
                if (_uiState.value.setup.soundEnabled) soundEngine.playCountdownTick(sec <= 1)
                delay(750L)
            }
            _uiState.update { it.copy(phase = SketchPhase.PLAYING, countdownSec = 0) }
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
                if (_uiState.value.phase == SketchPhase.PLAYING) stepPhysics(dt)
            }
        }
    }

    private fun stepPhysics(dt: Float) {
        val current = _uiState.value
        val bullets = current.bullets.toMutableList()

        fireAcc += dt
        if (fireAcc >= 0.24f) {
            fireAcc = 0f
            current.ships.filter { it.isFiring }.forEach { ship ->
                bullets.add(SketchBullet(nextId++, ship.slot, ship.x, ship.y - 0.05f, vy = if (ship.isMegaBeam) -1.15f else -0.85f, isMega = ship.isMegaBeam))
                if (current.setup.soundEnabled) soundEngine.playLaserShoot()
            }
        }

        val enemies = current.enemies.map { e ->
            var nx = e.x + e.vx * dt
            var nvx = e.vx
            if (nx < 0.10f || nx > 0.90f) {
                nvx = -nvx
                nx = nx.coerceIn(0.10f, 0.90f)
            }
            e.copy(x = nx, vx = nvx)
        }.toMutableList()

        enemyFireAcc += dt
        if (enemyFireAcc >= (1.4f - current.wave * 0.08f).coerceAtLeast(0.55f) && enemies.isNotEmpty()) {
            enemyFireAcc = 0f
            val shooter = enemies[random.nextInt(enemies.size)]
            bullets.add(SketchBullet(nextId++, -1, shooter.x, shooter.y + 0.04f, vy = 0.45f, isEnemy = true))
        }

        var score = current.score
        var lives = current.lives
        val nextBullets = mutableListOf<SketchBullet>()

        for (b in bullets) {
            val ny = b.y + b.vy * dt
            if (ny < 0.02f || ny > 0.98f) continue
            if (b.isEnemy) {
                val hitShip = current.ships.any { s ->
                    SketchInvadersPhysics.hitsCircle(b.x, ny, s.x, s.y, SketchInvadersPhysics.SHIP_RADIUS_SH, current.aspectRatio)
                }
                if (hitShip) {
                    lives--
                    if (current.setup.soundEnabled) soundEngine.playPaddleLifeLost()
                } else {
                    nextBullets.add(b.copy(y = ny))
                }
            } else {
                val hitIdx = enemies.indexOfFirst { e ->
                    val r = if (e.isBoss) SketchInvadersPhysics.BOSS_RADIUS_SH else SketchInvadersPhysics.ENEMY_RADIUS_SH
                    SketchInvadersPhysics.hitsCircle(b.x, ny, e.x, e.y, r, current.aspectRatio)
                }
                if (hitIdx >= 0) {
                    val tgt = enemies[hitIdx]
                    val dmg = if (b.isMega) 2 else 1
                    val remHp = tgt.hp - dmg
                    if (remHp <= 0) {
                        enemies.removeAt(hitIdx)
                        score += if (tgt.isBoss) 250 else 25
                        if (current.setup.soundEnabled) soundEngine.playBrickBreak(3)
                    } else {
                        enemies[hitIdx] = tgt.copy(hp = remHp)
                        if (current.setup.soundEnabled) soundEngine.playBrickHit()
                    }
                } else {
                    nextBullets.add(b.copy(y = ny))
                }
            }
        }

        var wave = current.wave
        val finalEnemies = if (enemies.isEmpty()) {
            wave++
            if (current.setup.soundEnabled) soundEngine.playStageClear()
            SketchInvadersPhysics.buildWave(wave, current.setup.gameMode == SketchGameMode.BOSS_RUSH)
        } else enemies

        _uiState.update {
            it.copy(
                wave = wave,
                lives = lives.coerceAtLeast(0),
                score = score,
                bullets = nextBullets,
                enemies = finalEnemies
            )
        }

        if (lives <= 0) finishMatch()
    }

    private fun finishMatch() {
        stopGameLoop()
        val s = _uiState.value
        val best = maxOf(s.bestScore, s.score)
        _uiState.update { it.copy(phase = SketchPhase.GAME_OVER, bestScore = best) }
        if (s.setup.soundEnabled) soundEngine.playCourtMatchVictory()
        viewModelScope.launch {
            settingsRepository.updateGameBestScore(GameId.SKETCH_INVADERS, s.setup.gameMode.name, s.score)
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopGameLoop()
        soundEngine.release()
    }
}
