package com.boardverse.app.domain.model

enum class SnakesEventType {
    NONE,
    MOVED,
    CLIMBED_LADDER,
    BITTEN_BY_SNAKE,
    OVERSHOOT,
    EXTRA_TURN_SIX,
    WON
}

data class SnakesEvent(
    val type: SnakesEventType = SnakesEventType.NONE,
    val actorName: String = "",
    val fromSquare: Int = 0,
    val toSquare: Int = 0,
    val neededForExact: Int = 0
)

data class SnakesPlayerState(
    val config: PlayerConfig,
    // 0 = before square 1, 1..100 = board square
    val position: Int = 0,
    val rollsCount: Int = 0,
    val laddersClimbed: Int = 0,
    val snakesHit: Int = 0
)

data class SnakesGameState(
    val players: List<SnakesPlayerState> = emptyList(),
    val currentPlayerIndex: Int = 0,
    val diceValue: Int? = null,
    val winnerPlayerIndex: Int? = null,
    val totalRolls: Int = 0,
    val elapsedSeconds: Long = 0L,
    val lastEvent: SnakesEvent = SnakesEvent(),
    val lastMovedPlayerIndex: Int? = null
) {
    val currentPlayer: SnakesPlayerState? get() = players.getOrNull(currentPlayerIndex)
    val isFinished: Boolean get() = winnerPlayerIndex != null
}
