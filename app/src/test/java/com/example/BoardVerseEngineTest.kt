package com.example

import com.boardverse.app.domain.ai.LudoAiStrategy
import com.boardverse.app.domain.engine.LudoGameEngine
import com.boardverse.app.domain.engine.SnakesAndLaddersEngine
import com.boardverse.app.domain.model.AiDifficulty
import com.boardverse.app.domain.model.LudoEventType
import com.boardverse.app.domain.model.PlayerColor
import com.boardverse.app.domain.model.PlayerConfig
import com.boardverse.app.domain.model.PlayerType
import com.boardverse.app.domain.model.SnakesEventType
import com.boardverse.app.domain.rules.LudoBoardMap
import com.boardverse.app.domain.rules.SnakesBoardConfig
import com.boardverse.app.utils.StateSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardVerseEngineTest {

    private val twoPlayers = listOf(
        PlayerConfig(0, "Alice", PlayerColor.RED, PlayerType.HUMAN),
        PlayerConfig(1, "Bot", PlayerColor.GREEN, PlayerType.COMPUTER, AiDifficulty.HARD)
    )

    @Test
    fun ludoRequiresSixToLeaveHome() {
        val engine = LudoGameEngine()
        val start = engine.createGame(twoPlayers)
        val rolledFour = engine.rollDice(start, forcedDice = 4)
        assertFalse(rolledFour.awaitingMove)
        assertEquals(LudoEventType.NO_LEGAL_MOVES, rolledFour.lastEvent.type)
        assertEquals(1, rolledFour.currentPlayerIndex)

        val rolledSix = engine.rollDice(start, forcedDice = 6)
        assertTrue(rolledSix.awaitingMove)
        assertEquals(listOf(0, 1, 2, 3), rolledSix.legalTokenIndices)

        val afterMove = engine.applyMove(rolledSix, 0)
        assertEquals(1, afterMove.players[0].tokens[0])
        // Rolling 6 grants an extra turn
        assertEquals(0, afterMove.currentPlayerIndex)
    }

    @Test
    fun ludoThreeConsecutiveSixesForfeitTurn() {
        val engine = LudoGameEngine()
        var s = engine.createGame(twoPlayers)
        s = engine.rollDice(s, forcedDice = 6)
        s = engine.applyMove(s, 0)
        s = engine.rollDice(s, forcedDice = 6)
        s = engine.applyMove(s, 1)
        s = engine.rollDice(s, forcedDice = 6)

        assertEquals(LudoEventType.THREE_SIXES_FORFEIT, s.lastEvent.type)
        assertEquals(1, s.currentPlayerIndex)
        assertEquals(0, s.consecutiveSixes)
    }

    @Test
    fun ludoCaptureSendsOpponentHomeAndRespectsSafeSquares() {
        val engine = LudoGameEngine()
        var s = engine.createGame(twoPlayers)
        // Red token 0 at progress 15 -> global track 14 (not safe)
        // Green token 0 at progress 2 -> global track (13+1)=14 (not safe)
        val p0 = s.players[0].copy(tokens = listOf(14, 0, 0, 0))
        val p1 = s.players[1].copy(tokens = listOf(2, 0, 0, 0))
        s = s.copy(players = listOf(p0, p1), currentPlayerIndex = 0)

        val rolled = engine.rollDice(s, forcedDice = 1)
        val after = engine.applyMove(rolled, 0)
        assertEquals(LudoEventType.CAPTURED, after.lastEvent.type)
        assertEquals(0, after.players[1].tokens[0])
        assertEquals(1, after.players[0].capturesCount)
        assertEquals(0, after.currentPlayerIndex) // Extra turn on capture

        // Safe square test: track index 13 is Green's start square (safe)
        val p0Safe = s.players[0].copy(tokens = listOf(13, 0, 0, 0)) // +1 = progress 14 -> global 13 (SAFE)
        val p1Safe = s.players[1].copy(tokens = listOf(1, 0, 0, 0)) // global 13
        val safeState = engine.rollDice(
            s.copy(players = listOf(p0Safe, p1Safe), currentPlayerIndex = 0),
            forcedDice = 1
        )
        val afterSafe = engine.applyMove(safeState, 0)
        assertEquals(1, afterSafe.players[1].tokens[0]) // NOT captured!
    }

    @Test
    fun ludoExactHomeEntryAndWinDetection() {
        val engine = LudoGameEngine()
        val p0 = engine.createGame(twoPlayers).players[0].copy(
            tokens = listOf(57, 57, 57, 55)
        )
        val p1 = engine.createGame(twoPlayers).players[1]
        val state = engine.createGame(twoPlayers).copy(players = listOf(p0, p1))

        val overshoot = engine.rollDice(state, forcedDice = 4)
        assertEquals(LudoEventType.NO_LEGAL_MOVES, overshoot.lastEvent.type)

        val exact = engine.rollDice(state, forcedDice = 2)
        val won = engine.applyMove(exact, 3)
        assertTrue(won.isFinished)
        assertEquals(0, won.winnerPlayerIndex)
        assertEquals(LudoEventType.WON, won.lastEvent.type)
    }

    @Test
    fun ludoAiAlwaysReturnsLegalMoveAcrossDifficulties() {
        val engine = LudoGameEngine()
        val p0 = engine.createGame(twoPlayers).players[0].copy(tokens = listOf(55, 10, 0, 0))
        val p1 = engine.createGame(twoPlayers).players[1].copy(tokens = listOf(3, 18, 0, 0))
        val state = engine.rollDice(
            engine.createGame(twoPlayers).copy(players = listOf(p0, p1)),
            forcedDice = 2
        )
        AiDifficulty.entries.forEach { diff ->
            val choice = LudoAiStrategy.chooseToken(state, diff)
            assertNotNull(choice)
            assertTrue(choice in state.legalTokenIndices)
        }
    }

    @Test
    fun ludoTrackMappingIsExactLoop() {
        assertEquals(52, LudoBoardMap.MAIN_TRACK.size)
        assertEquals(52, LudoBoardMap.MAIN_TRACK.toSet().size)
        // Red home entry is cell 50 (7,0), next step enters home column (7,1)
        assertEquals(7, LudoBoardMap.HOME_COLUMNS.getValue(PlayerColor.RED).first().row)
        assertEquals(1, LudoBoardMap.HOME_COLUMNS.getValue(PlayerColor.RED).first().col)
    }

    @Test
    fun snakesBoardHasAlternatingRowsAndDistinctTransitions() {
        assertEquals(1, SnakesBoardConfig.gridCellToSquare(9, 0))
        assertEquals(10, SnakesBoardConfig.gridCellToSquare(9, 9))
        assertEquals(11, SnakesBoardConfig.gridCellToSquare(8, 9))
        assertEquals(20, SnakesBoardConfig.gridCellToSquare(8, 0))
        assertEquals(100, SnakesBoardConfig.gridCellToSquare(0, 0))

        val allPoints = SnakesBoardConfig.LADDERS.keys +
            SnakesBoardConfig.LADDERS.values +
            SnakesBoardConfig.SNAKES.keys +
            SnakesBoardConfig.SNAKES.values
        assertEquals(32, allPoints.toSet().size)
    }

    @Test
    fun snakesLadderSnakeOvershootAndWinWork() {
        val engine = SnakesAndLaddersEngine()
        var s = engine.createGame(twoPlayers)

        // Square 0 + 4 -> ladder bottom 4 -> top 25
        s = engine.rollAndMove(s, forcedDice = 4)
        assertEquals(SnakesEventType.CLIMBED_LADDER, s.lastEvent.type)
        assertEquals(25, s.players[0].position)

        // Test snake: place player 1 at 26, roll 2 -> 28 -> tail 10
        s = s.copy(players = listOf(s.players[0], s.players[1].copy(position = 26)), currentPlayerIndex = 1)
        s = engine.rollAndMove(s, forcedDice = 2)
        assertEquals(SnakesEventType.BITTEN_BY_SNAKE, s.lastEvent.type)
        assertEquals(10, s.players[1].position)

        // Overshoot near 100
        s = s.copy(players = listOf(s.players[0].copy(position = 97), s.players[1]), currentPlayerIndex = 0)
        s = engine.rollAndMove(s, forcedDice = 5)
        assertEquals(SnakesEventType.OVERSHOOT, s.lastEvent.type)
        assertEquals(97, s.players[0].position)

        // Exact roll to win
        s = s.copy(currentPlayerIndex = 0)
        s = engine.rollAndMove(s, forcedDice = 3)
        assertTrue(s.isFinished)
        assertEquals(0, s.winnerPlayerIndex)
        assertEquals(100, s.players[0].position)
    }

    @Test
    fun saveAndRestoreSerializesBothGamesFaithfully() {
        val ludoEngine = LudoGameEngine()
        val ludo = ludoEngine.rollDice(ludoEngine.createGame(twoPlayers), forcedDice = 6)
        val decodedLudo = StateSerializer.decodeLudo(StateSerializer.encodeLudo(ludo))
        assertEquals(ludo, decodedLudo)

        val snakesEngine = SnakesAndLaddersEngine()
        val snakes = snakesEngine.rollAndMove(snakesEngine.createGame(twoPlayers), forcedDice = 4)
        val decodedSnakes = StateSerializer.decodeSnakes(StateSerializer.encodeSnakes(snakes))
        assertEquals(snakes, decodedSnakes)
    }
}
