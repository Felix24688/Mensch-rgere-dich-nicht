package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.GameState
import com.example.game.MoveHistoryEntry
import com.example.game.Player
import com.example.game.PlayerColor
import com.example.game.TurnPhase
import com.example.ui.components.LudoBoardView
import com.example.ui.components.PawnBadgeIcon
import com.example.ui.components.PlayerSeatCard
import com.example.ui.components.RulesDialog
import com.example.ui.components.TactileDiceView
import com.example.ui.theme.WalnutDark

@Composable
fun GameScreen(
    gameState: GameState,
    onRollDice: () -> Unit,
    onSelectPiece: (Int) -> Unit,
    onTogglePlayerAuto: (PlayerColor) -> Unit,
    onTogglePause: () -> Unit,
    onBackToLobby: () -> Unit,
    onAbandonGame: () -> Unit,
    onOpenStats: () -> Unit,
    onRematch: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showRules by remember { mutableStateOf(false) }
    var showAbandonConfirm by remember { mutableStateOf(false) }

    BackHandler {
        onBackToLobby()
    }

    if (showRules) {
        RulesDialog(onDismiss = { showRules = false })
    }

    if (showAbandonConfirm) {
        AlertDialog(
            onDismissRequest = { showAbandonConfirm = false },
            title = { Text(text = stringResource(R.string.game_new_match_confirm_title)) },
            text = { Text(text = stringResource(R.string.game_new_match_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showAbandonConfirm = false
                        onAbandonGame()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.game_confirm_yes),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showAbandonConfirm = false }) {
                    Text(text = stringResource(R.string.game_confirm_cancel))
                }
            }
        )
    }

    val currentPlayer = gameState.currentPlayer
    val accentColor = currentPlayer?.color?.primaryColor ?: MaterialTheme.colorScheme.primary
    val canRollManually = gameState.isGameActive &&
        !gameState.isPaused &&
        gameState.turnPhase == TurnPhase.WAITING_FOR_ROLL
    val statusText = formatGameStatusEvent(gameState.statusEvent)

    val playerByColor = remember(gameState.players) {
        gameState.players.associateBy { it.color }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Unobtrusive Top Bar with always-white controls on dark walnut strip
            GameTopBar(
                elapsedSeconds = gameState.elapsedSeconds,
                isPaused = gameState.isPaused,
                isGameOver = gameState.turnPhase == TurnPhase.GAME_OVER,
                onBackClick = onBackToLobby,
                onTogglePause = onTogglePause,
                onOpenRules = { showRules = true },
                onOpenStats = onOpenStats,
                onAbandonRequest = { showAbandonConfirm = true }
            )

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                val isTabletLandscape = maxWidth >= 780.dp && maxWidth > maxHeight

                if (isTabletLandscape) {
                    // Expanded Tablet Landscape Tabletop Layout:
                    // Top-side seats (BLUE, GREEN) & Left DiceDock rotated 180° for top-side players
                    // Bottom-side seats (RED, YELLOW) & Right DiceDock upright 0° for bottom-side players
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left Side: Top-Left (BLUE, 180°), Opposite-Facing 180° Dock, Bottom-Left (RED, 0°)
                        Column(
                            modifier = Modifier
                                .weight(0.28f)
                                .fillMaxHeight()
                                .padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            CornerSeatSlot(
                                player = playerByColor[PlayerColor.BLUE],
                                gameState = gameState,
                                compact = false,
                                rotatedUpsideDown = true,
                                onToggleAuto = onTogglePlayerAuto
                            )

                            DiceControlDock(
                                diceValue = gameState.diceValue,
                                isRolling = gameState.turnPhase == TurnPhase.ROLLING_DICE,
                                rollTriggerId = gameState.diceRollTriggerId,
                                canRoll = canRollManually,
                                accentColor = accentColor,
                                statusText = statusText,
                                moveHistory = gameState.moveHistory,
                                isVertical = true,
                                rotatedUpsideDown = true,
                                onRollDice = onRollDice,
                                modifier = Modifier.fillMaxWidth()
                            )

                            CornerSeatSlot(
                                player = playerByColor[PlayerColor.RED],
                                gameState = gameState,
                                compact = false,
                                rotatedUpsideDown = false,
                                onToggleAuto = onTogglePlayerAuto
                            )
                        }

                        // Center: Maximized Square Classic Wooden Board
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            LudoBoardView(
                                gameState = gameState,
                                onPieceClick = onSelectPiece,
                                modifier = Modifier.fillMaxHeight()
                            )
                        }

                        // Right Side: Top-Right (GREEN, 180°), Front-Facing 0° Dock, Bottom-Right (YELLOW, 0°)
                        Column(
                            modifier = Modifier
                                .weight(0.28f)
                                .fillMaxHeight()
                                .padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            CornerSeatSlot(
                                player = playerByColor[PlayerColor.GREEN],
                                gameState = gameState,
                                compact = false,
                                rotatedUpsideDown = true,
                                onToggleAuto = onTogglePlayerAuto
                            )

                            DiceControlDock(
                                diceValue = gameState.diceValue,
                                isRolling = gameState.turnPhase == TurnPhase.ROLLING_DICE,
                                rollTriggerId = gameState.diceRollTriggerId,
                                canRoll = canRollManually,
                                accentColor = accentColor,
                                statusText = statusText,
                                moveHistory = gameState.moveHistory,
                                isVertical = true,
                                rotatedUpsideDown = false,
                                onRollDice = onRollDice,
                                modifier = Modifier.fillMaxWidth()
                            )

                            CornerSeatSlot(
                                player = playerByColor[PlayerColor.YELLOW],
                                gameState = gameState,
                                compact = false,
                                rotatedUpsideDown = false,
                                onToggleAuto = onTogglePlayerAuto
                            )
                        }
                    }
                } else {
                    // Portrait Tablet & Phone Tabletop Layout:
                    // Top = 180° rotated Dice/Info/History Dock for player sitting across top
                    // Bottom = Upright 0° Dice/Info/History Dock for player sitting at bottom
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 660.dp)
                            .align(Alignment.Center),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Top Opposite-Facing Dock (rotated 180° so player looking from top reads upright)
                        DiceControlDock(
                            diceValue = gameState.diceValue,
                            isRolling = gameState.turnPhase == TurnPhase.ROLLING_DICE,
                            rollTriggerId = gameState.diceRollTriggerId,
                            canRoll = canRollManually,
                            accentColor = accentColor,
                            statusText = statusText,
                            moveHistory = gameState.moveHistory,
                            isVertical = false,
                            rotatedUpsideDown = true,
                            onRollDice = onRollDice,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Top Row: Blue (Top-Left) & Green (Top-Right) — rotated 180° for top-facing players
                        val topPlayers = listOfNotNull(
                            playerByColor[PlayerColor.BLUE],
                            playerByColor[PlayerColor.GREEN]
                        )
                        if (topPlayers.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                topPlayers.forEach { p ->
                                    PlayerSeatCard(
                                        player = p,
                                        finishedCount = gameState.finishedCountFor(p.color),
                                        isCurrentTurn = currentPlayer?.color == p.color,
                                        compact = true,
                                        rotatedUpsideDown = true,
                                        onToggleAuto = { onTogglePlayerAuto(p.color) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Square Classic Board
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            LudoBoardView(
                                gameState = gameState,
                                onPieceClick = onSelectPiece,
                                modifier = Modifier
                                    .widthIn(max = 560.dp)
                                    .padding(vertical = 2.dp)
                            )
                        }

                        // Bottom Row: Red (Bottom-Left) & Yellow (Bottom-Right)
                        val bottomPlayers = listOfNotNull(
                            playerByColor[PlayerColor.RED],
                            playerByColor[PlayerColor.YELLOW]
                        )
                        if (bottomPlayers.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                bottomPlayers.forEach { p ->
                                    PlayerSeatCard(
                                        player = p,
                                        finishedCount = gameState.finishedCountFor(p.color),
                                        isCurrentTurn = currentPlayer?.color == p.color,
                                        compact = true,
                                        onToggleAuto = { onTogglePlayerAuto(p.color) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Bottom Front-Facing Dock (upright 0°)
                        DiceControlDock(
                            diceValue = gameState.diceValue,
                            isRolling = gameState.turnPhase == TurnPhase.ROLLING_DICE,
                            rollTriggerId = gameState.diceRollTriggerId,
                            canRoll = canRollManually,
                            accentColor = accentColor,
                            statusText = statusText,
                            moveHistory = gameState.moveHistory,
                            isVertical = false,
                            rotatedUpsideDown = false,
                            onRollDice = onRollDice,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Pause Scrim Overlay
        AnimatedVisibility(
            visible = gameState.isPaused && gameState.turnPhase != TurnPhase.GAME_OVER,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 12.dp,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.game_pause),
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = formatDurationClock(gameState.elapsedSeconds),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Button(
                            onClick = onTogglePause,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.game_resume))
                        }
                    }
                }
            }
        }

        // Victory Celebration Overlay
        AnimatedVisibility(
            visible = gameState.turnPhase == TurnPhase.GAME_OVER && gameState.winner != null,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f),
            modifier = Modifier.fillMaxSize()
        ) {
            gameState.winner?.let { winner ->
                VictoryOverlay(
                    winner = winner,
                    gameState = gameState,
                    onRematch = onRematch,
                    onViewStats = onOpenStats,
                    onToLobby = onBackToLobby
                )
            }
        }
    }
}

@Composable
private fun CornerSeatSlot(
    player: Player?,
    gameState: GameState,
    compact: Boolean,
    rotatedUpsideDown: Boolean,
    onToggleAuto: (PlayerColor) -> Unit
) {
    if (player != null) {
        PlayerSeatCard(
            player = player,
            finishedCount = gameState.finishedCountFor(player.color),
            isCurrentTurn = gameState.currentPlayer?.color == player.color,
            compact = compact,
            rotatedUpsideDown = rotatedUpsideDown,
            onToggleAuto = { onToggleAuto(player.color) },
            modifier = Modifier.fillMaxWidth()
        )
    } else {
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun GameTopBar(
    elapsedSeconds: Long,
    isPaused: Boolean,
    isGameOver: Boolean,
    onBackClick: () -> Unit,
    onTogglePause: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenStats: () -> Unit,
    onAbandonRequest: () -> Unit
) {
    Surface(
        color = WalnutDark,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.testTag("game_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.game_back_to_lobby),
                        tint = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = Color.White
                        )
                        Text(
                            text = formatDurationClock(elapsedSeconds),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!isGameOver) {
                    IconButton(
                        onClick = onTogglePause,
                        modifier = Modifier.testTag("game_pause_button")
                    ) {
                        Icon(
                            imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = stringResource(
                                if (isPaused) R.string.game_resume else R.string.game_pause
                            ),
                            tint = Color.White
                        )
                    }
                }
                IconButton(
                    onClick = onOpenRules,
                    modifier = Modifier.testTag("game_rules_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = stringResource(R.string.lobby_rules_button),
                        tint = Color.White
                    )
                }
                IconButton(
                    onClick = onOpenStats,
                    modifier = Modifier.testTag("game_stats_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = stringResource(R.string.nav_stats),
                        tint = Color.White
                    )
                }
                if (!isGameOver) {
                    IconButton(
                        onClick = onAbandonRequest,
                        modifier = Modifier.testTag("game_abandon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.game_new_match_confirm_title),
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiceControlDock(
    diceValue: Int,
    isRolling: Boolean,
    rollTriggerId: Long,
    canRoll: Boolean,
    accentColor: Color,
    statusText: String,
    moveHistory: List<MoveHistoryEntry>,
    isVertical: Boolean,
    rotatedUpsideDown: Boolean,
    onRollDice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dockTagSuffix = if (rotatedUpsideDown) "_opposite" else ""

    Surface(
        modifier = modifier
            .graphicsLayer {
                rotationZ = if (rotatedUpsideDown) 180f else 0f
            }
            .testTag("dice_dock$dockTagSuffix"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.45f)),
        shadowElevation = 4.dp
    ) {
        if (isVertical) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Active Turn Prompt
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accentColor.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AnimatedContent(
                        targetState = statusText,
                        label = "status_vertical$dockTagSuffix"
                    ) { text ->
                        Text(
                            text = text,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }

                // Tactile Die + Roll Button side by side for compact height so 3-line history fits comfortably
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TactileDiceView(
                        diceValue = diceValue,
                        isRolling = isRolling,
                        rollTriggerId = rollTriggerId,
                        canRoll = canRoll,
                        accentColor = accentColor,
                        onRollClick = onRollDice,
                        diceSize = 68.dp,
                        testTagName = "dice_roll_button$dockTagSuffix"
                    )

                    Button(
                        onClick = onRollDice,
                        enabled = canRoll,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("roll_action_button$dockTagSuffix"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Casino,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(if (isRolling) R.string.game_rolling else R.string.game_roll_dice),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // 3-Line Fading Move History Log
                MoveHistoryFeed(
                    entries = moveHistory,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TactileDiceView(
                        diceValue = diceValue,
                        isRolling = isRolling,
                        rollTriggerId = rollTriggerId,
                        canRoll = canRoll,
                        accentColor = accentColor,
                        onRollClick = onRollDice,
                        diceSize = 58.dp,
                        testTagName = "dice_roll_button$dockTagSuffix"
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AnimatedContent(
                            targetState = statusText,
                            label = "status_compact$dockTagSuffix"
                        ) { text ->
                            Text(
                                text = text,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = accentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        MoveHistoryFeed(
                            entries = moveHistory,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Button(
                        onClick = onRollDice,
                        enabled = canRoll,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 86.dp, minHeight = 48.dp)
                            .testTag("roll_action_button$dockTagSuffix"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Casino,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.game_roll_dice),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

/**
 * Displays the last 3 executed moves with progressive fading:
 * - Row 0 (most recent move, including auto moves): Bold, crisp dark ink (100% alpha)
 * - Row 1 (previous move): Slightly faded (56% alpha)
 * - Row 2 (earlier move): More faded (28% alpha)
 */
@Composable
private fun MoveHistoryFeed(
    entries: List<MoveHistoryEntry>,
    modifier: Modifier = Modifier
) {
    val visibleEntries = entries.take(3)
    val baseInk = MaterialTheme.colorScheme.onSurface

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (visibleEntries.isEmpty()) {
                Text(
                    text = stringResource(R.string.game_history_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = baseInk.copy(alpha = 0.55f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                visibleEntries.forEachIndexed { index, entry ->
                    val alpha = when (index) {
                        0 -> 1.0f
                        1 -> 0.56f
                        else -> 0.28f
                    }
                    val fontWeight = when (index) {
                        0 -> FontWeight.Bold
                        1 -> FontWeight.Medium
                        else -> FontWeight.Normal
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (index == 0) 8.dp else 6.dp)
                                .clip(CircleShape)
                                .background(entry.playerColor.primaryColor.copy(alpha = alpha))
                        )
                        Text(
                            text = entry.text,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = fontWeight,
                            color = baseInk.copy(alpha = alpha),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VictoryOverlay(
    winner: Player,
    gameState: GameState,
    onRematch: () -> Unit,
    onViewStats: () -> Unit,
    onToLobby: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .testTag("victory_dialog"),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(2.5.dp, winner.color.primaryColor),
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(44.dp)
                    )
                    PawnBadgeIcon(color = winner.color, size = 48.dp)
                }

                Text(
                    text = stringResource(R.string.victory_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = stringResource(R.string.victory_winner_message, winner.name),
                    style = MaterialTheme.typography.titleLarge,
                    color = winner.color.primaryColor,
                    textAlign = TextAlign.Center
                )

                // Summary Strip
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        VictoryMetric(
                            label = stringResource(R.string.victory_duration_label),
                            value = formatDurationClock(gameState.elapsedSeconds)
                        )
                        VictoryMetric(
                            label = stringResource(R.string.victory_turns_label),
                            value = gameState.totalTurns.toString()
                        )
                        VictoryMetric(
                            label = stringResource(R.string.victory_captures_label),
                            value = gameState.totalCaptures.toString()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onRematch,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("victory_rematch_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = winner.color.primaryColor,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Rounded.Replay, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.victory_rematch),
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onViewStats,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("victory_stats_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(text = stringResource(R.string.victory_view_stats))
                    }
                    OutlinedButton(
                        onClick = onToLobby,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("victory_lobby_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(text = stringResource(R.string.victory_to_lobby))
                    }
                }
            }
        }
    }
}

@Composable
private fun VictoryMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
