package com.boardverse.app.domain.engine

import com.boardverse.app.domain.model.DiceRoller
import com.boardverse.app.domain.model.LudoEvent
import com.boardverse.app.domain.model.LudoEventType
import com.boardverse.app.domain.model.LudoGameState
import com.boardverse.app.domain.model.LudoPlayerState
import com.boardverse.app.domain.model.PlayerConfig
import com.boardverse.app.domain.model.RandomDiceRoller
import com.boardverse.app.domain.rules.LudoBoardMap

class LudoGameEngine(
    private val diceRoller: DiceRoller = RandomDiceRoller()
) {

    fun createGame(configs: List<PlayerConfig>): LudoGameState {
        require(configs.size in 2..4) { "Ludo requires 2 to 4 players" }
        require(configs.map { it.color }.toSet().size == configs.size) {
            "Each player must have a unique colour"
        }
        return LudoGameState(
            players = configs.map { LudoPlayerState(config = it) },
            currentPlayerIndex = 0,
            lastEvent = LudoEvent()
        )
    }

    fun getLegalMoves(player: LudoPlayerState, dice: Int): List<Int> {
        if (dice !in 1..6) return emptyList()
        return player.tokens.mapIndexedNotNull { index, progress ->
            when {
                progress == 0 -> if (dice == 6) index else null
                progress == LudoBoardMap.HOME_FINISH_PROGRESS -> null
                progress + dice <= LudoBoardMap.HOME_FINISH_PROGRESS -> index
                else -> null
            }
        }
    }

    fun rollDice(state: LudoGameState, forcedDice: Int? = null): LudoGameState {
        if (state.isFinished || state.awaitingMove) return state
        val dice = (forcedDice ?: diceRoller.roll()).coerceIn(1, 6)
        val current = state.players[state.currentPlayerIndex]
        val newConsecutive = if (dice == 6) state.consecutiveSixes + 1 else 0

        val updatedPlayers = state.players.toMutableList()
        updatedPlayers[state.currentPlayerIndex] = current.copy(
            rollsCount = current.rollsCount + 1
        )

        // Traditional rule: three consecutive 6s forfeit the turn
        if (newConsecutive >= 3) {
            val nextIdx = nextActivePlayerIndex(updatedPlayers, state.currentPlayerIndex)
            return state.copy(
                players = updatedPlayers,
                diceValue = dice,
                consecutiveSixes = 0,
                awaitingMove = false,
                legalTokenIndices = emptyList(),
                currentPlayerIndex = nextIdx,
                totalRolls = state.totalRolls + 1,
                lastEvent = LudoEvent(
                    type = LudoEventType.THREE_SIXES_FORFEIT,
                    actorName = current.config.name
                )
            )
        }

        val legalMoves = getLegalMoves(updatedPlayers[state.currentPlayerIndex], dice)
        if (legalMoves.isEmpty()) {
            val nextIdx = nextActivePlayerIndex(updatedPlayers, state.currentPlayerIndex)
            return state.copy(
                players = updatedPlayers,
                diceValue = dice,
                consecutiveSixes = 0,
                awaitingMove = false,
                legalTokenIndices = emptyList(),
                currentPlayerIndex = nextIdx,
                totalRolls = state.totalRolls + 1,
                lastEvent = LudoEvent(
                    type = LudoEventType.NO_LEGAL_MOVES,
                    actorName = current.config.name
                )
            )
        }

        return state.copy(
            players = updatedPlayers,
            diceValue = dice,
            consecutiveSixes = newConsecutive,
            awaitingMove = true,
            legalTokenIndices = legalMoves,
            totalRolls = state.totalRolls + 1,
            lastEvent = LudoEvent(
                type = if (dice == 6) LudoEventType.ROLLED_SIX else LudoEventType.NONE,
                actorName = current.config.name
            )
        )
    }

    fun applyMove(state: LudoGameState, tokenIndex: Int): LudoGameState {
        if (state.isFinished || !state.awaitingMove) return state
        val dice = state.diceValue ?: return state
        if (tokenIndex !in state.legalTokenIndices) return state

        val updatedPlayers = state.players.toMutableList()
        val mover = updatedPlayers[state.currentPlayerIndex]
        val currentProgress = mover.tokens[tokenIndex]
        val newProgress = if (currentProgress == 0) 1 else currentProgress + dice

        if (newProgress > LudoBoardMap.HOME_FINISH_PROGRESS) return state

        val moverTokens = mover.tokens.toMutableList()
        moverTokens[tokenIndex] = newProgress

        var capturedCountDelta = 0
        var capturedPlayerName = ""
        val targetGlobalIndex = LudoBoardMap.globalTrackIndex(mover.config.color, newProgress)
        val landedOnSafe = LudoBoardMap.isSafeProgress(mover.config.color, newProgress)

        // Capture opponent vulnerable tokens on the same non-safe track square
        if (targetGlobalIndex != null && !landedOnSafe) {
            for (pIdx in updatedPlayers.indices) {
                if (pIdx == state.currentPlayerIndex) continue
                val opp = updatedPlayers[pIdx]
                val oppTokens = opp.tokens.toMutableList()
                var changed = false
                for (tIdx in oppTokens.indices) {
                    val oppGlobal = LudoBoardMap.globalTrackIndex(opp.config.color, oppTokens[tIdx])
                    if (oppGlobal == targetGlobalIndex &&
                        !LudoBoardMap.isSafeProgress(opp.config.color, oppTokens[tIdx])
                    ) {
                        oppTokens[tIdx] = 0
                        changed = true
                        capturedCountDelta++
                        capturedPlayerName = opp.config.name
                    }
                }
                if (changed) {
                    updatedPlayers[pIdx] = opp.copy(tokens = oppTokens)
                }
            }
        }

        val reachedHome = newProgress == LudoBoardMap.HOME_FINISH_PROGRESS
        val updatedMover = mover.copy(
            tokens = moverTokens,
            capturesCount = mover.capturesCount + capturedCountDelta
        )
        val didWin = updatedMover.hasWon
        updatedPlayers[state.currentPlayerIndex] = updatedMover.copy(
            finishRank = if (didWin) 1 else updatedMover.finishRank
        )

        val event = when {
            didWin -> LudoEvent(LudoEventType.WON, mover.config.name, tokenId = tokenIndex)
            capturedCountDelta > 0 -> LudoEvent(
                LudoEventType.CAPTURED,
                mover.config.name,
                capturedPlayerName,
                tokenIndex
            )
            reachedHome -> LudoEvent(LudoEventType.REACHED_HOME, mover.config.name, tokenId = tokenIndex)
            else -> LudoEvent(LudoEventType.MOVED, mover.config.name, tokenId = tokenIndex)
        }

        // Extra turn granted for rolling a 6, capturing an opponent, or finishing a token (unless match ended)
        val grantsExtraTurn = !didWin && (dice == 6 || capturedCountDelta > 0 || reachedHome)
        val nextPlayerIndex = if (grantsExtraTurn) {
            state.currentPlayerIndex
        } else {
            nextActivePlayerIndex(updatedPlayers, state.currentPlayerIndex)
        }

        return state.copy(
            players = updatedPlayers,
            currentPlayerIndex = nextPlayerIndex,
            awaitingMove = false,
            legalTokenIndices = emptyList(),
            consecutiveSixes = if (dice == 6 && grantsExtraTurn) state.consecutiveSixes else 0,
            winnerPlayerIndex = if (didWin) state.currentPlayerIndex else null,
            lastEvent = event,
            lastMovedPlayerIndex = state.currentPlayerIndex,
            lastMovedTokenIndex = tokenIndex
        )
    }

    private fun nextActivePlayerIndex(players: List<LudoPlayerState>, current: Int): Int {
        for (offset in 1..players.size) {
            val candidate = (current + offset) % players.size
            if (!players[candidate].hasWon) return candidate
        }
        return current
    }
}
