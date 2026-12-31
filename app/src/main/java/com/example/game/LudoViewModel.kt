package com.example.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.LudoStatsRepository
import com.example.data.MatchWithParticipants
import com.example.data.OverallStatsSummary
import com.example.data.PlayerStatSummary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class AppDestination {
    LOBBY,
    GAME,
    STATS
}

class LudoViewModel(
    private val statsRepository: LudoStatsRepository,
    private val random: Random = Random.Default
) : ViewModel() {

    private val _destination = MutableStateFlow(AppDestination.LOBBY)
    val destination: StateFlow<AppDestination> = _destination.asStateFlow()

    private val _setupSeats = MutableStateFlow(
        listOf(
            PlayerSetupSeat(PlayerColor.RED, "Spieler Rot", isEnabled = true, startWithAuto = false),
            PlayerSetupSeat(PlayerColor.BLUE, "Spieler Blau", isEnabled = true, startWithAuto = false),
            PlayerSetupSeat(PlayerColor.GREEN, "Spieler Grün", isEnabled = true, startWithAuto = false),
            PlayerSetupSeat(PlayerColor.YELLOW, "Spieler Gelb", isEnabled = true, startWithAuto = false)
        )
    )
    val setupSeats: StateFlow<List<PlayerSetupSeat>> = _setupSeats.asStateFlow()

    private val _gameState = MutableStateFlow(GameState())
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()

    val overallStats: StateFlow<OverallStatsSummary> = statsRepository.overallStats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OverallStatsSummary())

    val playerLeaderboard: StateFlow<List<PlayerStatSummary>> = statsRepository.playerLeaderboard
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentMatches: StateFlow<List<MatchWithParticipants>> = statsRepository.recentMatches
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val knownPlayerNames: StateFlow<List<String>> = statsRepository.knownPlayerNames
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var turnJob: Job? = null
    private var autoJob: Job? = null
    private var timerJob: Job? = null

    init {
        startTimerLoop()
    }

    fun navigateTo(dest: AppDestination) {
        _destination.value = dest
        if (dest == AppDestination.GAME) {
            val state = _gameState.value
            if (state.isGameActive && !state.isPaused && state.turnPhase != TurnPhase.GAME_OVER) {
                maybeScheduleAutoAction()
            }
        } else {
            autoJob?.cancel()
        }
    }

    fun toggleSeatEnabled(color: PlayerColor) {
        _setupSeats.update { seats ->
            val enabledCount = seats.count { it.isEnabled }
            seats.map { seat ->
                if (seat.color == color) {
                    if (seat.isEnabled && enabledCount <= 2) {
                        seat // Enforce at least 2 players
                    } else {
                        seat.copy(isEnabled = !seat.isEnabled)
                    }
                } else {
                    seat
                }
            }
        }
    }

    fun updateSeatName(color: PlayerColor, newName: String) {
        val sanitized = newName.take(20)
        _setupSeats.update { seats ->
            seats.map { seat ->
                if (seat.color == color) seat.copy(name = sanitized) else seat
            }
        }
    }

    fun toggleSeatStartAuto(color: PlayerColor) {
        _setupSeats.update { seats ->
            seats.map { seat ->
                if (seat.color == color) seat.copy(startWithAuto = !seat.startWithAuto) else seat
            }
        }
    }

    fun applyQuickPlayerCount(count: Int) {
        val activeColors = when (count) {
            2 -> setOf(PlayerColor.RED, PlayerColor.GREEN) // Classic opposite corners!
            3 -> setOf(PlayerColor.RED, PlayerColor.BLUE, PlayerColor.GREEN)
            else -> PlayerColor.entries.toSet()
        }
        _setupSeats.update { seats ->
            seats.map { it.copy(isEnabled = it.color in activeColors) }
        }
    }

    fun startNewGame() {
        val enabledSeats = _setupSeats.value.filter { it.isEnabled }
        if (enabledSeats.size < 2) return

        val players = enabledSeats.map { seat ->
            val fallbackName = when (seat.color) {
                PlayerColor.RED -> "Spieler Rot"
                PlayerColor.BLUE -> "Spieler Blau"
                PlayerColor.GREEN -> "Spieler Grün"
                PlayerColor.YELLOW -> "Spieler Gelb"
            }
            Player(
                color = seat.color,
                name = seat.name.trim().ifEmpty { fallbackName },
                isAutoEnabled = seat.startWithAuto
            )
        }
        startGameWithPlayers(players)
    }

    fun startRematch() {
        val existingPlayers = _gameState.value.players
        if (existingPlayers.size < 2) {
            startNewGame()
            return
        }
        val resetPlayers = existingPlayers.map { it.copy(capturesMade = 0) }
        startGameWithPlayers(resetPlayers)
    }

    private var nextHistoryId: Long = 1L

    private fun startGameWithPlayers(players: List<Player>) {
        turnJob?.cancel()
        autoJob?.cancel()

        val initialPieces = LudoRulesEngine.createInitialPieces(players)
        val firstPlayer = players.first()

        _gameState.value = GameState(
            isGameActive = true,
            isPaused = false,
            players = players,
            pieces = initialPieces,
            currentPlayerIndex = 0,
            turnPhase = TurnPhase.WAITING_FOR_ROLL,
            diceValue = 6,
            legalMoves = emptyList(),
            statusEvent = GameStatusEvent.WaitingForRoll(firstPlayer.name),
            moveHistory = emptyList(),
            winner = null,
            elapsedSeconds = 0L,
            totalTurns = 0,
            totalCaptures = 0,
            activeAnimation = null,
            captureFlash = null,
            diceRollTriggerId = 0L
        )
        _destination.value = AppDestination.GAME
        maybeScheduleAutoAction()
    }

    fun abandonGameAndReturnToLobby() {
        turnJob?.cancel()
        autoJob?.cancel()
        _gameState.value = GameState()
        _destination.value = AppDestination.LOBBY
    }

    fun togglePause() {
        val state = _gameState.value
        if (!state.isGameActive || state.turnPhase == TurnPhase.GAME_OVER) return
        val nextPaused = !state.isPaused
        _gameState.update { it.copy(isPaused = nextPaused) }
        if (nextPaused) {
            autoJob?.cancel()
        } else {
            maybeScheduleAutoAction()
        }
    }

    fun togglePlayerAuto(color: PlayerColor) {
        val beforeState = _gameState.value
        if (!beforeState.isGameActive || beforeState.turnPhase == TurnPhase.GAME_OVER) return

        var turnedOnForCurrent = false
        var turnedOffForCurrent = false

        _gameState.update { state ->
            val updatedPlayers = state.players.map { player ->
                if (player.color == color) {
                    val nextAuto = !player.isAutoEnabled
                    if (state.currentPlayer?.color == color) {
                        turnedOnForCurrent = nextAuto
                        turnedOffForCurrent = !nextAuto
                    }
                    player.copy(isAutoEnabled = nextAuto)
                } else {
                    player
                }
            }
            val current = updatedPlayers.getOrNull(state.currentPlayerIndex)
            val updatedStatus = if (
                state.turnPhase == TurnPhase.WAITING_FOR_MOVE &&
                current != null &&
                current.color == color
            ) {
                val choices = LudoRulesEngine.countEffectiveChoices(state.legalMoves)
                GameStatusEvent.ChoosePiece(
                    playerName = current.name,
                    isAutoPaused = current.isAutoEnabled && choices >= 2
                )
            } else {
                state.statusEvent
            }
            state.copy(players = updatedPlayers, statusEvent = updatedStatus)
        }

        if (turnedOffForCurrent) {
            autoJob?.cancel()
        } else if (turnedOnForCurrent) {
            maybeScheduleAutoAction()
        }
    }

    fun rollDice() {
        rollDiceInternal(isAutoTriggered = false)
    }

    private fun rollDiceInternal(isAutoTriggered: Boolean) {
        val state = _gameState.value
        val player = state.currentPlayer ?: return
        if (!state.isGameActive || state.isPaused || state.turnPhase != TurnPhase.WAITING_FOR_ROLL) return

        autoJob?.cancel()
        turnJob?.cancel()

        val finalValue = random.nextInt(1, 7)

        turnJob = viewModelScope.launch {
            _gameState.update {
                it.copy(
                    turnPhase = TurnPhase.ROLLING_DICE,
                    diceRollTriggerId = it.diceRollTriggerId + 1L,
                    statusEvent = GameStatusEvent.Rolling(player.name)
                )
            }

            // Animate dice tumble frames
            val tumbleSteps = 7
            repeat(tumbleSteps) { step ->
                val previewFace = ((finalValue + step * 2) % 6) + 1
                _gameState.update { it.copy(diceValue = previewFace) }
                delay(55L + step * 10L)
            }

            // Land on final dice value
            val currentState = _gameState.value
            val currentPlayer = currentState.currentPlayer ?: return@launch
            val legalMoves = LudoRulesEngine.computeLegalMoves(
                playerColor = currentPlayer.color,
                diceValue = finalValue,
                allPieces = currentState.pieces
            )

            _gameState.update {
                it.copy(
                    diceValue = finalValue,
                    totalTurns = it.totalTurns + 1
                )
            }

            if (legalMoves.isEmpty()) {
                // Single-roll rule: immediately record in history and pass turn to next player
                val autoTag = if (isAutoTriggered) " (Auto)" else ""
                val entry = MoveHistoryEntry(
                    id = nextHistoryId++,
                    text = "${currentPlayer.name}$autoTag würfelt $finalValue – kein Zug möglich",
                    playerColor = currentPlayer.color,
                    isAutoAction = isAutoTriggered
                )
                _gameState.update {
                    it.copy(
                        legalMoves = emptyList(),
                        statusEvent = GameStatusEvent.NoMovesAvailable(currentPlayer.name),
                        moveHistory = (listOf(entry) + it.moveHistory).take(10)
                    )
                }
                delay(780L)
                advanceToNextPlayer()
            } else {
                val effectiveChoices = LudoRulesEngine.countEffectiveChoices(legalMoves)
                val isAutoActive = _gameState.value.currentPlayer?.isAutoEnabled == true

                _gameState.update {
                    it.copy(
                        turnPhase = TurnPhase.WAITING_FOR_MOVE,
                        legalMoves = legalMoves,
                        statusEvent = GameStatusEvent.ChoosePiece(
                            playerName = currentPlayer.name,
                            isAutoPaused = isAutoActive && effectiveChoices >= 2
                        )
                    )
                }

                if (isAutoActive && effectiveChoices == 1) {
                    maybeScheduleAutoAction()
                }
            }
        }
    }

    fun selectPiece(pieceId: Int) {
        val state = _gameState.value
        if (!state.isGameActive || state.isPaused || state.turnPhase != TurnPhase.WAITING_FOR_MOVE) return
        val chosenMove = state.legalMoves.firstOrNull { it.pieceId == pieceId } ?: return
        executeMove(chosenMove, isAutoTriggered = false)
    }

    private fun executeMove(move: LegalMove, isAutoTriggered: Boolean) {
        val state = _gameState.value
        val player = state.currentPlayer ?: return
        val rolledValue = state.diceValue

        autoJob?.cancel()
        turnJob?.cancel()

        turnJob = viewModelScope.launch {
            _gameState.update {
                it.copy(
                    turnPhase = TurnPhase.ANIMATING_MOVE,
                    legalMoves = emptyList()
                )
            }

            val path = BoardGeometry.stepPathCoords(
                color = player.color,
                pieceId = move.pieceId,
                fromProgress = move.fromProgress,
                toProgress = move.toProgress
            )

            // Smooth hop-by-hop piece movement animation
            for (i in 0 until path.size - 1) {
                val from = path[i]
                val to = path[i + 1]
                val frames = 8
                for (frame in 1..frames) {
                    val fraction = frame.toFloat() / frames.toFloat()
                    _gameState.update {
                        it.copy(
                            activeAnimation = ActiveMoveAnimation(
                                color = player.color,
                                pieceId = move.pieceId,
                                fromCoord = from,
                                toCoord = to,
                                hopFraction = fraction
                            )
                        )
                    }
                    delay(18L)
                }
            }

            // Apply final board state
            val updatedPieces = LudoRulesEngine.applyMove(
                allPieces = _gameState.value.pieces,
                playerColor = player.color,
                move = move
            )
            val didCapture = move.capturedPiece != null
            val victimName = move.capturedPiece?.let { victim ->
                _gameState.value.players.firstOrNull { it.color == victim.color }?.name
            }

            val updatedPlayers = _gameState.value.players.map { p ->
                if (p.color == player.color && didCapture) {
                    p.copy(capturesMade = p.capturesMade + 1)
                } else {
                    p
                }
            }
            val updatedCurrentPlayer = updatedPlayers.first { it.color == player.color }

            val moveStatus: GameStatusEvent? = when {
                didCapture && victimName != null -> GameStatusEvent.Captured(player.name, victimName)
                move.fromProgress == -1 -> GameStatusEvent.EnteredBoard(player.name)
                move.toProgress >= BoardGeometry.FINISH_START && move.fromProgress < BoardGeometry.FINISH_START ->
                    GameStatusEvent.ReachedFinish(player.name)
                else -> null
            }

            val autoTag = if (isAutoTriggered) " (Auto)" else ""
            val historyText = when {
                didCapture && victimName != null && move.fromProgress == -1 ->
                    "${player.name}$autoTag: $rolledValue → Startfeld & schlägt $victimName!"
                didCapture && victimName != null ->
                    "${player.name}$autoTag: $rolledValue → schlägt $victimName!"
                move.fromProgress == -1 ->
                    "${player.name}$autoTag: $rolledValue → Figur aufs Startfeld"
                move.toProgress >= BoardGeometry.FINISH_START && move.fromProgress < BoardGeometry.FINISH_START ->
                    "${player.name}$autoTag: $rolledValue → zieht ins Ziel!"
                move.fromProgress >= BoardGeometry.FINISH_START ->
                    "${player.name}$autoTag: $rolledValue → rückt im Ziel vor"
                else ->
                    "${player.name}$autoTag: $rolledValue → zieht $rolledValue Felder"
            }
            val historyEntry = MoveHistoryEntry(
                id = nextHistoryId++,
                text = historyText,
                playerColor = player.color,
                isAutoAction = isAutoTriggered
            )

            val captureFlash = if (didCapture) {
                CaptureFlash(
                    coord = path.last(),
                    attackerColor = player.color,
                    eventId = System.nanoTime()
                )
            } else {
                null
            }

            val didWin = LudoRulesEngine.hasPlayerWon(player.color, updatedPieces)

            _gameState.update { current ->
                current.copy(
                    players = updatedPlayers,
                    pieces = updatedPieces,
                    totalCaptures = current.totalCaptures + if (didCapture) 1 else 0,
                    activeAnimation = null,
                    captureFlash = captureFlash,
                    moveHistory = (listOf(historyEntry) + current.moveHistory).take(10),
                    statusEvent = if (didWin) {
                        GameStatusEvent.Winner(updatedCurrentPlayer.name)
                    } else {
                        moveStatus ?: current.statusEvent
                    },
                    winner = if (didWin) updatedCurrentPlayer else null,
                    turnPhase = if (didWin) TurnPhase.GAME_OVER else TurnPhase.ANIMATING_MOVE
                )
            }

            if (didWin) {
                statsRepository.recordCompletedMatch(_gameState.value, updatedCurrentPlayer)
                return@launch
            }

            if (didCapture) {
                delay(650L)
                _gameState.update { it.copy(captureFlash = null) }
            } else if (moveStatus != null) {
                delay(320L)
            }

            val rolledSix = _gameState.value.diceValue == 6
            if (rolledSix) {
                _gameState.update {
                    it.copy(
                        turnPhase = TurnPhase.WAITING_FOR_ROLL,
                        statusEvent = GameStatusEvent.BonusSix(updatedCurrentPlayer.name)
                    )
                }
                maybeScheduleAutoAction()
            } else {
                advanceToNextPlayer()
            }
        }
    }

    private fun advanceToNextPlayer() {
        val state = _gameState.value
        if (state.players.isEmpty()) return
        val nextIndex = (state.currentPlayerIndex + 1) % state.players.size
        val nextPlayer = state.players[nextIndex]

        _gameState.update {
            it.copy(
                currentPlayerIndex = nextIndex,
                turnPhase = TurnPhase.WAITING_FOR_ROLL,
                legalMoves = emptyList(),
                statusEvent = GameStatusEvent.WaitingForRoll(playerName = nextPlayer.name)
            )
        }
        maybeScheduleAutoAction()
    }

    /**
     * Schedules automatic roll or single-move execution when the active player has Auto enabled.
     * Whenever there are 2+ distinct legal moves, Auto strictly waits for user input.
     */
    private fun maybeScheduleAutoAction() {
        autoJob?.cancel()
        if (_destination.value != AppDestination.GAME) return
        val state = _gameState.value
        if (!state.isGameActive || state.isPaused || state.turnPhase == TurnPhase.GAME_OVER) return
        val player = state.currentPlayer ?: return
        if (!player.isAutoEnabled) return

        when (state.turnPhase) {
            TurnPhase.WAITING_FOR_ROLL -> {
                autoJob = viewModelScope.launch {
                    delay(460L)
                    val latest = _gameState.value
                    if (
                        _destination.value == AppDestination.GAME &&
                        latest.isGameActive &&
                        !latest.isPaused &&
                        latest.turnPhase == TurnPhase.WAITING_FOR_ROLL &&
                        latest.currentPlayer?.color == player.color &&
                        latest.currentPlayer?.isAutoEnabled == true
                    ) {
                        rollDiceInternal(isAutoTriggered = true)
                    }
                }
            }
            TurnPhase.WAITING_FOR_MOVE -> {
                val choices = LudoRulesEngine.countEffectiveChoices(state.legalMoves)
                if (choices == 1) {
                    val onlyMove = state.legalMoves.first()
                    autoJob = viewModelScope.launch {
                        delay(420L)
                        val latest = _gameState.value
                        if (
                            _destination.value == AppDestination.GAME &&
                            latest.isGameActive &&
                            !latest.isPaused &&
                            latest.turnPhase == TurnPhase.WAITING_FOR_MOVE &&
                            latest.currentPlayer?.color == player.color &&
                            latest.currentPlayer?.isAutoEnabled == true &&
                            LudoRulesEngine.countEffectiveChoices(latest.legalMoves) == 1
                        ) {
                            executeMove(onlyMove, isAutoTriggered = true)
                        }
                    }
                }
            }
            else -> Unit
        }
    }

    fun clearAllStatistics() {
        viewModelScope.launch {
            statsRepository.clearAllStats()
        }
    }

    private fun startTimerLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val state = _gameState.value
                if (
                    _destination.value == AppDestination.GAME &&
                    state.isGameActive &&
                    !state.isPaused &&
                    state.turnPhase != TurnPhase.GAME_OVER
                ) {
                    _gameState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1L) }
                }
            }
        }
    }

    class Factory(private val repository: LudoStatsRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LudoViewModel(repository) as T
        }
    }
}
