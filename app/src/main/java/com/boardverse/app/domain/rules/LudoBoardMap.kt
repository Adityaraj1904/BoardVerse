package com.boardverse.app.domain.rules

import com.boardverse.app.domain.model.GridCell
import com.boardverse.app.domain.model.PlayerColor

/**
 * Single source of truth for the classic 15x15 Ludo board geometry and path mapping.
 */
object LudoBoardMap {
    const val BOARD_SIZE = 15
    const val TRACK_LENGTH = 52
    const val HOME_FINISH_PROGRESS = 57
    const val HOME_COLUMN_START_PROGRESS = 52

    // Clockwise 52-cell outer path starting from Red's start square (6, 1)
    val MAIN_TRACK: List<GridCell> = listOf(
        // 0..4: Red lane heading right
        GridCell(6, 1), GridCell(6, 2), GridCell(6, 3), GridCell(6, 4), GridCell(6, 5),
        // 5..10: Top arm left column heading up
        GridCell(5, 6), GridCell(4, 6), GridCell(3, 6), GridCell(2, 6), GridCell(1, 6), GridCell(0, 6),
        // 11: Top middle (Green home entry)
        GridCell(0, 7),
        // 12..17: Top arm right column heading down (Green start = 13)
        GridCell(0, 8), GridCell(1, 8), GridCell(2, 8), GridCell(3, 8), GridCell(4, 8), GridCell(5, 8),
        // 18..23: Right arm top row heading right
        GridCell(6, 9), GridCell(6, 10), GridCell(6, 11), GridCell(6, 12), GridCell(6, 13), GridCell(6, 14),
        // 24: Right middle (Yellow home entry)
        GridCell(7, 14),
        // 25..30: Right arm bottom row heading left (Yellow start = 26)
        GridCell(8, 14), GridCell(8, 13), GridCell(8, 12), GridCell(8, 11), GridCell(8, 10), GridCell(8, 9),
        // 31..36: Bottom arm right column heading down
        GridCell(9, 8), GridCell(10, 8), GridCell(11, 8), GridCell(12, 8), GridCell(13, 8), GridCell(14, 8),
        // 37: Bottom middle (Blue home entry)
        GridCell(14, 7),
        // 38..43: Bottom arm left column heading up (Blue start = 39)
        GridCell(14, 6), GridCell(13, 6), GridCell(12, 6), GridCell(11, 6), GridCell(10, 6), GridCell(9, 6),
        // 44..49: Left arm bottom row heading left
        GridCell(8, 5), GridCell(8, 4), GridCell(8, 3), GridCell(8, 2), GridCell(8, 1), GridCell(8, 0),
        // 50: Left middle (Red home entry)
        GridCell(7, 0),
        // 51: Top-left corner square leading back to 0
        GridCell(6, 0)
    )

    val SAFE_TRACK_INDICES: Set<Int> = setOf(0, 8, 13, 21, 26, 34, 39, 47)

    val HOME_COLUMNS: Map<PlayerColor, List<GridCell>> = mapOf(
        PlayerColor.RED to listOf(
            GridCell(7, 1), GridCell(7, 2), GridCell(7, 3), GridCell(7, 4), GridCell(7, 5)
        ),
        PlayerColor.GREEN to listOf(
            GridCell(1, 7), GridCell(2, 7), GridCell(3, 7), GridCell(4, 7), GridCell(5, 7)
        ),
        PlayerColor.YELLOW to listOf(
            GridCell(7, 13), GridCell(7, 12), GridCell(7, 11), GridCell(7, 10), GridCell(7, 9)
        ),
        PlayerColor.BLUE to listOf(
            GridCell(13, 7), GridCell(12, 7), GridCell(11, 7), GridCell(10, 7), GridCell(9, 7)
        )
    )

    // Exact fractional center coordinates for the 4 tokens in each yard (within 15x15 space)
    val YARD_TOKEN_SLOTS: Map<PlayerColor, List<Pair<Float, Float>>> = mapOf(
        PlayerColor.RED to listOf(
            2.15f to 2.15f, 2.15f to 3.85f, 3.85f to 2.15f, 3.85f to 3.85f
        ),
        PlayerColor.GREEN to listOf(
            2.15f to 11.15f, 2.15f to 12.85f, 3.85f to 11.15f, 3.85f to 12.85f
        ),
        PlayerColor.YELLOW to listOf(
            11.15f to 11.15f, 11.15f to 12.85f, 12.85f to 11.15f, 12.85f to 12.85f
        ),
        PlayerColor.BLUE to listOf(
            11.15f to 2.15f, 11.15f to 3.85f, 12.85f to 2.15f, 12.85f to 3.85f
        )
    )

    // Fractional coordinates inside center finishing triangle
    val FINISH_SLOTS: Map<PlayerColor, List<Pair<Float, Float>>> = mapOf(
        PlayerColor.RED to listOf(
            7.1f to 6.35f, 7.5f to 6.35f, 7.9f to 6.35f, 7.5f to 6.68f
        ),
        PlayerColor.GREEN to listOf(
            6.35f to 7.1f, 6.35f to 7.5f, 6.35f to 7.9f, 6.68f to 7.5f
        ),
        PlayerColor.YELLOW to listOf(
            7.1f to 8.65f, 7.5f to 8.65f, 7.9f to 8.65f, 7.5f to 8.32f
        ),
        PlayerColor.BLUE to listOf(
            8.65f to 7.1f, 8.65f to 7.5f, 8.65f to 7.9f, 8.32f to 7.5f
        )
    )

    fun globalTrackIndex(color: PlayerColor, progress: Int): Int? {
        if (progress !in 1..51) return null
        return (color.startTrackIndex + progress - 1) % TRACK_LENGTH
    }

    fun isSafeProgress(color: PlayerColor, progress: Int): Boolean {
        if (progress == 0 || progress >= HOME_COLUMN_START_PROGRESS) return true
        val trackIdx = globalTrackIndex(color, progress) ?: return true
        return trackIdx in SAFE_TRACK_INDICES
    }

    /**
     * Returns (rowFloat, colFloat) cell-center coordinates in 0f..15f board space.
     */
    fun tokenBoardPosition(color: PlayerColor, tokenIndex: Int, progress: Int): Pair<Float, Float> {
        return when {
            progress == 0 -> YARD_TOKEN_SLOTS.getValue(color)[tokenIndex]
            progress in 1..51 -> {
                val cell = MAIN_TRACK[globalTrackIndex(color, progress)!!]
                (cell.row + 0.5f) to (cell.col + 0.5f)
            }
            progress in 52..56 -> {
                val cell = HOME_COLUMNS.getValue(color)[progress - 52]
                (cell.row + 0.5f) to (cell.col + 0.5f)
            }
            else -> FINISH_SLOTS.getValue(color)[tokenIndex]
        }
    }
}
