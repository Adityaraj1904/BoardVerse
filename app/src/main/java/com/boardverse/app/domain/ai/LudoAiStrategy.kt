package com.boardverse.app.domain.ai

import com.boardverse.app.domain.model.AiDifficulty
import com.boardverse.app.domain.model.LudoGameState
import com.boardverse.app.domain.model.PlayerColor
import com.boardverse.app.domain.rules.LudoBoardMap

/**
 * Deterministic, fair AI move evaluator for Ludo.
 * Uses only legal moves produced by LudoGameEngine; never alters dice or breaks rules.
 */
object LudoAiStrategy {

    fun chooseToken(state: LudoGameState, difficulty: AiDifficulty): Int? {
        val legal = state.legalTokenIndices
        if (legal.isEmpty()) return null
        if (legal.size == 1) return legal.first()
        val dice = state.diceValue ?: return legal.first()
        val mover = state.currentPlayer ?: return legal.first()

        return when (difficulty) {
            AiDifficulty.EASY -> chooseEasy(mover.tokens, legal)
            AiDifficulty.MEDIUM -> legal.maxByOrNull { scoreMedium(state, it, dice) }
            AiDifficulty.HARD -> legal.maxByOrNull { scoreHard(state, it, dice) }
        }
    }

    private fun chooseEasy(tokens: List<Int>, legal: List<Int>): Int {
        // Prioritise leaving home yard, otherwise move the least-advanced token
        val fromHome = legal.firstOrNull { tokens[it] == 0 }
        return fromHome ?: legal.minByOrNull { tokens[it] } ?: legal.first()
    }

    private fun scoreMedium(state: LudoGameState, tokenIdx: Int, dice: Int): Int {
        val mover = state.currentPlayer ?: return 0
        val currentProg = mover.tokens[tokenIdx]
        val newProg = if (currentProg == 0) 1 else currentProg + dice
        var score = newProg

        if (newProg == LudoBoardMap.HOME_FINISH_PROGRESS) score += 120
        if (wouldCapture(state, mover.config.color, newProg)) score += 95
        if (currentProg == 0) score += 60
        if (LudoBoardMap.isSafeProgress(mover.config.color, newProg)) score += 45
        if (newProg >= LudoBoardMap.HOME_COLUMN_START_PROGRESS &&
            currentProg < LudoBoardMap.HOME_COLUMN_START_PROGRESS
        ) {
            score += 55
        }
        return score
    }

    private fun scoreHard(state: LudoGameState, tokenIdx: Int, dice: Int): Int {
        val mover = state.currentPlayer ?: return 0
        val currentProg = mover.tokens[tokenIdx]
        val newProg = if (currentProg == 0) 1 else currentProg + dice
        var score = newProg * 2

        val captures = countCaptures(state, mover.config.color, newProg)
        val landedSafe = LudoBoardMap.isSafeProgress(mover.config.color, newProg)
        val currentlySafe = LudoBoardMap.isSafeProgress(mover.config.color, currentProg)

        // Finishing a token is highest priority
        if (newProg == LudoBoardMap.HOME_FINISH_PROGRESS) score += 220

        // Capturing an advanced opponent yields huge strategic value + extra turn
        if (captures > 0) {
            val capturedValue = maxCapturedOpponentProgress(state, mover.config.color, newProg)
            score += 150 + capturedValue * 2
        }

        // Entering the safe home stretch
        if (newProg >= LudoBoardMap.HOME_COLUMN_START_PROGRESS &&
            currentProg < LudoBoardMap.HOME_COLUMN_START_PROGRESS
        ) {
            score += 100
        }

        // Escaping danger if currently threatened
        val currentDanger = if (!currentlySafe) dangerScore(state, mover.config.color, currentProg) else 0
        val newDanger = if (!landedSafe) dangerScore(state, mover.config.color, newProg) else 0
        score += currentDanger * 3
        score -= newDanger * 4

        // Bring token out when few active tokens exist
        if (currentProg == 0) {
            val activeCount = mover.tokens.count { it in 1..56 }
            score += if (activeCount <= 1) 110 else 65
        }

        // Claim safe squares on the main track
        if (landedSafe && !currentlySafe) score += 55

        // Small preference to push advanced tokens closer to victory when safe
        if (currentProg >= 35) score += 18

        return score
    }

    private fun wouldCapture(state: LudoGameState, color: PlayerColor, newProg: Int): Boolean {
        return countCaptures(state, color, newProg) > 0
    }

    private fun countCaptures(state: LudoGameState, color: PlayerColor, newProg: Int): Int {
        val targetGlobal = LudoBoardMap.globalTrackIndex(color, newProg) ?: return 0
        if (LudoBoardMap.isSafeProgress(color, newProg)) return 0
        var count = 0
        state.players.forEachIndexed { idx, opp ->
            if (idx != state.currentPlayerIndex) {
                opp.tokens.forEach { prog ->
                    if (LudoBoardMap.globalTrackIndex(opp.config.color, prog) == targetGlobal &&
                        !LudoBoardMap.isSafeProgress(opp.config.color, prog)
                    ) {
                        count++
                    }
                }
            }
        }
        return count
    }

    private fun maxCapturedOpponentProgress(
        state: LudoGameState,
        color: PlayerColor,
        newProg: Int
    ): Int {
        val targetGlobal = LudoBoardMap.globalTrackIndex(color, newProg) ?: return 0
        var best = 0
        state.players.forEachIndexed { idx, opp ->
            if (idx != state.currentPlayerIndex) {
                opp.tokens.forEach { prog ->
                    if (LudoBoardMap.globalTrackIndex(opp.config.color, prog) == targetGlobal &&
                        prog > best
                    ) {
                        best = prog
                    }
                }
            }
        }
        return best
    }

    /**
     * Computes how many opponent tokens sit 1..6 steps behind the target cell on the main track.
     */
    private fun dangerScore(state: LudoGameState, color: PlayerColor, progress: Int): Int {
        val myGlobal = LudoBoardMap.globalTrackIndex(color, progress) ?: return 0
        if (LudoBoardMap.isSafeProgress(color, progress)) return 0
        var threats = 0
        state.players.forEachIndexed { idx, opp ->
            if (idx != state.currentPlayerIndex) {
                opp.tokens.forEach { oppProg ->
                    val oppGlobal = LudoBoardMap.globalTrackIndex(opp.config.color, oppProg)
                    if (oppGlobal != null) {
                        val distance = (myGlobal - oppGlobal + LudoBoardMap.TRACK_LENGTH) % LudoBoardMap.TRACK_LENGTH
                        if (distance in 1..6) threats += 7 - distance
                    }
                }
            }
        }
        return threats
    }
}
