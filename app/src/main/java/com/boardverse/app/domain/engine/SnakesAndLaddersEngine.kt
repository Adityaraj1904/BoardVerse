package com.boardverse.app.domain.engine

import com.boardverse.app.domain.model.DiceRoller
import com.boardverse.app.domain.model.PlayerConfig
import com.boardverse.app.domain.model.RandomDiceRoller
import com.boardverse.app.domain.model.SnakesEvent
import com.boardverse.app.domain.model.SnakesEventType
import com.boardverse.app.domain.model.SnakesGameState
import com.boardverse.app.domain.model.SnakesPlayerState
import com.boardverse.app.domain.rules.SnakesBoardConfig

class SnakesAndLaddersEngine(
    private val diceRoller: DiceRoller = RandomDiceRoller()
) {

    fun createGame(configs: List<PlayerConfig>): SnakesGameState {
        require(configs.size in 2..4) { "Snakes & Ladders requires 2 to 4 players" }
        require(configs.map { it.color }.toSet().size == configs.size) {
            "Each player must have a unique colour"
        }
        return SnakesGameState(
            players = configs.map { SnakesPlayerState(config = it, position = 0) },
            currentPlayerIndex = 0,
            lastEvent = SnakesEvent()
        )
    }

    fun rollAndMove(state: SnakesGameState, forcedDice: Int? = null): SnakesGameState {
        if (state.isFinished) return state
        val dice = (forcedDice ?: diceRoller.roll()).coerceIn(1, 6)
        val updatedPlayers = state.players.toMutableList()
        val current = updatedPlayers[state.currentPlayerIndex]
        val startPos = current.position
        val candidatePos = startPos + dice

        // Exact roll to reach 100; overshoot keeps player in place
        if (candidatePos > SnakesBoardConfig.MAX_SQUARE) {
            val needed = SnakesBoardConfig.MAX_SQUARE - startPos
            updatedPlayers[state.currentPlayerIndex] = current.copy(rollsCount = current.rollsCount + 1)
            val nextIdx = (state.currentPlayerIndex + 1) % updatedPlayers.size
            return state.copy(
                players = updatedPlayers,
                diceValue = dice,
                currentPlayerIndex = nextIdx,
                totalRolls = state.totalRolls + 1,
                lastEvent = SnakesEvent(
                    type = SnakesEventType.OVERSHOOT,
                    actorName = current.config.name,
                    fromSquare = startPos,
                    toSquare = startPos,
                    neededForExact = needed
                ),
                lastMovedPlayerIndex = state.currentPlayerIndex
            )
        }

        val ladderTop = SnakesBoardConfig.LADDERS[candidatePos]
        val snakeTail = SnakesBoardConfig.SNAKES[candidatePos]
        val finalPos = ladderTop ?: snakeTail ?: candidatePos
        val didWin = finalPos == SnakesBoardConfig.MAX_SQUARE

        val updatedPlayer = current.copy(
            position = finalPos,
            rollsCount = current.rollsCount + 1,
            laddersClimbed = current.laddersClimbed + if (ladderTop != null) 1 else 0,
            snakesHit = current.snakesHit + if (snakeTail != null) 1 else 0
        )
        updatedPlayers[state.currentPlayerIndex] = updatedPlayer

        val event = when {
            didWin -> SnakesEvent(
                SnakesEventType.WON,
                current.config.name,
                fromSquare = startPos,
                toSquare = finalPos
            )
            ladderTop != null -> SnakesEvent(
                SnakesEventType.CLIMBED_LADDER,
                current.config.name,
                fromSquare = candidatePos,
                toSquare = ladderTop
            )
            snakeTail != null -> SnakesEvent(
                SnakesEventType.BITTEN_BY_SNAKE,
                current.config.name,
                fromSquare = candidatePos,
                toSquare = snakeTail
            )
            dice == 6 -> SnakesEvent(
                SnakesEventType.EXTRA_TURN_SIX,
                current.config.name,
                fromSquare = startPos,
                toSquare = finalPos
            )
            else -> SnakesEvent(
                SnakesEventType.MOVED,
                current.config.name,
                fromSquare = startPos,
                toSquare = finalPos
            )
        }

        val nextIdx = if (!didWin && dice == 6) {
            state.currentPlayerIndex
        } else if (didWin) {
            state.currentPlayerIndex
        } else {
            (state.currentPlayerIndex + 1) % updatedPlayers.size
        }

        return state.copy(
            players = updatedPlayers,
            currentPlayerIndex = nextIdx,
            diceValue = dice,
            winnerPlayerIndex = if (didWin) state.currentPlayerIndex else null,
            totalRolls = state.totalRolls + 1,
            lastEvent = event,
            lastMovedPlayerIndex = state.currentPlayerIndex
        )
    }
}
