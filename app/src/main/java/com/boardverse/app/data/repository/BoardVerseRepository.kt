package com.boardverse.app.data.repository

import com.boardverse.app.data.dao.BoardVerseDao
import com.boardverse.app.data.entities.MatchHistoryEntity
import com.boardverse.app.data.entities.SavedMatchEntity
import com.boardverse.app.domain.model.GameType
import com.boardverse.app.domain.model.LudoGameState
import com.boardverse.app.domain.model.PlayerStanding
import com.boardverse.app.domain.model.SnakesGameState
import com.boardverse.app.utils.StateSerializer
import kotlinx.coroutines.flow.Flow

class BoardVerseRepository(private val dao: BoardVerseDao) {

    val matchHistory: Flow<List<MatchHistoryEntity>> = dao.observeMatchHistory()
    val savedMatches: Flow<List<SavedMatchEntity>> = dao.observeSavedMatches()

    suspend fun saveLudoMatch(state: LudoGameState) {
        if (state.isFinished || state.players.isEmpty()) {
            dao.deleteSavedMatch(SLOT_LUDO)
            return
        }
        val entity = SavedMatchEntity(
            slotId = SLOT_LUDO,
            gameType = GameType.LUDO.name,
            stateJson = StateSerializer.encodeLudo(state),
            playerCount = state.players.size,
            currentPlayerName = state.currentPlayer?.config?.name ?: "",
            elapsedSeconds = state.elapsedSeconds
        )
        dao.upsertSavedMatch(entity)
    }

    suspend fun saveSnakesMatch(state: SnakesGameState) {
        if (state.isFinished || state.players.isEmpty()) {
            dao.deleteSavedMatch(SLOT_SNAKES)
            return
        }
        val entity = SavedMatchEntity(
            slotId = SLOT_SNAKES,
            gameType = GameType.SNAKES.name,
            stateJson = StateSerializer.encodeSnakes(state),
            playerCount = state.players.size,
            currentPlayerName = state.currentPlayer?.config?.name ?: "",
            elapsedSeconds = state.elapsedSeconds
        )
        dao.upsertSavedMatch(entity)
    }

    suspend fun loadSavedLudo(): LudoGameState? {
        return dao.getSavedMatch(SLOT_LUDO)?.let { StateSerializer.decodeLudo(it.stateJson) }
    }

    suspend fun loadSavedSnakes(): SnakesGameState? {
        return dao.getSavedMatch(SLOT_SNAKES)?.let { StateSerializer.decodeSnakes(it.stateJson) }
    }

    suspend fun deleteSavedMatch(gameType: GameType) {
        dao.deleteSavedMatch(if (gameType == GameType.LUDO) SLOT_LUDO else SLOT_SNAKES)
    }

    suspend fun recordMatchResult(
        gameType: GameType,
        winnerName: String,
        winnerColor: String,
        winnerIsHuman: Boolean,
        hadAiOpponents: Boolean,
        playerCount: Int,
        durationSeconds: Long,
        totalRolls: Int,
        standings: List<PlayerStanding>
    ) {
        dao.insertMatchHistory(
            MatchHistoryEntity(
                gameType = gameType.name,
                winnerName = winnerName,
                winnerColor = winnerColor,
                winnerIsHuman = winnerIsHuman,
                hadAiOpponents = hadAiOpponents,
                playerCount = playerCount,
                durationSeconds = durationSeconds,
                totalRolls = totalRolls,
                standingsJson = StateSerializer.encodeStandings(standings)
            )
        )
        deleteSavedMatch(gameType)
    }

    suspend fun resetAllStats() {
        dao.clearMatchHistory()
        dao.clearAllSavedMatches()
    }

    companion object {
        const val SLOT_LUDO = 1
        const val SLOT_SNAKES = 2
    }
}
