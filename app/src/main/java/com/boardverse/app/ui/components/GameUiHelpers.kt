package com.boardverse.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.boardverse.app.domain.model.AvatarStyle
import com.boardverse.app.domain.model.PlayerColor
import com.boardverse.app.ui.theme.BrandNavy
import com.boardverse.app.ui.theme.PlayerBlue
import com.boardverse.app.ui.theme.PlayerBlueDark
import com.boardverse.app.ui.theme.PlayerBlueSoft
import com.boardverse.app.ui.theme.PlayerGreen
import com.boardverse.app.ui.theme.PlayerGreenDark
import com.boardverse.app.ui.theme.PlayerGreenSoft
import com.boardverse.app.ui.theme.PlayerRed
import com.boardverse.app.ui.theme.PlayerRedDark
import com.boardverse.app.ui.theme.PlayerRedSoft
import com.boardverse.app.ui.theme.PlayerYellow
import com.boardverse.app.ui.theme.PlayerYellowDark
import com.boardverse.app.ui.theme.PlayerYellowSoft
import com.example.R
import kotlin.math.sin
import kotlin.random.Random

fun PlayerColor.toMainColor(): Color = when (this) {
    PlayerColor.RED -> PlayerRed
    PlayerColor.GREEN -> PlayerGreen
    PlayerColor.YELLOW -> PlayerYellow
    PlayerColor.BLUE -> PlayerBlue
}

fun PlayerColor.toDarkColor(): Color = when (this) {
    PlayerColor.RED -> PlayerRedDark
    PlayerColor.GREEN -> PlayerGreenDark
    PlayerColor.YELLOW -> PlayerYellowDark
    PlayerColor.BLUE -> PlayerBlueDark
}

fun PlayerColor.toSoftColor(): Color = when (this) {
    PlayerColor.RED -> PlayerRedSoft
    PlayerColor.GREEN -> PlayerGreenSoft
    PlayerColor.YELLOW -> PlayerYellowSoft
    PlayerColor.BLUE -> PlayerBlueSoft
}

fun PlayerColor.labelRes(): Int = when (this) {
    PlayerColor.RED -> R.string.color_red
    PlayerColor.GREEN -> R.string.color_green
    PlayerColor.YELLOW -> R.string.color_yellow
    PlayerColor.BLUE -> R.string.color_blue
}

fun AvatarStyle.toIcon(): ImageVector = when (this) {
    AvatarStyle.CROWN -> Icons.Rounded.WorkspacePremium
    AvatarStyle.ROCKET -> Icons.Rounded.RocketLaunch
    AvatarStyle.STAR -> Icons.Rounded.AutoAwesome
    AvatarStyle.BOLT -> Icons.Rounded.Bolt
    AvatarStyle.PET -> Icons.Rounded.Pets
    AvatarStyle.SHIELD -> Icons.Rounded.Shield
}

@Composable
fun BoardVerseLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(6.dp, RoundedCornerShape(size * 0.28f))
            .clip(RoundedCornerShape(size * 0.28f))
            .background(BrandNavy),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.16f)) {
            val w = this.size.width
            val h = this.size.height
            val gap = w * 0.08f
            val cell = (w - gap) / 2f
            val radius = CornerRadius(cell * 0.28f, cell * 0.28f)

            drawRoundRect(PlayerRed, Offset(0f, 0f), Size(cell, cell), radius)
            drawRoundRect(PlayerGreen, Offset(cell + gap, 0f), Size(cell, cell), radius)
            drawRoundRect(PlayerBlue, Offset(0f, cell + gap), Size(cell, cell), radius)
            drawRoundRect(PlayerYellow, Offset(cell + gap, cell + gap), Size(cell, cell), radius)

            // Small ivory die overlay in the center
            val dieSize = w * 0.48f
            val dieTopLeft = Offset((w - dieSize) / 2f, (h - dieSize) / 2f)
            drawRoundRect(
                color = Color.White,
                topLeft = dieTopLeft,
                size = Size(dieSize, dieSize),
                cornerRadius = CornerRadius(dieSize * 0.24f, dieSize * 0.24f)
            )
            val pipR = dieSize * 0.085f
            val c = dieSize / 2f
            val o = dieSize * 0.24f
            listOf(
                Offset(dieTopLeft.x + c - o, dieTopLeft.y + c - o),
                Offset(dieTopLeft.x + c + o, dieTopLeft.y + c - o),
                Offset(dieTopLeft.x + c, dieTopLeft.y + c),
                Offset(dieTopLeft.x + c - o, dieTopLeft.y + c + o),
                Offset(dieTopLeft.x + c + o, dieTopLeft.y + c + o),
            ).forEach {
                drawCircle(BrandNavy, radius = pipR, center = it)
            }
        }
    }
}

@Composable
fun InteractiveDiceControl(
    value: Int,
    accentColor: Color,
    isRolling: Boolean,
    enabled: Boolean,
    highlightSix: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp
) {
    val infinite = rememberInfiniteTransition(label = "dice_pulse")
    val rollAngle by infinite.animateFloat(
        initialValue = -12f,
        targetValue = 12f,
        animationSpec = infiniteRepeatable(
            animation = tween(110, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "roll_angle"
    )
    val pulseScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (enabled && !isRolling) 1.06f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val borderColor = when {
        highlightSix -> PlayerYellow
        enabled -> accentColor
        else -> MaterialTheme.colorScheme.outline
    }

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .scale(if (isRolling) 1.08f else pulseScale)
            .rotate(if (isRolling) rollAngle else 0f)
            .size(size)
            .shadow(if (enabled) 8.dp else 2.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .border(if (enabled) 3.dp else 1.5.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(enabled = enabled && !isRolling, onClick = onClick)
            .testTag("dice_roll_button")
            .semantics { contentDescription = "Dice showing $value" },
        color = Color(0xFFFFFEFB),
        shape = RoundedCornerShape(16.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val offX = w * 0.28f
            val offY = h * 0.28f
            val pipR = w * 0.115f
            val pipColor = if (value == 6) accentColor else BrandNavy

            val pips = when (value.coerceIn(1, 6)) {
                1 -> listOf(Offset(cx, cy))
                2 -> listOf(Offset(cx - offX, cy - offY), Offset(cx + offX, cy + offY))
                3 -> listOf(Offset(cx - offX, cy - offY), Offset(cx, cy), Offset(cx + offX, cy + offY))
                4 -> listOf(
                    Offset(cx - offX, cy - offY), Offset(cx + offX, cy - offY),
                    Offset(cx - offX, cy + offY), Offset(cx + offX, cy + offY)
                )
                5 -> listOf(
                    Offset(cx - offX, cy - offY), Offset(cx + offX, cy - offY),
                    Offset(cx, cy),
                    Offset(cx - offX, cy + offY), Offset(cx + offX, cy + offY)
                )
                else -> listOf(
                    Offset(cx - offX, cy - offY), Offset(cx + offX, cy - offY),
                    Offset(cx - offX, cy), Offset(cx + offX, cy),
                    Offset(cx - offX, cy + offY), Offset(cx + offX, cy + offY)
                )
            }
            pips.forEach {
                drawCircle(color = pipColor, radius = pipR, center = it)
            }
        }
    }
}

private data class ConfettiParticle(
    val xFraction: Float,
    val speed: Float,
    val sizeDp: Float,
    val color: Color,
    val swayAmp: Float,
    val phase: Float
)

@Composable
fun ConfettiOverlay(modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    val particles = remember {
        val rng = Random(7)
        val palette = listOf(PlayerRed, PlayerGreen, PlayerYellow, PlayerBlue, Color(0xFFFF6B4A))
        List(44) {
            ConfettiParticle(
                xFraction = rng.nextFloat(),
                speed = 0.6f + rng.nextFloat() * 0.9f,
                sizeDp = 7f + rng.nextFloat() * 7f,
                color = palette[rng.nextInt(palette.size)],
                swayAmp = 14f + rng.nextFloat() * 24f,
                phase = rng.nextFloat() * 6.28f
            )
        }
    }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2400, easing = LinearEasing)
        )
    }

    if (progress.value < 1f) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val t = progress.value
            val alpha = (1f - (t - 0.72f).coerceAtLeast(0f) / 0.28f).coerceIn(0f, 1f)
            particles.forEach { p ->
                val y = (t * p.speed * 1.15f - 0.08f) * size.height
                val x = p.xFraction * size.width + sin(t * 10f + p.phase) * p.swayAmp
                val deg = (t * 420f * p.speed + p.phase * 50f)
                rotate(degrees = deg, pivot = Offset(x, y)) {
                    drawRoundRect(
                        color = p.color.copy(alpha = alpha),
                        topLeft = Offset(x - p.sizeDp, y - p.sizeDp * 0.55f),
                        size = Size(p.sizeDp * 2f, p.sizeDp * 1.1f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                }
            }
        }
    }
}
