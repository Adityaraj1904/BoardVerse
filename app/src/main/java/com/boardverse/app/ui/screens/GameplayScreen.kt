package com.boardverse.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.boardverse.app.domain.model.GameType
import com.boardverse.app.domain.model.LudoEventType
import com.boardverse.app.domain.model.LudoGameState
import com.boardverse.app.domain.model.PlayerType
import com.boardverse.app.domain.model.SnakesEventType
import com.boardverse.app.domain.model.SnakesGameState
import com.boardverse.app.game.ludo.LudoBoardCanvas
import com.boardverse.app.game.snakesladders.SnakesBoardCanvas
import com.boardverse.app.ui.components.InteractiveDiceControl
import com.boardverse.app.ui.components.toIcon
import com.boardverse.app.ui.components.toMainColor
import com.boardverse.app.ui.theme.PlayerYellow
import com.boardverse.app.utils.formatDuration
import com.example.R
import kotlinx.coroutines.delay

@Composable
fun GameplayScreen(
    gameType: GameType,
    ludoState: LudoGameState?,
    snakesState: SnakesGameState?,
    isRolling: Boolean,
    rollingDicePreview: Int,
    isPaused: Boolean,
    soundEnabled: Boolean,
    onRollDice: () -> Unit,
    onSelectLudoToken: (Int) -> Unit,
    onTogglePause: (Boolean) -> Unit,
    onToggleSound: () -> Unit,
    onRestartMatch: () -> Unit,
    onSaveAndExit: () -> Unit,
    onMatchFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onTogglePause(!isPaused) }

    var showRestartConfirm by remember { mutableStateOf(false) }
    var showHomeConfirm by remember { mutableStateOf(false) }

    val finished = (gameType == GameType.LUDO && ludoState?.isFinished == true) ||
        (gameType == GameType.SNAKES && snakesState?.isFinished == true)

    LaunchedEffect(finished) {
        if (finished) {
            delay(650L)
            onMatchFinished()
        }
    }

    val elapsedSeconds = if (gameType == GameType.LUDO) ludoState?.elapsedSeconds ?: 0L
    else snakesState?.elapsedSeconds ?: 0L

    val currentName = if (gameType == GameType.LUDO) ludoState?.currentPlayer?.config?.name ?: ""
    else snakesState?.currentPlayer?.config?.name ?: ""

    val currentColor = if (gameType == GameType.LUDO) ludoState?.currentPlayer?.config?.color
    else snakesState?.currentPlayer?.config?.color

    val currentIsAi = if (gameType == GameType.LUDO) {
        ludoState?.currentPlayer?.config?.type == PlayerType.COMPUTER
    } else {
        snakesState?.currentPlayer?.config?.type == PlayerType.COMPUTER
    }

    val currentDice = if (isRolling) {
        rollingDicePreview
    } else {
        (if (gameType == GameType.LUDO) ludoState?.diceValue else snakesState?.diceValue) ?: 1
    }

    val canHumanRoll = !isRolling && !isPaused && !finished && !currentIsAi &&
        (if (gameType == GameType.LUDO) ludoState?.awaitingMove == false else true)

    val statusText = when (gameType) {
        GameType.LUDO -> {
            val s = ludoState
            when {
                s == null -> ""
                s.awaitingMove && !currentIsAi -> stringResource(R.string.tap_token)
                currentIsAi -> stringResource(R.string.ai_thinking, currentName)
                s.lastEvent.type == LudoEventType.THREE_SIXES_FORFEIT -> stringResource(R.string.three_sixes)
                s.lastEvent.type == LudoEventType.NO_LEGAL_MOVES -> stringResource(R.string.no_moves)
                s.lastEvent.type == LudoEventType.CAPTURED -> stringResource(R.string.captured_token, s.lastEvent.targetName)
                s.lastEvent.type == LudoEventType.REACHED_HOME -> stringResource(R.string.home_finished)
                s.lastEvent.type == LudoEventType.ROLLED_SIX -> stringResource(R.string.extra_turn)
                else -> stringResource(R.string.your_turn, currentName)
            }
        }
        GameType.SNAKES -> {
            val s = snakesState
            when {
                s == null -> ""
                currentIsAi -> stringResource(R.string.ai_thinking, currentName)
                s.lastEvent.type == SnakesEventType.CLIMBED_LADDER ->
                    stringResource(R.string.climbed_ladder, s.lastEvent.toSquare)
                s.lastEvent.type == SnakesEventType.BITTEN_BY_SNAKE ->
                    stringResource(R.string.bitten_snake, s.lastEvent.toSquare)
                s.lastEvent.type == SnakesEventType.OVERSHOOT ->
                    stringResource(R.string.overshoot, s.lastEvent.neededForExact)
                s.lastEvent.type == SnakesEventType.EXTRA_TURN_SIX ->
                    stringResource(R.string.extra_turn)
                else -> stringResource(R.string.your_turn, currentName)
            }
        }
    }

    val accent = currentColor?.toMainColor() ?: MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Compact Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatDuration(elapsedSeconds),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = if (gameType == GameType.LUDO) stringResource(R.string.game_ludo)
                    else stringResource(R.string.game_snakes),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.weight(1f))
                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier.testTag("game_sound_toggle")
                ) {
                    Icon(
                        imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp
                        else Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = stringResource(R.string.sound)
                    )
                }
                IconButton(
                    onClick = { onTogglePause(true) },
                    modifier = Modifier.testTag("game_pause_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = stringResource(R.string.pause)
                    )
                }
            }

            // Player status strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (gameType == GameType.LUDO && ludoState != null) {
                    ludoState.players.forEachIndexed { idx, p ->
                        val active = idx == ludoState.currentPlayerIndex
                        PlayerStatusChip(
                            name = p.config.name,
                            badge = stringResource(R.string.tokens_home, p.finishedCount),
                            color = p.config.color.toMainColor(),
                            icon = p.config.avatar.toIcon(),
                            isAi = p.config.type == PlayerType.COMPUTER,
                            isActive = active,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else if (gameType == GameType.SNAKES && snakesState != null) {
                    snakesState.players.forEachIndexed { idx, p ->
                        val active = idx == snakesState.currentPlayerIndex
                        val badge = if (p.position == 0) stringResource(R.string.start_label)
                        else stringResource(R.string.square_label, p.position)
                        PlayerStatusChip(
                            name = p.config.name,
                            badge = badge,
                            color = p.config.color.toMainColor(),
                            icon = p.config.avatar.toIcon(),
                            isAi = p.config.type == PlayerType.COMPUTER,
                            isActive = active,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Giant Board Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                when {
                    gameType == GameType.LUDO && ludoState != null -> {
                        LudoBoardCanvas(
                            state = ludoState,
                            onTokenTap = onSelectLudoToken
                        )
                    }
                    gameType == GameType.SNAKES && snakesState != null -> {
                        SnakesBoardCanvas(state = snakesState)
                    }
                }
            }

            // Turn banner + Dice Control Dock
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentName,
                            style = MaterialTheme.typography.titleMedium,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isRolling) stringResource(R.string.rolling) else statusText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                        if (canHumanRoll) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = onRollDice,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.testTag("roll_dice_cta")
                            ) {
                                Text(
                                    text = stringResource(R.string.roll_dice),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    InteractiveDiceControl(
                        value = currentDice,
                        accentColor = accent,
                        isRolling = isRolling,
                        enabled = canHumanRoll,
                        highlightSix = currentDice == 6 && !isRolling,
                        onClick = onRollDice,
                        size = 66.dp
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
        }

        // Pause Modal Overlay
        if (isPaused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 360.dp)
                        .padding(24.dp),
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.pause),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = { onTogglePause(false) },
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pause_resume_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.resume))
                        }
                        OutlinedButton(
                            onClick = onSaveAndExit,
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pause_save_exit_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Save, null)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.save_and_exit))
                        }
                        OutlinedButton(
                            onClick = onToggleSound,
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Icon(
                                if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp
                                else Icons.AutoMirrored.Rounded.VolumeOff,
                                null
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (soundEnabled) stringResource(R.string.sound_on)
                                else stringResource(R.string.sound_off)
                            )
                        }
                        OutlinedButton(
                            onClick = { showRestartConfirm = true },
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, null)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.restart_match))
                        }
                        TextButton(
                            onClick = { showHomeConfirm = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Home, null)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.return_home))
                        }
                    }
                }
            }
        }

        if (showRestartConfirm) {
            AlertDialog(
                onDismissRequest = { showRestartConfirm = false },
                title = { Text(stringResource(R.string.restart_confirm_title)) },
                text = { Text(stringResource(R.string.restart_confirm_body)) },
                confirmButton = {
                    Button(onClick = {
                        showRestartConfirm = false
                        onRestartMatch()
                    }) { Text(stringResource(R.string.confirm)) }
                },
                dismissButton = {
                    TextButton(onClick = { showRestartConfirm = false }) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            )
        }

        if (showHomeConfirm) {
            AlertDialog(
                onDismissRequest = { showHomeConfirm = false },
                title = { Text(stringResource(R.string.exit_confirm_title)) },
                text = { Text(stringResource(R.string.exit_confirm_body)) },
                confirmButton = {
                    Button(onClick = {
                        showHomeConfirm = false
                        onSaveAndExit()
                    }) { Text(stringResource(R.string.save_and_exit)) }
                },
                dismissButton = {
                    TextButton(onClick = { showHomeConfirm = false }) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            )
        }
    }
}

@Composable
private fun PlayerStatusChip(
    name: String,
    badge: String,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isAi: Boolean,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .border(
                width = if (isActive) 2.dp else 1.dp,
                color = if (isActive) color else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(14.dp)
            ),
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) color.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(color),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isAi) Icons.Rounded.Computer else icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                }
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                color = if (isActive) color else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
