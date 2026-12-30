package com.boardverse.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.boardverse.app.audio.SfxType
import com.boardverse.app.audio.SoundManager
import com.boardverse.app.data.database.BoardVerseDatabase
import com.boardverse.app.data.entities.MatchHistoryEntity
import com.boardverse.app.data.entities.SavedMatchEntity
import com.boardverse.app.data.preferences.SettingsDataStore
import com.boardverse.app.data.preferences.UserSettings
import com.boardverse.app.data.repository.BoardVerseRepository
import com.boardverse.app.domain.ai.LudoAiStrategy
import com.boardverse.app.domain.engine.LudoGameEngine
import com.boardverse.app.domain.engine.SnakesAndLaddersEngine
import com.boardverse.app.domain.model.AiDifficulty
import com.boardverse.app.domain.model.AvatarStyle
import com.boardverse.app.domain.model.GameType
import com.boardverse.app.domain.model.LudoEventType
import com.boardverse.app.domain.model.LudoGameState
import com.boardverse.app.domain.model.PlayerColor
import com.boardverse.app.domain.model.PlayerConfig
import com.boardverse.app.domain.model.PlayerStanding
import com.boardverse.app.domain.model.PlayerType
import com.boardverse.app.domain.model.SnakesEventType
import com.boardverse.app.domain.model.SnakesGameState
import com.boardverse.app.domain.rules.LudoBoardMap
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MatchResultSummary(
    val gameType: GameType,
    val winnerName: String,
    val winnerColor: PlayerColor,
    val durationSeconds: Long,
    val totalRolls: Int,
    val standings: List<PlayerStanding>,
    val configsForReplay: List<PlayerConfig>
)

data class ComputedStats(
    val totalGames: Int = 0,
    val ludoMatches: Int = 0,
    val snakesMatches: Int = 0,
    val totalWins: Int = 0,
    val totalLosses: Int = 0,
    val vsAiGames: Int = 0,
    val winPercentage: Int = 0
)

class BoardVerseViewModel(application: Application) : AndroidViewModel(application) {

    private val database = BoardVerseDatabase.getInstance(application)
    private val repository = BoardVerseRepository(database.boardVerseDao())
    private val settingsDataStore = SettingsDataStore(application)
    val soundManager = SoundManager(application)

    private val ludoEngine = LudoGameEngine()
    private val snakesEngine = SnakesAndLaddersEngine()

    val settings: StateFlow<UserSettings> = settingsDataStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    val matchHistory: StateFlow<List<MatchHistoryEntity>> = repository.matchHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedMatches: StateFlow<List<SavedMatchEntity>> = repository.savedMatches
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedGameType = MutableStateFlow(GameType.LUDO)
    val selectedGameType: StateFlow<GameType> = _selectedGameType.asStateFlow()

    private val _setupPlayerCount = MutableStateFlow(2)
    val setupPlayerCount: StateFlow<Int> = _setupPlayerCount.asStateFlow()

    private val _setupSlots = MutableStateFlow(defaultSlots())
    val setupSlots: StateFlow<List<PlayerConfig>> = _setupSlots.asStateFlow()

    private val _ludoState = MutableStateFlow<LudoGameState?>(null)
    val ludoState: StateFlow<LudoGameState?> = _ludoState.asStateFlow()

    private val _snakesState = MutableStateFlow<SnakesGameState?>(null)
    val snakesState: StateFlow<SnakesGameState?> = _snakesState.asStateFlow()

    private val _isRolling = MutableStateFlow(false)
    val isRolling: StateFlow<Boolean> = _isRolling.asStateFlow()

    private val _rollingDicePreview = MutableStateFlow(1)
    val rollingDicePreview: StateFlow<Int> = _rollingDicePreview.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _lastResult = MutableStateFlow<MatchResultSummary?>(null)
    val lastResult: StateFlow<MatchResultSummary?> = _lastResult.asStateFlow()

    private var timerJob: Job? = null
    private var aiJob: Job? = null
    private var activeConfigs: List<PlayerConfig> = emptyList()

    init {
        viewModelScope.launch {
            settings.collect { s ->
                soundManager.sfxEnabled = s.soundEffectsEnabled
                soundManager.musicEnabled = s.backgroundMusicEnabled
                soundManager.vibrationEnabled = s.vibrationEnabled
            }
        }
    }

    private fun defaultSlots(): List<PlayerConfig> = listOf(
        PlayerConfig(0, "Player 1", PlayerColor.RED, PlayerType.HUMAN, AiDifficulty.MEDIUM, AvatarStyle.CROWN),
        PlayerConfig(1, "Bot Green", PlayerColor.GREEN, PlayerType.COMPUTER, AiDifficulty.MEDIUM, AvatarStyle.ROCKET),
        PlayerConfig(2, "Player 3", PlayerColor.YELLOW, PlayerType.HUMAN, AiDifficulty.MEDIUM, AvatarStyle.STAR),
        PlayerConfig(3, "Bot Blue", PlayerColor.BLUE, PlayerType.COMPUTER, AiDifficulty.HARD, AvatarStyle.BOLT)
    )

    fun selectGame(type: GameType) {
        _selectedGameType.value = type
    }

    fun setSetupPlayerCount(count: Int) {
        _setupPlayerCount.value = count.coerceIn(2, 4)
    }

    fun updateSetupSlot(index: Int, transform: (PlayerConfig) -> PlayerConfig) {
        val list = _setupSlots.value.toMutableList()
        if (index in list.indices) {
            list[index] = transform(list[index])
            _setupSlots.value = list
        }
    }

    fun isSetupValid(): Boolean {
        val active = _setupSlots.value.take(_setupPlayerCount.value)
        val namesValid = active.all { it.name.trim().isNotEmpty() }
        val colorsUnique = active.map { it.color }.toSet().size == active.size
        return active.size in 2..4 && namesValid && colorsUnique
    }

    fun startNewMatch(): Boolean {
        if (!isSetupValid()) return false
        val configs = _setupSlots.value.take(_setupPlayerCount.value).map {
            it.copy(name = it.name.trim())
        }
        startMatchWithConfigs(_selectedGameType.value, configs)
        return true
    }

    fun replayLastMatch() {
        val summary = _lastResult.value ?: return
        startMatchWithConfigs(summary.gameType, summary.configsForReplay)
    }

    private fun startMatchWithConfigs(type: GameType, configs: List<PlayerConfig>) {
        cancelLoops()
        _selectedGameType.value = type
        _isPaused.value = false
        _isRolling.value = false
        activeConfigs = configs

        if (type == GameType.LUDO) {
            val initial = ludoEngine.createGame(configs)
            _ludoState.value = initial
            _snakesState.value = null
            persistLudo(initial)
            startTimer(GameType.LUDO)
            maybeScheduleLudoAi()
        } else {
            val initial = snakesEngine.createGame(configs)
            _snakesState.value = initial
            _ludoState.value = null
            persistSnakes(initial)
            startTimer(GameType.SNAKES)
            maybeScheduleSnakesAi()
        }
    }

    fun resumeSavedMatch(gameType: GameType, onLoaded: () -> Unit) {
        viewModelScope.launch {
            cancelLoops()
            _selectedGameType.value = gameType
            _isPaused.value = false
            _isRolling.value = false
            if (gameType == GameType.LUDO) {
                val restored = repository.loadSavedLudo()
                if (restored != null) {
                    activeConfigs = restored.players.map { it.config }
                    _ludoState.value = restored
                    _snakesState.value = null
                    startTimer(GameType.LUDO)
                    maybeScheduleLudoAi()
                    onLoaded()
                }
            } else {
                val restored = repository.loadSavedSnakes()
                if (restored != null) {
                    activeConfigs = restored.players.map { it.config }
                    _snakesState.value = restored
                    _ludoState.value = null
                    startTimer(GameType.SNAKES)
                    maybeScheduleSnakesAi()
                    onLoaded()
                }
            }
        }
    }

    fun discardSavedMatch(gameType: GameType) {
        viewModelScope.launch {
            repository.deleteSavedMatch(gameType)
        }
    }

    fun setPaused(paused: Boolean) {
        _isPaused.value = paused
        if (paused) {
            aiJob?.cancel()
            saveCurrentMatchNow()
        } else {
            if (_selectedGameType.value == GameType.LUDO) maybeScheduleLudoAi()
            else maybeScheduleSnakesAi()
        }
    }

    fun restartCurrentMatch() {
        val configs = activeConfigs.ifEmpty { _setupSlots.value.take(_setupPlayerCount.value) }
        startMatchWithConfigs(_selectedGameType.value, configs)
    }

    fun saveAndExitToHome() {
        saveCurrentMatchNow()
        cancelLoops()
        _isPaused.value = false
    }

    private fun saveCurrentMatchNow() {
        if (_selectedGameType.value == GameType.LUDO) {
            _ludoState.value?.let { persistLudo(it) }
        } else {
            _snakesState.value?.let { persistSnakes(it) }
        }
    }

    // --- LUDO ACTIONS ---

    fun rollLudoDice(fromAi: Boolean = false) {
        val state = _ludoState.value ?: return
        if (state.isFinished || state.awaitingMove || _isRolling.value || _isPaused.value) return
        val current = state.currentPlayer ?: return
        if (!fromAi && current.config.type == PlayerType.COMPUTER) return

        viewModelScope.launch {
            _isRolling.value = true
            soundManager.play(SfxType.DICE_ROLL)
            soundManager.vibrate(25L)
            repeat(6) {
                _rollingDicePreview.value = (1..6).random()
                delay(52L)
            }
            val next = ludoEngine.rollDice(state)
            _ludoState.value = next
            _isRolling.value = false
            next.diceValue?.let { _rollingDicePreview.value = it }

            when (next.lastEvent.type) {
                LudoEventType.ROLLED_SIX -> {
                    soundManager.play(SfxType.SIX_BONUS)
                    soundManager.vibrate(40L)
                }
                LudoEventType.THREE_SIXES_FORFEIT, LudoEventType.NO_LEGAL_MOVES -> {
                    delay(180L)
                }
                else -> Unit
            }

            persistLudo(next)
            // If only 1 legal move for human, keep interactive or let them tap; for AI schedule move
            maybeScheduleLudoAi()
        }
    }

    fun selectLudoToken(tokenIndex: Int, fromAi: Boolean = false) {
        val state = _ludoState.value ?: return
        if (state.isFinished || !state.awaitingMove || _isRolling.value || _isPaused.value) return
        val current = state.currentPlayer ?: return
        if (!fromAi && current.config.type == PlayerType.COMPUTER) return
        if (tokenIndex !in state.legalTokenIndices) return

        val next = ludoEngine.applyMove(state, tokenIndex)
        _ludoState.value = next

        when (next.lastEvent.type) {
            LudoEventType.CAPTURED -> {
                soundManager.play(SfxType.CAPTURE)
                soundManager.vibrate(65L)
            }
            LudoEventType.REACHED_HOME -> {
                soundManager.play(SfxType.LADDER)
                soundManager.vibrate(45L)
            }
            LudoEventType.WON -> {
                soundManager.play(SfxType.WIN)
                soundManager.vibrate(95L)
                onLudoMatchFinished(next)
            }
            else -> {
                soundManager.play(SfxType.TOKEN_MOVE)
                soundManager.vibrate(20L)
            }
        }

        persistLudo(next)
        if (!next.isFinished) maybeScheduleLudoAi()
    }

    private fun maybeScheduleLudoAi() {
        aiJob?.cancel()
        val state = _ludoState.value ?: return
        if (state.isFinished || _isPaused.value) return
        val current = state.currentPlayer ?: return
        if (current.config.type != PlayerType.COMPUTER) return

        aiJob = viewModelScope.launch {
            val delayMs = settings.value.aiDelayMs.toLong()
            if (!state.awaitingMove) {
                delay(delayMs)
                if (!_isPaused.value && _ludoState.value?.currentPlayerIndex == state.currentPlayerIndex) {
                    rollLudoDice(fromAi = true)
                }
            } else {
                delay((delayMs * 0.75f).toLong().coerceAtLeast(220L))
                val latest = _ludoState.value ?: return@launch
                if (!_isPaused.value && latest.awaitingMove &&
                    latest.currentPlayer?.config?.type == PlayerType.COMPUTER
                ) {
                    val choice = LudoAiStrategy.chooseToken(latest, latest.currentPlayer!!.config.difficulty)
                    if (choice != null) {
                        selectLudoToken(choice, fromAi = true)
                    }
                }
            }
        }
    }

    private fun onLudoMatchFinished(state: LudoGameState) {
        cancelLoops()
        val winnerIdx = state.winnerPlayerIndex ?: 0
        val winner = state.players[winnerIdx]
        val sorted = state.players.sortedWith(
            compareByDescending<com.boardverse.app.domain.model.LudoPlayerState> { it.finishedCount }
                .thenByDescending { it.tokens.sum() }
        )
        val standings = sorted.mapIndexed { idx, p ->
            PlayerStanding(
                rank = idx + 1,
                name = p.config.name,
                color = p.config.color,
                isHuman = p.config.type == PlayerType.HUMAN,
                primaryStat = p.finishedCount,
                secondaryStat = p.capturesCount,
                rolls = p.rollsCount
            )
        }
        val summary = MatchResultSummary(
            gameType = GameType.LUDO,
            winnerName = winner.config.name,
            winnerColor = winner.config.color,
            durationSeconds = state.elapsedSeconds,
            totalRolls = state.totalRolls,
            standings = standings,
            configsForReplay = state.players.map { it.config }
        )
        _lastResult.value = summary

        viewModelScope.launch {
            repository.recordMatchResult(
                gameType = GameType.LUDO,
                winnerName = winner.config.name,
                winnerColor = winner.config.color.name,
                winnerIsHuman = winner.config.type == PlayerType.HUMAN,
                hadAiOpponents = state.players.any { it.config.type == PlayerType.COMPUTER },
                playerCount = state.players.size,
                durationSeconds = state.elapsedSeconds,
                totalRolls = state.totalRolls,
                standings = standings
            )
        }
    }

    // --- SNAKES & LADDERS ACTIONS ---

    fun rollSnakesDice(fromAi: Boolean = false) {
        val state = _snakesState.value ?: return
        if (state.isFinished || _isRolling.value || _isPaused.value) return
        val current = state.currentPlayer ?: return
        if (!fromAi && current.config.type == PlayerType.COMPUTER) return

        viewModelScope.launch {
            _isRolling.value = true
            soundManager.play(SfxType.DICE_ROLL)
            soundManager.vibrate(25L)
            repeat(6) {
                _rollingDicePreview.value = (1..6).random()
                delay(52L)
            }
            val next = snakesEngine.rollAndMove(state)
            _snakesState.value = next
            _isRolling.value = false
            next.diceValue?.let { _rollingDicePreview.value = it }

            when (next.lastEvent.type) {
                SnakesEventType.CLIMBED_LADDER -> {
                    soundManager.play(SfxType.LADDER)
                    soundManager.vibrate(50L)
                }
                SnakesEventType.BITTEN_BY_SNAKE -> {
                    soundManager.play(SfxType.SNAKE)
                    soundManager.vibrate(70L)
                }
                SnakesEventType.EXTRA_TURN_SIX -> {
                    soundManager.play(SfxType.SIX_BONUS)
                    soundManager.vibrate(35L)
                }
                SnakesEventType.WON -> {
                    soundManager.play(SfxType.WIN)
                    soundManager.vibrate(95L)
                    onSnakesMatchFinished(next)
                }
                SnakesEventType.MOVED -> {
                    soundManager.play(SfxType.TOKEN_MOVE)
                    soundManager.vibrate(20L)
                }
                else -> Unit
            }

            persistSnakes(next)
            if (!next.isFinished) maybeScheduleSnakesAi()
        }
    }

    private fun maybeScheduleSnakesAi() {
        aiJob?.cancel()
        val state = _snakesState.value ?: return
        if (state.isFinished || _isPaused.value) return
        val current = state.currentPlayer ?: return
        if (current.config.type != PlayerType.COMPUTER) return

        aiJob = viewModelScope.launch {
            val baseDelay = settings.value.aiDelayMs.toLong()
            val adjusted = when (current.config.difficulty) {
                AiDifficulty.EASY -> baseDelay + 120L
                AiDifficulty.MEDIUM -> baseDelay
                AiDifficulty.HARD -> (baseDelay - 80L).coerceAtLeast(300L)
            }
            delay(adjusted)
            if (!_isPaused.value && _snakesState.value?.isFinished == false) {
                rollSnakesDice(fromAi = true)
            }
        }
    }

    private fun onSnakesMatchFinished(state: SnakesGameState) {
        cancelLoops()
        val winnerIdx = state.winnerPlayerIndex ?: 0
        val winner = state.players[winnerIdx]
        val sorted = state.players.sortedByDescending { it.position }
        val standings = sorted.mapIndexed { idx, p ->
            PlayerStanding(
                rank = idx + 1,
                name = p.config.name,
                color = p.config.color,
                isHuman = p.config.type == PlayerType.HUMAN,
                primaryStat = p.position,
                secondaryStat = p.laddersClimbed,
                rolls = p.rollsCount
            )
        }
        val summary = MatchResultSummary(
            gameType = GameType.SNAKES,
            winnerName = winner.config.name,
            winnerColor = winner.config.color,
            durationSeconds = state.elapsedSeconds,
            totalRolls = state.totalRolls,
            standings = standings,
            configsForReplay = state.players.map { it.config }
        )
        _lastResult.value = summary

        viewModelScope.launch {
            repository.recordMatchResult(
                gameType = GameType.SNAKES,
                winnerName = winner.config.name,
                winnerColor = winner.config.color.name,
                winnerIsHuman = winner.config.type == PlayerType.HUMAN,
                hadAiOpponents = state.players.any { it.config.type == PlayerType.COMPUTER },
                playerCount = state.players.size,
                durationSeconds = state.elapsedSeconds,
                totalRolls = state.totalRolls,
                standings = standings
            )
        }
    }

    // --- TIMER & PERSISTENCE ---

    private fun startTimer(type: GameType) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                if (_isPaused.value) continue
                if (type == GameType.LUDO) {
                    val s = _ludoState.value
                    if (s != null && !s.isFinished) {
                        _ludoState.value = s.copy(elapsedSeconds = s.elapsedSeconds + 1)
                    }
                } else {
                    val s = _snakesState.value
                    if (s != null && !s.isFinished) {
                        _snakesState.value = s.copy(elapsedSeconds = s.elapsedSeconds + 1)
                    }
                }
            }
        }
    }

    private fun persistLudo(state: LudoGameState) {
        viewModelScope.launch {
            repository.saveLudoMatch(state)
        }
    }

    private fun persistSnakes(state: SnakesGameState) {
        viewModelScope.launch {
            repository.saveSnakesMatch(state)
        }
    }

    private fun cancelLoops() {
        timerJob?.cancel()
        aiJob?.cancel()
    }

    // --- SETTINGS ---

    fun toggleSfx(enabled: Boolean) = viewModelScope.launch {
        settingsDataStore.setSoundEffects(enabled)
    }

    fun toggleMusic(enabled: Boolean) = viewModelScope.launch {
        settingsDataStore.setBackgroundMusic(enabled)
    }

    fun toggleVibration(enabled: Boolean) = viewModelScope.launch {
        settingsDataStore.setVibration(enabled)
    }

    fun toggleDarkTheme(enabled: Boolean) = viewModelScope.launch {
        settingsDataStore.setDarkTheme(enabled)
    }

    fun setLanguage(code: String) = viewModelScope.launch {
        settingsDataStore.setLanguage(code)
    }

    fun setAiSpeed(delayMs: Int) = viewModelScope.launch {
        settingsDataStore.setAiDelayMs(delayMs)
    }

    fun resetAllStats() = viewModelScope.launch {
        repository.resetAllStats()
    }

    fun computeStats(history: List<MatchHistoryEntity>): ComputedStats {
        if (history.isEmpty()) return ComputedStats()
        val total = history.size
        val ludo = history.count { it.gameType == GameType.LUDO.name }
        val snakes = history.count { it.gameType == GameType.SNAKES.name }
        val wins = history.count { it.winnerIsHuman }
        val losses = total - wins
        val vsAi = history.count { it.hadAiOpponents }
        val pct = if (total > 0) ((wins * 100f) / total).toInt() else 0
        return ComputedStats(
            totalGames = total,
            ludoMatches = ludo,
            snakesMatches = snakes,
            totalWins = wins,
            totalLosses = losses,
            vsAiGames = vsAi,
            winPercentage = pct
        )
    }

    override fun onCleared() {
        cancelLoops()
        soundManager.release()
        super.onCleared()
    }
}
