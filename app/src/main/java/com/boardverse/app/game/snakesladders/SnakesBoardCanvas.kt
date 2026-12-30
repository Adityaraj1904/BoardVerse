package com.boardverse.app.game.snakesladders

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.boardverse.app.domain.model.PlayerColor
import com.boardverse.app.domain.model.SnakesGameState
import com.boardverse.app.domain.rules.SnakesBoardConfig
import com.boardverse.app.ui.components.toDarkColor
import com.boardverse.app.ui.components.toMainColor
import com.boardverse.app.ui.theme.BrandNavy
import com.boardverse.app.ui.theme.LadderGold
import com.boardverse.app.ui.theme.LadderRail
import com.boardverse.app.ui.theme.PlayerBlueSoft
import com.boardverse.app.ui.theme.PlayerGreenSoft
import com.boardverse.app.ui.theme.PlayerYellow
import com.boardverse.app.ui.theme.PlayerYellowSoft
import com.boardverse.app.ui.theme.SnakeCoralDark
import com.boardverse.app.ui.theme.SnakeCoralMain
import com.boardverse.app.ui.theme.SnakeGreenDark
import com.boardverse.app.ui.theme.SnakeGreenMain
import com.boardverse.app.ui.theme.SnakePurpleDark
import com.boardverse.app.ui.theme.SnakePurpleMain
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun SnakesBoardCanvas(
    state: SnakesGameState,
    modifier: Modifier = Modifier
) {
    val numberPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.LEFT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .shadow(10.dp, RoundedCornerShape(18.dp))
            .testTag("snakes_board_canvas"),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFFFFFCF6)
    ) {
        Canvas(modifier = Modifier) {
            val boardPx = size.width
            val cell = boardPx / SnakesBoardConfig.BOARD_SIZE.toFloat()

            // Tile palette inspired by warm playful tabletop boards
            val palette = listOf(
                Color(0xFFFFFEFB),
                PlayerGreenSoft.copy(alpha = 0.85f),
                PlayerYellowSoft.copy(alpha = 0.9f),
                PlayerBlueSoft.copy(alpha = 0.85f)
            )

            // Draw 10x10 alternating rows numbered 1..100
            for (row in 0 until SnakesBoardConfig.BOARD_SIZE) {
                for (col in 0 until SnakesBoardConfig.BOARD_SIZE) {
                    val sq = SnakesBoardConfig.gridCellToSquare(row, col)
                    val topLeft = Offset(col * cell, row * cell)
                    val tileColor = when {
                        sq == 100 -> PlayerYellow.copy(alpha = 0.55f)
                        sq == 1 -> Color(0xFFD6F5EA)
                        else -> palette[(row * 3 + col) % palette.size]
                    }
                    drawRect(color = tileColor, topLeft = topLeft, size = Size(cell, cell))
                    drawRect(
                        color = BrandNavy.copy(alpha = 0.08f),
                        topLeft = topLeft,
                        size = Size(cell, cell),
                        style = Stroke(width = 1.2f)
                    )

                    // Corner badge number stays readable beneath snakes/ladders
                    numberPaint.textSize = cell * 0.25f
                    numberPaint.color = if (sq == 100) 0xFF182640.toInt() else 0xFF283A5A.toInt()
                    drawContext.canvas.nativeCanvas.drawText(
                        sq.toString(),
                        topLeft.x + cell * 0.09f,
                        topLeft.y + cell * 0.28f,
                        numberPaint
                    )
                }
            }

            // Draw all ladders
            SnakesBoardConfig.LADDERS.forEach { (bottom, top) ->
                val (bx, by) = SnakesBoardConfig.squareCenterNormalized(bottom)
                val (tx, ty) = SnakesBoardConfig.squareCenterNormalized(top)
                drawWoodenLadder(
                    start = Offset(bx * boardPx, by * boardPx),
                    end = Offset(tx * boardPx, ty * boardPx),
                    cell = cell
                )
            }

            // Draw all snakes with alternating jewel tones
            val snakeStyles = listOf(
                SnakeGreenMain to SnakeGreenDark,
                SnakeCoralMain to SnakeCoralDark,
                SnakePurpleMain to SnakePurpleDark
            )
            SnakesBoardConfig.SNAKES.entries.forEachIndexed { idx, (head, tail) ->
                val (hx, hy) = SnakesBoardConfig.squareCenterNormalized(head)
                val (tx, ty) = SnakesBoardConfig.squareCenterNormalized(tail)
                val (mainColor, darkColor) = snakeStyles[idx % snakeStyles.size]
                drawFriendlySnake(
                    head = Offset(hx * boardPx, hy * boardPx),
                    tail = Offset(tx * boardPx, ty * boardPx),
                    cell = cell,
                    mainColor = mainColor,
                    darkColor = darkColor,
                    curveDir = if (idx % 2 == 0) 1f else -1f
                )
            }

            // Group players on same square for clean token fanning
            val activePlayers = state.players.filter { it.position >= 1 }
            val bySquare = activePlayers.groupBy { it.position }
            bySquare.forEach { (sq, playersOnSq) ->
                val (cxNorm, cyNorm) = SnakesBoardConfig.squareCenterNormalized(sq)
                val baseCenter = Offset(cxNorm * boardPx, cyNorm * boardPx)
                val count = playersOnSq.size
                playersOnSq.forEachIndexed { idx, player ->
                    val offsetDelta = if (count == 1) {
                        Offset.Zero
                    } else {
                        val spread = cell * 0.19f
                        val angle = (2 * PI * idx / count).toFloat()
                        Offset(cos(angle) * spread, sin(angle) * spread)
                    }
                    val isCurrent = state.players.indexOf(player) == state.currentPlayerIndex && !state.isFinished
                    drawSnakesPawn(
                        center = baseCenter + offsetDelta,
                        radius = if (count > 1) cell * 0.24f else cell * 0.30f,
                        color = player.config.color,
                        isCurrent = isCurrent
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawWoodenLadder(start: Offset, end: Offset, cell: Float) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    val nx = -dy / len
    val ny = dx / len
    val halfWidth = cell * 0.18f

    val sLeft = Offset(start.x + nx * halfWidth, start.y + ny * halfWidth)
    val eLeft = Offset(end.x + nx * halfWidth, end.y + ny * halfWidth)
    val sRight = Offset(start.x - nx * halfWidth, start.y - ny * halfWidth)
    val eRight = Offset(end.x - nx * halfWidth, end.y - ny * halfWidth)

    // Subtle ground shadow
    drawLine(
        color = Color.Black.copy(alpha = 0.12f),
        start = sLeft + Offset(4f, 6f),
        end = eLeft + Offset(4f, 6f),
        strokeWidth = cell * 0.11f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color.Black.copy(alpha = 0.12f),
        start = sRight + Offset(4f, 6f),
        end = eRight + Offset(4f, 6f),
        strokeWidth = cell * 0.11f,
        cap = StrokeCap.Round
    )

    // Rungs
    val rungs = (len / (cell * 0.55f)).toInt().coerceIn(3, 12)
    for (i in 1..rungs) {
        val t = i.toFloat() / (rungs + 1)
        val p1 = Offset(sLeft.x + (eLeft.x - sLeft.x) * t, sLeft.y + (eLeft.y - sLeft.y) * t)
        val p2 = Offset(sRight.x + (eRight.x - sRight.x) * t, sRight.y + (eRight.y - sRight.y) * t)
        drawLine(LadderRail, p1, p2, strokeWidth = cell * 0.085f, cap = StrokeCap.Round)
        drawLine(LadderGold, p1, p2, strokeWidth = cell * 0.048f, cap = StrokeCap.Round)
    }

    // Side rails
    drawLine(LadderRail, sLeft, eLeft, strokeWidth = cell * 0.105f, cap = StrokeCap.Round)
    drawLine(LadderGold, sLeft, eLeft, strokeWidth = cell * 0.055f, cap = StrokeCap.Round)
    drawLine(LadderRail, sRight, eRight, strokeWidth = cell * 0.105f, cap = StrokeCap.Round)
    drawLine(LadderGold, sRight, eRight, strokeWidth = cell * 0.055f, cap = StrokeCap.Round)
}

private fun DrawScope.drawFriendlySnake(
    head: Offset,
    tail: Offset,
    cell: Float,
    mainColor: Color,
    darkColor: Color,
    curveDir: Float
) {
    val dx = tail.x - head.x
    val dy = tail.y - head.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    val nx = -dy / len * curveDir
    val ny = dx / len * curveDir
    val amp = cell * 0.65f

    val c1 = Offset(head.x + dx * 0.30f + nx * amp, head.y + dy * 0.30f + ny * amp)
    val c2 = Offset(head.x + dx * 0.70f - nx * amp, head.y + dy * 0.70f - ny * amp)

    val path = Path().apply {
        moveTo(head.x, head.y)
        cubicTo(c1.x, c1.y, c2.x, c2.y, tail.x, tail.y)
    }

    // Soft shadow under snake body
    val shadowPath = Path().apply {
        moveTo(head.x + 4f, head.y + 6f)
        cubicTo(c1.x + 4f, c1.y + 6f, c2.x + 4f, c2.y + 6f, tail.x + 4f, tail.y + 6f)
    }
    drawPath(
        shadowPath,
        color = Color.Black.copy(alpha = 0.14f),
        style = Stroke(width = cell * 0.25f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Outer dark body outline
    drawPath(
        path,
        color = darkColor.copy(alpha = 0.9f),
        style = Stroke(width = cell * 0.24f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Inner vivid body
    drawPath(
        path,
        color = mainColor.copy(alpha = 0.88f),
        style = Stroke(width = cell * 0.16f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Friendly subtle dorsal highlight dashes
    drawPath(
        path,
        color = Color.White.copy(alpha = 0.35f),
        style = Stroke(width = cell * 0.05f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Snake head
    val headRadius = cell * 0.24f
    drawCircle(color = darkColor, radius = headRadius, center = head)
    drawCircle(color = mainColor, radius = headRadius * 0.84f, center = head)

    // Eyes
    val eyeOffset = headRadius * 0.35f
    drawCircle(Color.White, radius = headRadius * 0.28f, center = Offset(head.x - eyeOffset, head.y - eyeOffset * 0.55f))
    drawCircle(Color.White, radius = headRadius * 0.28f, center = Offset(head.x + eyeOffset, head.y - eyeOffset * 0.55f))
    drawCircle(BrandNavy, radius = headRadius * 0.14f, center = Offset(head.x - eyeOffset, head.y - eyeOffset * 0.55f))
    drawCircle(BrandNavy, radius = headRadius * 0.14f, center = Offset(head.x + eyeOffset, head.y - eyeOffset * 0.55f))
}

private fun DrawScope.drawSnakesPawn(
    center: Offset,
    radius: Float,
    color: PlayerColor,
    isCurrent: Boolean
) {
    if (isCurrent) {
        drawCircle(
            color = Color.White,
            radius = radius * 1.28f,
            center = center
        )
        drawCircle(
            color = color.toMainColor().copy(alpha = 0.7f),
            radius = radius * 1.38f,
            center = center,
            style = Stroke(width = radius * 0.2f)
        )
    }
    drawCircle(
        color = Color.Black.copy(alpha = 0.26f),
        radius = radius * 0.96f,
        center = Offset(center.x, center.y + radius * 0.18f)
    )
    drawCircle(Color.White, radius = radius, center = center)
    drawCircle(color.toMainColor(), radius = radius * 0.78f, center = center)
    drawCircle(color.toDarkColor().copy(alpha = 0.35f), radius = radius * 0.5f, center = center)
    drawCircle(
        Color.White.copy(alpha = 0.7f),
        radius = radius * 0.22f,
        center = Offset(center.x - radius * 0.22f, center.y - radius * 0.22f)
    )
}
