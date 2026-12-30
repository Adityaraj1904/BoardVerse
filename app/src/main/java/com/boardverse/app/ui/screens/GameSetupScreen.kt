package com.boardverse.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.boardverse.app.domain.model.AiDifficulty
import com.boardverse.app.domain.model.AvatarStyle
import com.boardverse.app.domain.model.GameType
import com.boardverse.app.domain.model.PlayerColor
import com.boardverse.app.domain.model.PlayerConfig
import com.boardverse.app.domain.model.PlayerType
import com.boardverse.app.ui.components.labelRes
import com.boardverse.app.ui.components.toIcon
import com.boardverse.app.ui.components.toMainColor
import com.boardverse.app.ui.theme.EmeraldAccent
import com.boardverse.app.ui.theme.PlayerRed
import com.example.R

@Composable
fun GameSetupScreen(
    gameType: GameType,
    playerCount: Int,
    slots: List<PlayerConfig>,
    onPlayerCountChange: (Int) -> Unit,
    onUpdateSlot: (Int, (PlayerConfig) -> PlayerConfig) -> Unit,
    onStartGame: () -> Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    var showError by remember { mutableStateOf(false) }

    val gameTitle = if (gameType == GameType.LUDO) stringResource(R.string.game_ludo)
    else stringResource(R.string.game_snakes)
    val accent = if (gameType == GameType.LUDO) PlayerRed else EmeraldAccent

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
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("setup_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.back)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text = gameTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.setup_title),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Player count selector
                Text(
                    text = stringResource(R.string.player_count),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(2, 3, 4).forEach { count ->
                        val selected = playerCount == count
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    showError = false
                                    onPlayerCountChange(count)
                                }
                                .testTag("player_count_$count"),
                            color = if (selected) accent else MaterialTheme.colorScheme.surface,
                            tonalElevation = if (selected) 0.dp else 1.dp,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(R.string.players_n, count),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color.White
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Player configuration cards
                val activeSlots = slots.take(playerCount)
                activeSlots.forEachIndexed { idx, slot ->
                    PlayerSlotCard(
                        slot = slot,
                        slotIndex = idx,
                        allActiveColors = activeSlots.map { it.color },
                        onUpdate = { transform ->
                            showError = false
                            onUpdateSlot(idx, transform)
                        }
                    )
                }

                if (showError) {
                    Text(
                        text = stringResource(R.string.invalid_config),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            Button(
                onClick = {
                    val ok = onStartGame()
                    showError = !ok
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(vertical = 2.dp)
                    .testTag("start_game_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = Color.White
                )
            ) {
                Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.start_game),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
private fun PlayerSlotCard(
    slot: PlayerConfig,
    slotIndex: Int,
    allActiveColors: List<PlayerColor>,
    onUpdate: ((PlayerConfig) -> PlayerConfig) -> Unit
) {
    val accent = slot.color.toMainColor()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = slot.avatar.toIcon(),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.player_slot, slotIndex + 1),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = slot.type == PlayerType.HUMAN,
                    onClick = { onUpdate { it.copy(type = PlayerType.HUMAN) } },
                    label = { Text(stringResource(R.string.human)) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Person, null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("slot_${slotIndex}_human")
                )
                FilterChip(
                    selected = slot.type == PlayerType.COMPUTER,
                    onClick = { onUpdate { it.copy(type = PlayerType.COMPUTER) } },
                    label = { Text(stringResource(R.string.computer)) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Computer, null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("slot_${slotIndex}_computer")
                )
            }

            OutlinedTextField(
                value = slot.name,
                onValueChange = { text -> onUpdate { it.copy(name = text.take(16)) } },
                label = { Text(stringResource(R.string.player_name_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("slot_${slotIndex}_name_input")
            )

            // Color selector row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlayerColor.entries.forEach { colorOption ->
                    val isSelected = slot.color == colorOption
                    val colorLabel = stringResource(colorOption.labelRes())
                    val isDuplicate = !isSelected && allActiveColors.count { it == colorOption } > 0
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(colorOption.toMainColor().copy(alpha = if (isDuplicate) 0.35f else 1f))
                            .border(
                                width = if (isSelected) 3.dp else 0.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                shape = CircleShape
                            )
                            .clickable { onUpdate { it.copy(color = colorOption) } }
                            .semantics { contentDescription = colorLabel }
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                // Compact avatar cycle button
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            val styles = AvatarStyle.entries
                            val nextIdx = (styles.indexOf(slot.avatar) + 1) % styles.size
                            onUpdate { it.copy(avatar = styles[nextIdx]) }
                        }
                        .testTag("slot_${slotIndex}_avatar_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = slot.avatar.toIcon(),
                            contentDescription = "Change avatar",
                            modifier = Modifier.size(18.dp),
                            tint = accent
                        )
                    }
                }
            }

            if (slot.type == PlayerType.COMPUTER) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.difficulty),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AiDifficulty.entries.forEach { diff ->
                        val labelRes = when (diff) {
                            AiDifficulty.EASY -> R.string.diff_easy
                            AiDifficulty.MEDIUM -> R.string.diff_medium
                            AiDifficulty.HARD -> R.string.diff_hard
                        }
                        FilterChip(
                            selected = slot.difficulty == diff,
                            onClick = { onUpdate { it.copy(difficulty = diff) } },
                            label = { Text(stringResource(labelRes)) }
                        )
                    }
                }
            }
        }
    }
}
