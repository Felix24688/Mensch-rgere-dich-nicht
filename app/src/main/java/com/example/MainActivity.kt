package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.LudoDatabase
import com.example.data.LudoStatsRepository
import com.example.game.AppDestination
import com.example.game.LudoViewModel
import com.example.ui.screens.GameScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.theme.LudoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = LudoDatabase.getInstance(applicationContext)
        val repository = LudoStatsRepository(database.statsDao())
        val viewModelFactory = LudoViewModel.Factory(repository)

        setContent {
            LudoTheme {
                val viewModel: LudoViewModel = viewModel(factory = viewModelFactory)
                MenschAergereDichNichtApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun MenschAergereDichNichtApp(viewModel: LudoViewModel) {
    val destination by viewModel.destination.collectAsStateWithLifecycle()
    val setupSeats by viewModel.setupSeats.collectAsStateWithLifecycle()
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val overallStats by viewModel.overallStats.collectAsStateWithLifecycle()
    val leaderboard by viewModel.playerLeaderboard.collectAsStateWithLifecycle()
    val recentMatches by viewModel.recentMatches.collectAsStateWithLifecycle()
    val knownPlayerNames by viewModel.knownPlayerNames.collectAsStateWithLifecycle()

    // Full immersive board view when playing so the board is maximized on tablets & phones
    if (destination == AppDestination.GAME) {
        GameScreen(
            gameState = gameState,
            onRollDice = viewModel::rollDice,
            onSelectPiece = viewModel::selectPiece,
            onTogglePlayerAuto = viewModel::togglePlayerAuto,
            onTogglePause = viewModel::togglePause,
            onBackToLobby = { viewModel.navigateTo(AppDestination.LOBBY) },
            onAbandonGame = viewModel::abandonGameAndReturnToLobby,
            onOpenStats = { viewModel.navigateTo(AppDestination.STATS) },
            onRematch = viewModel::startRematch,
            modifier = Modifier.fillMaxSize()
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 780.dp

        if (useNavigationRail) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        NavigationRailItem(
                            selected = destination == AppDestination.LOBBY,
                            onClick = { viewModel.navigateTo(AppDestination.LOBBY) },
                            icon = {
                                Icon(
                                    imageVector = if (destination == AppDestination.LOBBY) {
                                        Icons.Rounded.Casino
                                    } else {
                                        Icons.Outlined.Casino
                                    },
                                    contentDescription = stringResource(R.string.nav_lobby)
                                )
                            },
                            label = { Text(text = stringResource(R.string.nav_lobby)) },
                            modifier = Modifier.testTag("nav_lobby")
                        )
                        if (gameState.isGameActive) {
                            NavigationRailItem(
                                selected = false,
                                onClick = { viewModel.navigateTo(AppDestination.GAME) },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Outlined.GridView,
                                        contentDescription = stringResource(R.string.nav_board)
                                    )
                                },
                                label = { Text(text = stringResource(R.string.nav_board)) },
                                modifier = Modifier.testTag("nav_board")
                            )
                        }
                        NavigationRailItem(
                            selected = destination == AppDestination.STATS,
                            onClick = { viewModel.navigateTo(AppDestination.STATS) },
                            icon = {
                                Icon(
                                    imageVector = if (destination == AppDestination.STATS) {
                                        Icons.Rounded.BarChart
                                    } else {
                                        Icons.Outlined.BarChart
                                    },
                                    contentDescription = stringResource(R.string.nav_stats)
                                )
                            },
                            label = { Text(text = stringResource(R.string.nav_stats)) },
                            modifier = Modifier.testTag("nav_stats")
                        )
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        when (destination) {
                            AppDestination.LOBBY -> LobbyScreen(
                                seats = setupSeats,
                                knownPlayerNames = knownPlayerNames,
                                activeGameState = gameState,
                                onToggleSeat = viewModel::toggleSeatEnabled,
                                onUpdateName = viewModel::updateSeatName,
                                onToggleSeatAuto = viewModel::toggleSeatStartAuto,
                                onQuickCount = viewModel::applyQuickPlayerCount,
                                onStartGame = viewModel::startNewGame,
                                onResumeGame = { viewModel.navigateTo(AppDestination.GAME) }
                            )
                            AppDestination.STATS -> StatisticsScreen(
                                overallStats = overallStats,
                                leaderboard = leaderboard,
                                recentMatches = recentMatches,
                                onResetStats = viewModel::clearAllStatistics,
                                onNavigateToLobby = { viewModel.navigateTo(AppDestination.LOBBY) }
                            )
                            AppDestination.GAME -> Unit
                        }
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        NavigationBarItem(
                            selected = destination == AppDestination.LOBBY,
                            onClick = { viewModel.navigateTo(AppDestination.LOBBY) },
                            icon = {
                                Icon(
                                    imageVector = if (destination == AppDestination.LOBBY) {
                                        Icons.Rounded.Casino
                                    } else {
                                        Icons.Outlined.Casino
                                    },
                                    contentDescription = stringResource(R.string.nav_lobby)
                                )
                            },
                            label = { Text(text = stringResource(R.string.nav_lobby)) },
                            modifier = Modifier.testTag("nav_lobby")
                        )
                        if (gameState.isGameActive) {
                            NavigationBarItem(
                                selected = false,
                                onClick = { viewModel.navigateTo(AppDestination.GAME) },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Rounded.GridView,
                                        contentDescription = stringResource(R.string.nav_board)
                                    )
                                },
                                label = { Text(text = stringResource(R.string.nav_board)) },
                                modifier = Modifier.testTag("nav_board")
                            )
                        }
                        NavigationBarItem(
                            selected = destination == AppDestination.STATS,
                            onClick = { viewModel.navigateTo(AppDestination.STATS) },
                            icon = {
                                Icon(
                                    imageVector = if (destination == AppDestination.STATS) {
                                        Icons.Rounded.BarChart
                                    } else {
                                        Icons.Outlined.BarChart
                                    },
                                    contentDescription = stringResource(R.string.nav_stats)
                                )
                            },
                            label = { Text(text = stringResource(R.string.nav_stats)) },
                            modifier = Modifier.testTag("nav_stats")
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (destination) {
                        AppDestination.LOBBY -> LobbyScreen(
                            seats = setupSeats,
                            knownPlayerNames = knownPlayerNames,
                            activeGameState = gameState,
                            onToggleSeat = viewModel::toggleSeatEnabled,
                            onUpdateName = viewModel::updateSeatName,
                            onToggleSeatAuto = viewModel::toggleSeatStartAuto,
                            onQuickCount = viewModel::applyQuickPlayerCount,
                            onStartGame = viewModel::startNewGame,
                            onResumeGame = { viewModel.navigateTo(AppDestination.GAME) }
                        )
                        AppDestination.STATS -> StatisticsScreen(
                            overallStats = overallStats,
                            leaderboard = leaderboard,
                            recentMatches = recentMatches,
                            onResetStats = viewModel::clearAllStatistics,
                            onNavigateToLobby = { viewModel.navigateTo(AppDestination.LOBBY) }
                        )
                        AppDestination.GAME -> Unit
                    }
                }
            }
        }
    }
}
