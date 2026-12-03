package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.games.chess.ChessScreen
import com.example.games.game2048.Game2048Screen
import com.example.games.memory.MemoryScreen
import com.example.games.sudoku.SudokuScreen
import com.example.games.tictactoe.TicTacToeScreen
import com.example.ui.components.NeonBottomNavBar
import com.example.ui.navigation.MindGamesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MoreGamesScreen
import com.example.ui.screens.ScoreboardScreen
import com.example.ui.theme.MindGamesTheme
import com.example.ui.theme.ObsidianBg

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            MindGamesTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = ObsidianBg
                ) {
                    MindGamesApp()
                }
            }
        }
    }
}

private val ScreenSaver = Saver<MindGamesScreen, String>(
    save = { it.route },
    restore = { route ->
        when (route) {
            MindGamesScreen.Scoreboard.route -> MindGamesScreen.Scoreboard
            MindGamesScreen.Chess.route -> MindGamesScreen.Chess
            MindGamesScreen.Sudoku.route -> MindGamesScreen.Sudoku
            MindGamesScreen.MoreGames.route -> MindGamesScreen.MoreGames
            MindGamesScreen.Game2048.route -> MindGamesScreen.Game2048
            MindGamesScreen.MemoryMatch.route -> MindGamesScreen.MemoryMatch
            MindGamesScreen.TicTacToe.route -> MindGamesScreen.TicTacToe
            else -> MindGamesScreen.Home
        }
    }
)

@Composable
fun MindGamesApp() {
    var currentScreen by rememberSaveable(stateSaver = ScreenSaver) {
        mutableStateOf<MindGamesScreen>(MindGamesScreen.Home)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NeonBottomNavBar(
                isScoreboardSelected = currentScreen == MindGamesScreen.Scoreboard,
                onSelectHome = { currentScreen = MindGamesScreen.Home },
                onSelectScoreboard = { currentScreen = MindGamesScreen.Scoreboard }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = {
                    val isTabSwitch = (initialState == MindGamesScreen.Home && targetState == MindGamesScreen.Scoreboard) ||
                        (initialState == MindGamesScreen.Scoreboard && targetState == MindGamesScreen.Home)
                    val goingHome = targetState == MindGamesScreen.Home
                    when {
                        isTabSwitch -> fadeIn(tween(200)).togetherWith(fadeOut(tween(160)))
                        goingHome -> (fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220)))
                            .togetherWith(fadeOut(tween(180)) + slideOutHorizontally(tween(200)) { it / 8 })
                        else -> (fadeIn(tween(240)) + slideInHorizontally(tween(240)) { it / 10 })
                            .togetherWith(fadeOut(tween(180)))
                    }
                },
                label = "mind_games_screen_transition"
            ) { screen ->
                when (screen) {
                    MindGamesScreen.Home -> HomeScreen(
                        onOpenChess = { currentScreen = MindGamesScreen.Chess },
                        onOpenSudoku = { currentScreen = MindGamesScreen.Sudoku },
                        onOpenMoreGames = { currentScreen = MindGamesScreen.MoreGames }
                    )

                    MindGamesScreen.Scoreboard -> ScoreboardScreen(
                        onNavigateHome = { currentScreen = MindGamesScreen.Home }
                    )

                    MindGamesScreen.Chess -> ChessScreen(
                        onBackToHome = { currentScreen = MindGamesScreen.Home }
                    )

                    MindGamesScreen.Sudoku -> SudokuScreen(
                        onBackToHome = { currentScreen = MindGamesScreen.Home }
                    )

                    MindGamesScreen.MoreGames -> MoreGamesScreen(
                        onBackToHome = { currentScreen = MindGamesScreen.Home },
                        onOpen2048 = { currentScreen = MindGamesScreen.Game2048 },
                        onOpenMemoryMatch = { currentScreen = MindGamesScreen.MemoryMatch },
                        onOpenTicTacToe = { currentScreen = MindGamesScreen.TicTacToe }
                    )

                    MindGamesScreen.Game2048 -> Game2048Screen(
                        onBackToHome = { currentScreen = MindGamesScreen.Home },
                        onBackToMore = { currentScreen = MindGamesScreen.MoreGames }
                    )

                    MindGamesScreen.MemoryMatch -> MemoryScreen(
                        onBackToHome = { currentScreen = MindGamesScreen.Home },
                        onBackToMore = { currentScreen = MindGamesScreen.MoreGames }
                    )

                    MindGamesScreen.TicTacToe -> TicTacToeScreen(
                        onBackToHome = { currentScreen = MindGamesScreen.Home },
                        onBackToMore = { currentScreen = MindGamesScreen.MoreGames }
                    )
                }
            }
        }
    }
}
