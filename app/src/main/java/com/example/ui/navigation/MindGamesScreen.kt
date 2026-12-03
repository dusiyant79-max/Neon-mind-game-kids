package com.example.ui.navigation

sealed class MindGamesScreen(val route: String) {
    data object Home : MindGamesScreen("home")
    data object Scoreboard : MindGamesScreen("scoreboard")
    data object Chess : MindGamesScreen("chess")
    data object Sudoku : MindGamesScreen("sudoku")
    data object MoreGames : MindGamesScreen("more_games")
    data object Game2048 : MindGamesScreen("game_2048")
    data object MemoryMatch : MindGamesScreen("memory_match")
    data object TicTacToe : MindGamesScreen("tic_tac_toe")
}
