package com.boardverse.app.domain.rules

import com.boardverse.app.domain.model.GridCell

/**
 * Fixed, verified configuration for the 10x10 Snakes & Ladders board.
 * All 32 start/end squares are distinct to avoid chaining or ambiguous overlaps.
 */
object SnakesBoardConfig {
    const val BOARD_SIZE = 10
    const val MAX_SQUARE = 100

    val LADDERS: Map<Int, Int> = mapOf(
        4 to 25,
        13 to 46,
        27 to 53,
        33 to 49,
        42 to 63,
        50 to 69,
        62 to 81,
        74 to 92
    )

    val SNAKES: Map<Int, Int> = mapOf(
        28 to 10,
        40 to 3,
        54 to 31,
        66 to 45,
        76 to 58,
        89 to 52,
        95 to 72,
        99 to 41
    )

    /**
     * Converts board square (1..100) into 0-based (row, col) with classic alternating rows.
     * Square 1 is bottom-left (9, 0), square 10 is (9, 9), square 11 is (8, 9), square 100 is (0, 0).
     */
    fun squareToGridCell(square: Int): GridCell {
        val clamped = square.coerceIn(1, MAX_SQUARE)
        val rowFromBottom = (clamped - 1) / BOARD_SIZE
        val colOffset = (clamped - 1) % BOARD_SIZE
        val row = (BOARD_SIZE - 1) - rowFromBottom
        val col = if (rowFromBottom % 2 == 0) colOffset else (BOARD_SIZE - 1) - colOffset
        return GridCell(row, col)
    }

    fun gridCellToSquare(row: Int, col: Int): Int {
        val rowFromBottom = (BOARD_SIZE - 1) - row
        val colOffset = if (rowFromBottom % 2 == 0) col else (BOARD_SIZE - 1) - col
        return rowFromBottom * BOARD_SIZE + colOffset + 1
    }

    fun squareCenterNormalized(square: Int): Pair<Float, Float> {
        val cell = squareToGridCell(square)
        return (cell.col + 0.5f) / BOARD_SIZE to (cell.row + 0.5f) / BOARD_SIZE
    }
}
