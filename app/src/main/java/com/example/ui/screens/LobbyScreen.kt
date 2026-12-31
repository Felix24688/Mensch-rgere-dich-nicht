package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.GameState
import com.example.game.PlayerColor
import com.example.game.PlayerSetupSeat
import com.example.game.TurnPhase
import com.example.ui.components.PawnBadgeIcon
import com.example.ui.components.RulesDialog

@Composable
fun LobbyScreen(
    seats: List<PlayerSetupSeat>,
    knownPlayerNames: List<String>,
    activeGameState: GameState,
    onToggleSeat: (PlayerColor) -> Unit,
    onUpdateName: (PlayerColor, String) -> Unit,
    onToggleSeatAuto: (PlayerColor) -> Unit,
    onQuickCount: (Int) -> Unit,
    onStartGame: () -> Unit,
    onResumeGame: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showRules by remember { mutableStateOf(false) }
    val enabledCount = seats.count { it.isEnabled }
    val hasResumableGame = activeGameState.isGameActive && activeGameState.turnPhase != TurnPhase.GAME_OVER

    if (showRules) {
        RulesDialog(onDismiss = { showRules = false })
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 680.dp

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 980.dp)
                .padding(horizontal = if (isWide) 28.dp else 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Classic Warm Tabletop Hero Banner
            Surface(
                shape = RoundedCornerShape(26.dp),
                shadowElevation = 6.dp,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isWide) 210.dp else 195.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_tabletop_hero_1797841350462),
                        contentDescription = stringResource(R.string.cd_hero_illustration),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xF02B1A10),
                                        Color(0xC83A2315),
                                        Color(0x333A2315)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(if (isWide) 28.dp else 20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.fillMaxWidth(if (isWide) 0.65f else 0.85f)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = if (isWide) {
                                    MaterialTheme.typography.displaySmall
                                } else {
                                    MaterialTheme.typography.headlineMedium
                                },
                                color = Color(0xFFFFF8EE)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.app_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFEAD9C3)
                            )
                        }

                        // Quick player count presets
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(2, 3, 4).forEach { count ->
                                val selected = enabledCount == count
                                FilterChip(
                                    selected = selected,
                                    onClick = { onQuickCount(count) },
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("quick_count_$count"),
                                    label = {
                                        Text(
                                            text = "$count Spieler",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = Color(0xAA26160D),
                                        labelColor = Color(0xFFFFF3E4),
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = Color.White
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = Color(0x66FFE8C8)
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Resume active game card if a match is currently running
            if (hasResumableGame) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.lobby_resume_game),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = "${activeGameState.players.size} Spieler • ${formatDurationClock(activeGameState.elapsedSeconds)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = onResumeGame,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("resume_game_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Replay,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.game_resume))
                        }
                    }
                }
            }

            // Section Heading
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.lobby_players_heading),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.lobby_players_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = { showRules = true },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("rules_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.lobby_rules_button))
                }
            }

            // 4 Player Seat Cards (2x2 grid on tablet, vertical stack on compact phone)
            if (isWide) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SetupSeatCard(
                            seat = seats[1], // Blue Top-Left
                            enabledCount = enabledCount,
                            knownNames = knownPlayerNames,
                            onToggleEnabled = { onToggleSeat(seats[1].color) },
                            onNameChange = { onUpdateName(seats[1].color, it) },
                            onToggleAuto = { onToggleSeatAuto(seats[1].color) },
                            modifier = Modifier.weight(1f)
                        )
                        SetupSeatCard(
                            seat = seats[2], // Green Top-Right
                            enabledCount = enabledCount,
                            knownNames = knownPlayerNames,
                            onToggleEnabled = { onToggleSeat(seats[2].color) },
                            onNameChange = { onUpdateName(seats[2].color, it) },
                            onToggleAuto = { onToggleSeatAuto(seats[2].color) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SetupSeatCard(
                            seat = seats[0], // Red Bottom-Left
                            enabledCount = enabledCount,
                            knownNames = knownPlayerNames,
                            onToggleEnabled = { onToggleSeat(seats[0].color) },
                            onNameChange = { onUpdateName(seats[0].color, it) },
                            onToggleAuto = { onToggleSeatAuto(seats[0].color) },
                            modifier = Modifier.weight(1f)
                        )
                        SetupSeatCard(
                            seat = seats[3], // Yellow Bottom-Right
                            enabledCount = enabledCount,
                            knownNames = knownPlayerNames,
                            onToggleEnabled = { onToggleSeat(seats[3].color) },
                            onNameChange = { onUpdateName(seats[3].color, it) },
                            onToggleAuto = { onToggleSeatAuto(seats[3].color) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    seats.forEach { seat ->
                        SetupSeatCard(
                            seat = seat,
                            enabledCount = enabledCount,
                            knownNames = knownPlayerNames,
                            onToggleEnabled = { onToggleSeat(seat.color) },
                            onNameChange = { onUpdateName(seat.color, it) },
                            onToggleAuto = { onToggleSeatAuto(seat.color) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Start Match Primary Action Button
            Button(
                onClick = onStartGame,
                enabled = enabledCount >= 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("start_game_button"),
                shape = RoundedCornerShape(18.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.lobby_start_game),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SetupSeatCard(
    seat: PlayerSetupSeat,
    enabledCount: Int,
    knownNames: List<String>,
    onToggleEnabled: () -> Unit,
    onNameChange: (String) -> Unit,
    onToggleAuto: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canDisable = !seat.isEnabled || enabledCount > 2
    val colorLabel = stringResource(seat.color.labelRes)

    Surface(
        modifier = modifier.testTag("setup_seat_${seat.color.name.lowercase()}"),
        shape = RoundedCornerShape(20.dp),
        color = if (seat.isEnabled) {
            MaterialTheme.colorScheme.surfaceContainerLowest
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            width = if (seat.isEnabled) 2.dp else 1.dp,
            color = if (seat.isEnabled) {
                seat.color.primaryColor.copy(alpha = 0.72f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        shadowElevation = if (seat.isEnabled) 3.dp else 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PawnBadgeIcon(color = seat.color, size = 38.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = colorLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (seat.isEnabled) {
                                stringResource(R.string.lobby_player_active)
                            } else {
                                stringResource(R.string.lobby_player_inactive)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (seat.isEnabled) {
                                seat.color.primaryColor
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (seat.isEnabled) {
                        FilterChip(
                            selected = seat.startWithAuto,
                            onClick = onToggleAuto,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("setup_auto_${seat.color.name.lowercase()}"),
                            leadingIcon = {
                                Icon(
                                    imageVector = if (seat.startWithAuto) {
                                        Icons.Rounded.Bolt
                                    } else {
                                        Icons.Rounded.AutoAwesome
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(text = stringResource(R.string.game_auto_label)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = seat.color.primaryColor,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            )
                        )
                    }

                    Switch(
                        checked = seat.isEnabled,
                        onCheckedChange = { if (canDisable) onToggleEnabled() },
                        enabled = canDisable,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = seat.color.primaryColor
                        ),
                        modifier = Modifier.testTag("seat_switch_${seat.color.name.lowercase()}")
                    )
                }
            }

            if (seat.isEnabled) {
                OutlinedTextField(
                    value = seat.name,
                    onValueChange = onNameChange,
                    label = { Text(text = stringResource(R.string.lobby_player_name_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("seat_name_input_${seat.color.name.lowercase()}")
                )

                val suggestions = knownNames.filter { it.isNotBlank() && it != seat.name }.take(4)
                if (suggestions.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        suggestions.forEach { known ->
                            SuggestionChip(
                                onClick = { onNameChange(known) },
                                label = {
                                    Text(
                                        text = known,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
