package com.boardverse.app.game.ludo

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.boardverse.app.domain.model.LudoGameState
import com.boardverse.app.domain.model.PlayerColor
import com.boardverse.app.domain.model.PlayerType
import com.boardverse.app.domain.rules.LudoBoardMap
import com.boardverse.app.ui.components.toDarkColor
import com.boardverse.app.ui.components.toMainColor
import com.boardverse.app.ui.components.toSoftColor
import com.boardverse.app.ui.theme.BrandNavy
import com.boardverse.app.ui.theme.NeutralOutline
import com.boardverse.app.ui.theme.PlayerBlue
import com.boardverse.app.ui.theme.PlayerGreen
import com.boardverse.app.ui.theme.PlayerRed
import com.boardverse.app.ui.theme.PlayerYellow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun LudoBoardCanvas(
    state: LudoGameState,
    onTokenTap: (tokenIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "token_glow")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(680, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val canHumanSelect = state.awaitingMove &&
        state.currentPlayer?.config?.type == PlayerType.HUMAN

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .shadow(10.dp, RoundedCornerShape(18.dp))
            .testTag("ludo_board_canvas"),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFFFFFCF6)
    ) {
        Canvas(
            modifier = Modifier
                .pointerInput(state.currentPlayerIndex, state.legalTokenIndices, state.awaitingMove, state.players) {
                    detectTapGestures { tapOffset ->
                        if (!canHumanSelect) return@detectTapGestures
                        val cell = size.width / LudoBoardMap.BOARD_SIZE.toFloat()
                        val mover = state.currentPlayer ?: return@detectTapGestures
                        var bestToken: Int? = null
                        var bestDist = cell * 1.15f
                        state.legalTokenIndices.forEach { tIdx ->
                            val prog = mover.tokens[tIdx]
                            val (r, c) = LudoBoardMap.tokenBoardPosition(mover.config.color, tIdx, prog)
                            val cx = c * cell
                            val cy = r * cell
                            val d = hypot(tapOffset.x - cx, tapOffset.y - cy)
                            if (d < bestDist) {
                                bestDist = d
                                bestToken = tIdx
                            }
                        }
                        bestToken?.let { onTokenTap(it) }
                    }
                }
        ) {
            val boardPx = size.width
            val cell = boardPx / LudoBoardMap.BOARD_SIZE.toFloat()

            // Base cream board surface
            drawRect(color = Color(0xFFFFFCF6), size = size)

            // Draw the 4 corner yards
            drawYard(0, 0, PlayerColor.RED, cell)
            drawYard(0, 9, PlayerColor.GREEN, cell)
            drawYard(9, 9, PlayerColor.YELLOW, cell)
            drawYard(9, 0, PlayerColor.BLUE, cell)

            // Active player corner highlight border
            state.currentPlayer?.let { active ->
                val (yr, yc) = when (active.config.color) {
                    PlayerColor.RED -> 0 to 0
                    PlayerColor.GREEN -> 0 to 9
                    PlayerColor.YELLOW -> 9 to 9
                    PlayerColor.BLUE -> 9 to 0
                }
                drawRect(
                    color = Color.White.copy(alpha = 0.25f + 0.3f * pulse),
                    topLeft = Offset(yc * cell, yr * cell),
                    size = Size(cell * 6f, cell * 6f),
                    style = Stroke(width = cell * 0.16f)
                )
            }

            // Draw main track cells
            LudoBoardMap.MAIN_TRACK.forEachIndexed { idx, gc ->
                val bg = when (idx) {
                    0 -> PlayerRed.copy(alpha = 0.85f)
                    13 -> PlayerGreen.copy(alpha = 0.85f)
                    26 -> PlayerYellow.copy(alpha = 0.9f)
                    39 -> PlayerBlue.copy(alpha = 0.85f)
                    else -> Color(0xFFFFFEFA)
                }
                val topLeft = Offset(gc.col * cell, gc.row * cell)
                drawRect(color = bg, topLeft = topLeft, size = Size(cell, cell))
                drawRect(
                    color = NeutralOutline,
                    topLeft = topLeft,
                    size = Size(cell, cell),
                    style = Stroke(width = 1.2f)
                )
                if (idx in LudoBoardMap.SAFE_TRACK_INDICES) {
                    val starColor = if (idx % 13 == 0) Color.White else Color(0xFFE0A800)
                    drawStar(
                        center = Offset(topLeft.x + cell / 2f, topLeft.y + cell / 2f),
                        outerRadius = cell * 0.30f,
                        color = starColor
                    )
                }
            }

            // Draw colored home columns
            LudoBoardMap.HOME_COLUMNS.forEach { (color, cells) ->
                cells.forEach { gc ->
                    val topLeft = Offset(gc.col * cell, gc.row * cell)
                    drawRect(
                        color = color.toMainColor().copy(alpha = 0.85f),
                        topLeft = topLeft,
                        size = Size(cell, cell)
                    )
                    drawRect(
                        color = Color.White.copy(alpha = 0.7f),
                        topLeft = topLeft,
                        size = Size(cell, cell),
                        style = Stroke(width = 1.2f)
                    )
                }
            }

            // Center finish triangles (6..8, 6..8)
            val cLeft = 6f * cell
            val cTop = 6f * cell
            val cRight = 9f * cell
            val cBottom = 9f * cell
            val cMidX = 7.5f * cell
            val cMidY = 7.5f * cell

            drawTriangle(Offset(cLeft, cTop), Offset(cLeft, cBottom), Offset(cMidX, cMidY), PlayerRed)
            drawTriangle(Offset(cLeft, cTop), Offset(cRight, cTop), Offset(cMidX, cMidY), PlayerGreen)
            drawTriangle(Offset(cRight, cTop), Offset(cRight, cBottom), Offset(cMidX, cMidY), PlayerYellow)
            drawTriangle(Offset(cLeft, cBottom), Offset(cRight, cBottom), Offset(cMidX, cMidY), PlayerBlue)
            drawRect(
                color = Color.White,
                topLeft = Offset(cLeft, cTop),
                size = Size(cell * 3f, cell * 3f),
                style = Stroke(width = 2.5f)
            )
            // Center gold medallion
            drawCircle(Color.White, radius = cell * 0.42f, center = Offset(cMidX, cMidY))
            drawStar(Offset(cMidX, cMidY), outerRadius = cell * 0.28f, color = PlayerYellow)

            // Draw subtle board border
            drawRoundRect(
                color = BrandNavy.copy(alpha = 0.14f),
                topLeft = Offset(0f, 0f),
                size = size,
                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                style = Stroke(width = 3f)
            )

            // Group tokens occupying the same board square so stacked tokens fan neatly
            data class TokenRender(
                val playerIdx: Int,
                val tokenIdx: Int,
                val color: PlayerColor,
                val progress: Int,
                val row: Float,
                val col: Float,
                val isLegal: Boolean
            )

            val allTokens = buildList {
                state.players.forEachIndexed { pIdx, player ->
                    player.tokens.forEachIndexed { tIdx, prog ->
                        val (r, c) = LudoBoardMap.tokenBoardPosition(player.config.color, tIdx, prog)
                        val isLegal = canHumanSelect &&
                            pIdx == state.currentPlayerIndex &&
                            tIdx in state.legalTokenIndices
                        add(TokenRender(pIdx, tIdx, player.config.color, prog, r, c, isLegal))
                    }
                }
            }

            // Stack offsets for tokens sharing the exact same cell on main track or home column
            val grouped = allTokens.groupBy { token ->
                if (token.progress in 1..56) {
                    "${(token.row * 10).toInt()}_${(token.col * 10).toInt()}"
                } else {
                    "unique_${token.playerIdx}_${token.tokenIdx}"
                }
            }

            // Draw non-legal tokens first, then pulsing legal tokens on top
            val orderedGroups = grouped.values.sortedBy { g -> if (g.any { it.isLegal }) 1 else 0 }
            orderedGroups.forEach { group ->
                val count = group.size
                group.forEachIndexed { idx, tok ->
                    val offsetDelta = if (count == 1) {
                        Offset.Zero
                    } else {
                        val spread = cell * 0.17f
                        val angle = (2 * PI * idx / count).toFloat()
                        Offset(cos(angle) * spread, sin(angle) * spread)
                    }
                    val center = Offset(tok.col * cell, tok.row * cell) + offsetDelta
                    val radius = when {
                        tok.progress == 57 -> cell * 0.22f
                        count > 1 -> cell * 0.26f
                        else -> cell * 0.34f
                    }
                    drawLudoToken(
                        center = center,
                        radius = radius,
                        color = tok.color,
                        isLegal = tok.isLegal,
                        pulse = pulse
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawYard(startRow: Int, startCol: Int, color: PlayerColor, cell: Float) {
    val topLeft = Offset(startCol * cell, startRow * cell)
    val yardSize = Size(cell * 6f, cell * 6f)
    drawRect(color = color.toMainColor(), topLeft = topLeft, size = yardSize)

    // White inner box
    val pad = cell * 0.95f
    drawRoundRect(
        color = Color(0xFFFFFEFA),
        topLeft = Offset(topLeft.x + pad, topLeft.y + pad),
        size = Size(yardSize.width - pad * 2f, yardSize.height - pad * 2f),
        cornerRadius = CornerRadius(cell * 0.55f, cell * 0.55f)
    )

    // Subtle soft tinted spots for 4 tokens
    LudoBoardMap.YARD_TOKEN_SLOTS.getValue(color).forEach { (r, c) ->
        val center = Offset(c * cell, r * cell)
        drawCircle(color = color.toSoftColor(), radius = cell * 0.62f, center = center)
        drawCircle(
            color = color.toMainColor().copy(alpha = 0.5f),
            radius = cell * 0.62f,
            center = center,
            style = Stroke(width = 2.5f)
        )
    }
}

private fun DrawScope.drawTriangle(p1: Offset, p2: Offset, p3: Offset, color: Color) {
    val path = Path().apply {
        moveTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        lineTo(p3.x, p3.y)
        close()
    }
    drawPath(path, color = color)
    drawPath(path, color = Color.White.copy(alpha = 0.65f), style = Stroke(width = 1.6f))
}

private fun DrawScope.drawStar(center: Offset, outerRadius: Float, color: Color) {
    val innerRadius = outerRadius * 0.45f
    val path = Path()
    for (i in 0 until 10) {
        val angle = (-PI / 2.0 + i * PI / 5.0)
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color)
}

private fun DrawScope.drawLudoToken(
    center: Offset,
    radius: Float,
    color: PlayerColor,
    isLegal: Boolean,
    pulse: Float
) {
    if (isLegal) {
        drawCircle(
            color = Color.White.copy(alpha = 0.9f),
            radius = radius * (1.28f + 0.25f * pulse),
            center = center
        )
        drawCircle(
            color = color.toMainColor().copy(alpha = 0.55f + 0.4f * pulse),
            radius = radius * (1.36f + 0.28f * pulse),
            center = center,
            style = Stroke(width = radius * 0.22f)
        )
    }

    // Soft drop shadow
    drawCircle(
        color = Color.Black.copy(alpha = 0.24f),
        radius = radius * 0.98f,
        center = Offset(center.x, center.y + radius * 0.16f)
    )
    // Outer ring (white collar)
    drawCircle(color = Color.White, radius = radius, center = center)
    // Colored body
    drawCircle(color = color.toMainColor(), radius = radius * 0.80f, center = center)
    // Glossy inner dome
    drawCircle(color = color.toDarkColor().copy(alpha = 0.35f), radius = radius * 0.55f, center = center)
    drawCircle(
        color = Color.White.copy(alpha = 0.65f),
        radius = radius * 0.24f,
        center = Offset(center.x - radius * 0.24f, center.y - radius * 0.24f)
    )
}
