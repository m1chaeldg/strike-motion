package com.kodersoft.games.mazechomper

import android.app.Application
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
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

class MazeChomperViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val gestureProcessor = MazeChomperGestureProcessor()
    private val postGameTracker = PostGameGestureTracker()
    private val random = Random(System.currentTimeMillis())

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings()
    )

    private val _uiState = MutableStateFlow(MazeUiState())
    val uiState: StateFlow<MazeUiState> = _uiState.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var countdownJob: Job? = null

    fun updateSetup(transform: (MazeSetupConfig) -> MazeSetupConfig) {
        _uiState.update { it.copy(setup = transform(it.setup)) }
    }

    fun startNewMatch(skipCalibration: Boolean = false) {
        stopGameLoop()
        gestureProcessor.resetAll()
        postGameTracker.reset()
        val setup = _uiState.value.setup
        val (walls, pellets, power) = MazeChomperPhysics.buildDefaultMaze()
        val players = if (setup.gameMode == MazeGameMode.BATTLE_ROYALE) {
            listOf(MazeChomperPlayer(0, 1.5f, 1.5f, MazeDirection.RIGHT), MazeChomperPlayer(1, 11.5f, 7.5f, MazeDirection.LEFT))
        } else {
            listOf(MazeChomperPlayer(0, 1.5f, 1.5f, MazeDirection.RIGHT))
        }
        val ghosts = listOf(
            MazeGhost(1, 6.5f, 3.5f, MazeDirection.LEFT, ArcadeCoral),
            MazeGhost(2, 6.5f, 5.5f, MazeDirection.RIGHT, ArcadeAqua),
            MazeGhost(3, 8.5f, 4.5f, MazeDirection.UP, ArcadeMint)
        )

        viewModelScope.launch {
            val best = settingsRepository.getGameBestScore(GameId.MAZE_CHOMPER, setup.gameMode.name)
            _uiState.update {
                it.copy(
                    phase = if (skipCalibration) MazePhase.COUNTDOWN else MazePhase.CALIBRATING,
                    countdownSec = 3,
                    level = 1,
                    lives = 3,
                    bestScore = best,
                    walls = walls,
                    pellets = pellets,
                    powerPellets = power,
                    players = players,
                    ghosts = ghosts,
                    calibrationProgress = if (skipCalibration) 1f else 0f
                )
            }
            if (skipCalibration) beginCountdown() else startLoop()
        }
    }

    fun skipCalibration() {
        if (_uiState.value.phase == MazePhase.CALIBRATING) beginCountdown()
    }

    fun togglePause() {
        _uiState.update { s ->
            when (s.phase) {
                MazePhase.PLAYING -> s.copy(phase = MazePhase.PAUSED)
                MazePhase.PAUSED -> s.copy(phase = MazePhase.PLAYING)
                else -> s
            }
        }
    }

    fun toggleSound() { _uiState.update { it.copy(setup = it.setup.copy(soundEnabled = !it.setup.soundEnabled)) } }

    fun stopGameLoop() {
        loopJob?.cancel(); loopJob = null
        countdownJob?.cancel(); countdownJob = null
    }

    fun onTouchDirection(dir: MazeDirection) {
        _uiState.update { s ->
            val p0 = s.players.firstOrNull()?.copy(dir = dir) ?: return@update s
            s.copy(players = listOf(p0) + s.players.drop(1), activeIndicatorDir = dir)
        }
    }

    fun onTouchJump() {
        _uiState.update { s ->
            val p0 = s.players.firstOrNull() ?: return@update s
            if (p0.jumpCooldownSec > 0f) return@update s
            s.copy(players = listOf(p0.copy(jumpRemainingSec = 0.75f, jumpCooldownSec = 2.0f)) + s.players.drop(1))
        }
    }

    fun onPoseDetected(pose: PoseSnapshot?) {
        val state = _uiState.value
        val nowMs = System.currentTimeMillis()
        if (state.phase == MazePhase.CALIBRATING) {
            val calib = gestureProcessor.updateCalibration(pose, nowMs)
            _uiState.update { it.copy(p1Pose = pose, calibrationProgress = calib.progress, calibrationHint = calib.hint) }
            if (calib.completed) {
                if (state.setup.soundEnabled) soundEngine.playCalibrationSuccess()
                beginCountdown()
            }
            return
        }
        if (state.phase == MazePhase.GAME_OVER && state.setup.handsFreeMenuNav) {
            val post = postGameTracker.update(pose, nowMs, allowOverhead = true, allowExitHome = true, handsFreeMode = true)
            if (post.overheadConfirmed) { startNewMatch(skipCalibration = true); return }
            if (post.exitHomeConfirmed) { stopGameLoop(); _exitHomeEvents.tryEmit(Unit); return }
        }
        val input = gestureProcessor.processInput(pose, nowMs)
        _uiState.update { s ->
            val p0 = s.players.firstOrNull() ?: return@update s.copy(p1Pose = pose)
            val nextDir = input.direction ?: p0.dir
            val nextJump = if (input.jumped && p0.jumpCooldownSec <= 0f) 0.75f else p0.jumpRemainingSec
            val nextCd = if (input.jumped && p0.jumpCooldownSec <= 0f) 2.0f else p0.jumpCooldownSec
            s.copy(
                p1Pose = pose,
                activeIndicatorDir = input.direction ?: s.activeIndicatorDir,
                players = listOf(p0.copy(dir = nextDir, jumpRemainingSec = nextJump, jumpCooldownSec = nextCd)) + s.players.drop(1)
            )
        }
    }

    private fun beginCountdown() {
        countdownJob?.cancel()
        if (loopJob == null) startLoop()
        countdownJob = viewModelScope.launch {
            _uiState.update { it.copy(phase = MazePhase.COUNTDOWN, countdownSec = 3) }
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(countdownSec = sec) }
                if (_uiState.value.setup.soundEnabled) soundEngine.playCountdownTick(sec <= 1)
                delay(750L)
            }
            _uiState.update { it.copy(phase = MazePhase.PLAYING, countdownSec = 0) }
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
                if (_uiState.value.phase == MazePhase.PLAYING) stepPhysics(dt)
            }
        }
    }

    private fun isWall(x: Float, y: Float, walls: Set<Pair<Int, Int>>): Boolean {
        val c = x.toInt().coerceIn(0, MazeChomperPhysics.COLS - 1)
        val r = y.toInt().coerceIn(0, MazeChomperPhysics.ROWS - 1)
        return (c to r) in walls
    }

    private fun stepPhysics(dt: Float) {
        val s = _uiState.value
        val playerSpeed = 4.2f
        val ghostSpeed = MazeChomperPhysics.ghostSpeedForLevel(s.level)
        val pellets = s.pellets.toMutableSet()
        val power = s.powerPellets.toMutableSet()
        var lives = s.lives
        var ghosts = s.ghosts.map { g ->
            val vuln = (g.vulnerableSec - dt).coerceAtLeast(0f)
            val spd = if (vuln > 0f) ghostSpeed * 0.65f else ghostSpeed
            val nx = g.x + g.dir.dx * spd * dt
            val ny = g.y + g.dir.dy * spd * dt
            if (isWall(nx + g.dir.dx * 0.35f, ny + g.dir.dy * 0.35f, s.walls)) {
                val options = MazeDirection.entries.filter { d ->
                    !isWall(g.x + d.dx * 0.55f, g.y + d.dy * 0.55f, s.walls)
                }
                val nextDir = options.randomOrNull(random) ?: g.dir
                g.copy(dir = nextDir, vulnerableSec = vuln)
            } else {
                g.copy(x = nx, y = ny, vulnerableSec = vuln)
            }
        }.toMutableList()

        val nextPlayers = s.players.map { p ->
            val nextJump = (p.jumpRemainingSec - dt).coerceAtLeast(0f)
            val nextCd = (p.jumpCooldownSec - dt).coerceAtLeast(0f)
            val nx = p.x + p.dir.dx * playerSpeed * dt
            val ny = p.y + p.dir.dy * playerSpeed * dt
            val canMove = !isWall(nx + p.dir.dx * 0.32f, ny + p.dir.dy * 0.32f, s.walls)
            val finalX = if (canMove) nx else p.x
            val finalY = if (canMove) ny else p.y
            var score = p.score
            val cell = finalX.toInt() to finalY.toInt()

            if (pellets.remove(cell)) {
                score += 10
                if (s.setup.soundEnabled) soundEngine.playBalloonPop(1)
            }
            if (power.remove(cell)) {
                score += 50
                val dur = MazeChomperPhysics.powerDurationForLevel(s.level)
                ghosts = ghosts.map { it.copy(vulnerableSec = dur) }.toMutableList()
                if (s.setup.soundEnabled) soundEngine.playPowerBoost()
            }

            // Ghost collisions
            val hitGhost = ghosts.firstOrNull { g -> hypot(g.x - finalX, g.y - finalY) < 0.65f }
            var resetPos = false
            if (hitGhost != null && nextJump <= 0f) {
                if (hitGhost.vulnerableSec > 0f) {
                    score += 100
                    val idx = ghosts.indexOf(hitGhost)
                    ghosts[idx] = hitGhost.copy(x = 6.5f, y = 4.5f, vulnerableSec = 0f)
                    if (s.setup.soundEnabled) soundEngine.playBalloonGoldenPop()
                } else {
                    lives--
                    resetPos = true
                    if (s.setup.soundEnabled) soundEngine.playPaddleLifeLost()
                }
            }

            p.copy(
                x = if (resetPos) 1.5f else finalX,
                y = if (resetPos) 1.5f else finalY,
                jumpRemainingSec = nextJump,
                jumpCooldownSec = nextCd,
                score = score
            )
        }

        if (pellets.isEmpty() && power.isEmpty()) {
            val nextLevel = s.level + 1
            val (w2, pel2, pow2) = MazeChomperPhysics.buildDefaultMaze()
            _uiState.update {
                it.copy(
                    level = nextLevel,
                    walls = w2,
                    pellets = pel2,
                    powerPellets = pow2,
                    players = nextPlayers.map { pl -> pl.copy(x = 1.5f, y = 1.5f) },
                    ghosts = ghosts
                )
            }
            if (s.setup.soundEnabled) soundEngine.playStageClear()
            return
        }

        _uiState.update {
            it.copy(
                lives = lives.coerceAtLeast(0),
                pellets = pellets,
                powerPellets = power,
                players = nextPlayers,
                ghosts = ghosts
            )
        }

        if (lives <= 0) finishMatch()
    }

    private fun finishMatch() {
        stopGameLoop()
        val s = _uiState.value
        val top = s.players.maxOfOrNull { it.score } ?: 0
        val best = maxOf(s.bestScore, top)
        _uiState.update { it.copy(phase = MazePhase.GAME_OVER, bestScore = best) }
        if (s.setup.soundEnabled) soundEngine.playCourtMatchVictory()
        viewModelScope.launch {
            settingsRepository.updateGameBestScore(GameId.MAZE_CHOMPER, s.setup.gameMode.name, top)
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopGameLoop()
        soundEngine.release()
    }
}
