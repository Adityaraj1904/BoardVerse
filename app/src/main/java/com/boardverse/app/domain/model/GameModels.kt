package com.boardverse.app.domain.model

import kotlin.random.Random

enum class GameType {
    LUDO,
    SNAKES
}

enum class PlayerColor(
    val displayKey: String,
    val startTrackIndex: Int
) {
    RED("red", 0),
    GREEN("green", 13),
    YELLOW("yellow", 26),
    BLUE("blue", 39)
}

enum class PlayerType {
    HUMAN,
    COMPUTER
}

enum class AiDifficulty {
    EASY,
    MEDIUM,
    HARD
}

enum class AvatarStyle(val symbol: String) {
    CROWN("crown"),
    ROCKET("rocket"),
    STAR("star"),
    BOLT("bolt"),
    PET("paw"),
    SHIELD("shield")
}

data class PlayerConfig(
    val id: Int,
    val name: String,
    val color: PlayerColor,
    val type: PlayerType,
    val difficulty: AiDifficulty = AiDifficulty.MEDIUM,
    val avatar: AvatarStyle = AvatarStyle.CROWN
)

data class PlayerStanding(
    val rank: Int,
    val name: String,
    val color: PlayerColor,
    val isHuman: Boolean,
    val primaryStat: Int,
    val secondaryStat: Int,
    val rolls: Int
)

fun interface DiceRoller {
    fun roll(): Int
}

class RandomDiceRoller(private val random: Random = Random.Default) : DiceRoller {
    override fun roll(): Int = random.nextInt(1, 7)
}

data class GridCell(val row: Int, val col: Int)
