package com.boardverse.app.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.boardverse.app.domain.model.GameType
import com.boardverse.app.ui.BoardVerseViewModel
import com.boardverse.app.ui.screens.GameSetupScreen
import com.boardverse.app.ui.screens.GameplayScreen
import com.boardverse.app.ui.screens.HomeScreen
import com.boardverse.app.ui.screens.ResultsScreen
import com.boardverse.app.ui.screens.SettingsScreen
import com.boardverse.app.ui.screens.SplashScreen
import com.boardverse.app.ui.screens.StatsScreen

object BoardVerseRoutes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val SETUP = "setup"
    const val GAMEPLAY = "gameplay"
    const val RESULTS = "results"
    const val STATS = "stats"
    const val SETTINGS = "settings"
}

@Composable
fun BoardVerseNavHost(
    viewModel: BoardVerseViewModel,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val history by viewModel.matchHistory.collectAsStateWithLifecycle()
    val savedMatches by viewModel.savedMatches.collectAsStateWithLifecycle()
    val selectedGame by viewModel.selectedGameType.collectAsStateWithLifecycle()
    val setupPlayerCount by viewModel.setupPlayerCount.collectAsStateWithLifecycle()
    val setupSlots by viewModel.setupSlots.collectAsStateWithLifecycle()
    val ludoState by viewModel.ludoState.collectAsStateWithLifecycle()
    val snakesState by viewModel.snakesState.collectAsStateWithLifecycle()
    val isRolling by viewModel.isRolling.collectAsStateWithLifecycle()
    val rollingPreview by viewModel.rollingDicePreview.collectAsStateWithLifecycle()
    val isPaused by viewModel.isPaused.collectAsStateWithLifecycle()
    val lastResult by viewModel.lastResult.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = BoardVerseRoutes.SPLASH,
        modifier = modifier.fillMaxSize().safeDrawingPadding()
    ) {
        composable(BoardVerseRoutes.SPLASH) {
            SplashScreen(
                onFinished = {
                    navController.navigate(BoardVerseRoutes.HOME) {
                        popUpTo(BoardVerseRoutes.SPLASH) { inclusive = true }
                    }
                }
            )
        }

        composable(BoardVerseRoutes.HOME) {
            HomeScreen(
                soundEnabled = settings.soundEffectsEnabled,
                savedMatches = savedMatches,
                onToggleSound = { viewModel.toggleSfx(!settings.soundEffectsEnabled) },
                onPlayGame = { type ->
                    viewModel.selectGame(type)
                    navController.navigate(BoardVerseRoutes.SETUP)
                },
                onResumeSaved = { type ->
                    viewModel.resumeSavedMatch(type) {
                        navController.navigate(BoardVerseRoutes.GAMEPLAY)
                    }
                },
                onDiscardSaved = { type -> viewModel.discardSavedMatch(type) },
                onOpenStats = { navController.navigate(BoardVerseRoutes.STATS) },
                onOpenSettings = { navController.navigate(BoardVerseRoutes.SETTINGS) }
            )
        }

        composable(BoardVerseRoutes.SETUP) {
            GameSetupScreen(
                gameType = selectedGame,
                playerCount = setupPlayerCount,
                slots = setupSlots,
                onPlayerCountChange = { viewModel.setSetupPlayerCount(it) },
                onUpdateSlot = { idx, transform -> viewModel.updateSetupSlot(idx, transform) },
                onStartGame = {
                    val ok = viewModel.startNewMatch()
                    if (ok) {
                        navController.navigate(BoardVerseRoutes.GAMEPLAY) {
                            popUpTo(BoardVerseRoutes.HOME)
                        }
                    }
                    ok
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(BoardVerseRoutes.GAMEPLAY) {
            GameplayScreen(
                gameType = selectedGame,
                ludoState = ludoState,
                snakesState = snakesState,
                isRolling = isRolling,
                rollingDicePreview = rollingPreview,
                isPaused = isPaused,
                soundEnabled = settings.soundEffectsEnabled,
                onRollDice = {
                    if (selectedGame == GameType.LUDO) viewModel.rollLudoDice()
                    else viewModel.rollSnakesDice()
                },
                onSelectLudoToken = { viewModel.selectLudoToken(it) },
                onTogglePause = { viewModel.setPaused(it) },
                onToggleSound = { viewModel.toggleSfx(!settings.soundEffectsEnabled) },
                onRestartMatch = { viewModel.restartCurrentMatch() },
                onSaveAndExit = {
                    viewModel.saveAndExitToHome()
                    navController.navigate(BoardVerseRoutes.HOME) {
                        popUpTo(BoardVerseRoutes.HOME) { inclusive = true }
                    }
                },
                onMatchFinished = {
                    navController.navigate(BoardVerseRoutes.RESULTS) {
                        popUpTo(BoardVerseRoutes.HOME)
                    }
                }
            )
        }

        composable(BoardVerseRoutes.RESULTS) {
            val result = lastResult
            if (result != null) {
                ResultsScreen(
                    result = result,
                    onPlayAgain = {
                        viewModel.replayLastMatch()
                        navController.navigate(BoardVerseRoutes.GAMEPLAY) {
                            popUpTo(BoardVerseRoutes.HOME)
                        }
                    },
                    onReturnHome = {
                        navController.navigate(BoardVerseRoutes.HOME) {
                            popUpTo(BoardVerseRoutes.HOME) { inclusive = true }
                        }
                    }
                )
            }
        }

        composable(BoardVerseRoutes.STATS) {
            StatsScreen(
                stats = viewModel.computeStats(history),
                history = history,
                onBack = { navController.popBackStack() }
            )
        }

        composable(BoardVerseRoutes.SETTINGS) {
            SettingsScreen(
                settings = settings,
                onToggleSfx = { viewModel.toggleSfx(it) },
                onToggleMusic = { viewModel.toggleMusic(it) },
                onToggleVibration = { viewModel.toggleVibration(it) },
                onToggleDarkTheme = { viewModel.toggleDarkTheme(it) },
                onSetLanguage = { viewModel.setLanguage(it) },
                onSetAiSpeed = { viewModel.setAiSpeed(it) },
                onResetStats = { viewModel.resetAllStats() },
                onBack = { navController.popBackStack() }
            )
        }
    }
}
