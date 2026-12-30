package com.boardverse.app.domain.model

enum class LudoEventType {
    NONE,
    ROLLED_SIX,
    THREE_SIXES_FORFEIT,
    NO_LEGAL_MOVES,
    MOVED,
    CAPTURED,
    REACHED_HOME,
    WON
}

data class LudoEvent(
    val type: LudoEventType = LudoEventType.NONE,
    val actorName: String = "",
    val targetName: String = "",
    val tokenId: Int? = null
)

data class LudoPlayerState(
    val config: PlayerConfig,
    // 4 token progresses: 0 = home yard, 1..51 = main track, 52..56 = home column, 57 = finished
    val tokens: List<Int> = listOf(0, 0, 0, 0),
    val rollsCount: Int = 0,
    val capturesCount: Int = 0,
    val finishRank: Int? = null
) {
    val finishedCount: Int get() = tokens.count { it == 57 }
    val hasWon: Boolean get() = finishedCount == 4
}

data class LudoGameState(
    val players: List<LudoPlayerState> = emptyList(),
    val currentPlayerIndex: Int = 0,
    val diceValue: Int? = null,
    val consecutiveSixes: Int = 0,
    val awaitingMove: Boolean = false,
    val legalTokenIndices: List<Int> = emptyList(),
    val winnerPlayerIndex: Int? = null,
    val totalRolls: Int = 0,
    val elapsedSeconds: Long = 0L,
    val lastEvent: LudoEvent = LudoEvent(),
    val lastMovedPlayerIndex: Int? = null,
    val lastMovedTokenIndex: Int? = null
) {
    val currentPlayer: LudoPlayerState? get() = players.getOrNull(currentPlayerIndex)
    val isFinished: Boolean get() = winnerPlayerIndex != null
}
