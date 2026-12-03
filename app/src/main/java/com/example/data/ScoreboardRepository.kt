package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.games.sudoku.SudokuDifficulty
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar
import java.util.TimeZone

private val Context.scoreboardDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "mind_games_scoreboard"
)

data class ScoreboardStats(
    val dailyStreak: Int = 0,
    val isPlayedToday: Boolean = false,
    val totalGamesPlayed: Int = 0,
    // Chess
    val chessMatchesWon: Int = 0,
    val chessMatchesPlayed: Int = 0,
    // Sudoku
    val sudokuPuzzlesSolved: Int = 0,
    val sudokuBestTimeSeconds: Int? = null,
    val sudokuHighestDifficultyRank: Int = 0, // 0=None, 1=Easy, 2=Medium, 3=Hard
    // 2048
    val game2048HighScore: Int = 0,
    val game2048Wins: Int = 0,
    val game2048Played: Int = 0,
    // Memory Match
    val memoryGamesWon: Int = 0,
    val memoryBestMoves: Int? = null,
    // Tic-Tac-Toe
    val tttWins: Int = 0,
    val tttPlayed: Int = 0
) {
    val chessWinPercentage: Int
        get() = if (chessMatchesPlayed == 0) 0 else ((chessMatchesWon * 100.0) / chessMatchesPlayed).toInt()

    val sudokuHighestDifficultyLabel: String
        get() = when (sudokuHighestDifficultyRank) {
            1 -> "Easy"
            2 -> "Medium"
            3 -> "Hard"
            else -> "—"
        }

    val sudokuBestTimeFormatted: String
        get() = sudokuBestTimeSeconds?.let { "%02d:%02d".format(it / 60, it % 60) } ?: "—"
}

class ScoreboardRepository private constructor(private val appContext: Context) {

    private object Keys {
        val STREAK_DAYS = intPreferencesKey("streak_days")
        val LAST_PLAYED_DAY = longPreferencesKey("last_played_day")
        val TOTAL_GAMES_PLAYED = intPreferencesKey("total_games_played")

        val CHESS_WON = intPreferencesKey("chess_won")
        val CHESS_PLAYED = intPreferencesKey("chess_played")

        val SUDOKU_SOLVED = intPreferencesKey("sudoku_solved")
        val SUDOKU_BEST_TIME = intPreferencesKey("sudoku_best_time")
        val SUDOKU_HIGHEST_DIFF = intPreferencesKey("sudoku_highest_diff")

        val GAME_2048_HIGH_SCORE = intPreferencesKey("game_2048_high_score")
        val GAME_2048_WINS = intPreferencesKey("game_2048_wins")
        val GAME_2048_PLAYED = intPreferencesKey("game_2048_played")

        val MEMORY_WON = intPreferencesKey("memory_won")
        val MEMORY_BEST_MOVES = intPreferencesKey("memory_best_moves")

        val TTT_WON = intPreferencesKey("ttt_won")
        val TTT_PLAYED = intPreferencesKey("ttt_played")
    }

    val statsFlow: Flow<ScoreboardStats> = appContext.scoreboardDataStore.data.map { prefs ->
        val today = currentLocalDayNumber()
        val lastPlayed = prefs[Keys.LAST_PLAYED_DAY] ?: -1L
        val storedStreak = prefs[Keys.STREAK_DAYS] ?: 0
        val activeStreak = when {
            lastPlayed == today -> storedStreak.coerceAtLeast(1)
            lastPlayed == today - 1L -> storedStreak
            else -> 0
        }

        val bestSudokuTime = prefs[Keys.SUDOKU_BEST_TIME]?.takeIf { it > 0 }
        val bestMemoryMoves = prefs[Keys.MEMORY_BEST_MOVES]?.takeIf { it > 0 }

        ScoreboardStats(
            dailyStreak = activeStreak,
            isPlayedToday = lastPlayed == today,
            totalGamesPlayed = prefs[Keys.TOTAL_GAMES_PLAYED] ?: 0,
            chessMatchesWon = prefs[Keys.CHESS_WON] ?: 0,
            chessMatchesPlayed = prefs[Keys.CHESS_PLAYED] ?: 0,
            sudokuPuzzlesSolved = prefs[Keys.SUDOKU_SOLVED] ?: 0,
            sudokuBestTimeSeconds = bestSudokuTime,
            sudokuHighestDifficultyRank = prefs[Keys.SUDOKU_HIGHEST_DIFF] ?: 0,
            game2048HighScore = prefs[Keys.GAME_2048_HIGH_SCORE] ?: 0,
            game2048Wins = prefs[Keys.GAME_2048_WINS] ?: 0,
            game2048Played = prefs[Keys.GAME_2048_PLAYED] ?: 0,
            memoryGamesWon = prefs[Keys.MEMORY_WON] ?: 0,
            memoryBestMoves = bestMemoryMoves,
            tttWins = prefs[Keys.TTT_WON] ?: 0,
            tttPlayed = prefs[Keys.TTT_PLAYED] ?: 0
        )
    }

    suspend fun recordChessMatch(won: Boolean) {
        appContext.scoreboardDataStore.edit { prefs ->
            prefs[Keys.CHESS_PLAYED] = (prefs[Keys.CHESS_PLAYED] ?: 0) + 1
            if (won) {
                prefs[Keys.CHESS_WON] = (prefs[Keys.CHESS_WON] ?: 0) + 1
            }
            prefs[Keys.TOTAL_GAMES_PLAYED] = (prefs[Keys.TOTAL_GAMES_PLAYED] ?: 0) + 1
            touchDailyStreak(prefs)
        }
    }

    suspend fun recordSudokuSolved(elapsedSeconds: Int, difficulty: SudokuDifficulty) {
        val diffRank = when (difficulty) {
            SudokuDifficulty.EASY -> 1
            SudokuDifficulty.MEDIUM -> 2
            SudokuDifficulty.HARD -> 3
        }
        appContext.scoreboardDataStore.edit { prefs ->
            prefs[Keys.SUDOKU_SOLVED] = (prefs[Keys.SUDOKU_SOLVED] ?: 0) + 1
            val existingBest = prefs[Keys.SUDOKU_BEST_TIME]
            val clampedTime = elapsedSeconds.coerceAtLeast(1)
            if (existingBest == null || existingBest <= 0 || clampedTime < existingBest) {
                prefs[Keys.SUDOKU_BEST_TIME] = clampedTime
            }
            val existingDiff = prefs[Keys.SUDOKU_HIGHEST_DIFF] ?: 0
            if (diffRank > existingDiff) {
                prefs[Keys.SUDOKU_HIGHEST_DIFF] = diffRank
            }
            prefs[Keys.TOTAL_GAMES_PLAYED] = (prefs[Keys.TOTAL_GAMES_PLAYED] ?: 0) + 1
            touchDailyStreak(prefs)
        }
    }

    suspend fun record2048ScoreUpdate(score: Int) {
        if (score <= 0) return
        appContext.scoreboardDataStore.edit { prefs ->
            val currentHigh = prefs[Keys.GAME_2048_HIGH_SCORE] ?: 0
            if (score > currentHigh) {
                prefs[Keys.GAME_2048_HIGH_SCORE] = score
            }
        }
    }

    suspend fun record2048Win(score: Int) {
        appContext.scoreboardDataStore.edit { prefs ->
            prefs[Keys.GAME_2048_WINS] = (prefs[Keys.GAME_2048_WINS] ?: 0) + 1
            prefs[Keys.GAME_2048_PLAYED] = (prefs[Keys.GAME_2048_PLAYED] ?: 0) + 1
            val currentHigh = prefs[Keys.GAME_2048_HIGH_SCORE] ?: 0
            if (score > currentHigh) {
                prefs[Keys.GAME_2048_HIGH_SCORE] = score
            }
            prefs[Keys.TOTAL_GAMES_PLAYED] = (prefs[Keys.TOTAL_GAMES_PLAYED] ?: 0) + 1
            touchDailyStreak(prefs)
        }
    }

    suspend fun record2048GameOver(score: Int, alreadyCountedRun: Boolean) {
        appContext.scoreboardDataStore.edit { prefs ->
            val currentHigh = prefs[Keys.GAME_2048_HIGH_SCORE] ?: 0
            if (score > currentHigh) {
                prefs[Keys.GAME_2048_HIGH_SCORE] = score
            }
            if (!alreadyCountedRun) {
                prefs[Keys.GAME_2048_PLAYED] = (prefs[Keys.GAME_2048_PLAYED] ?: 0) + 1
                prefs[Keys.TOTAL_GAMES_PLAYED] = (prefs[Keys.TOTAL_GAMES_PLAYED] ?: 0) + 1
                touchDailyStreak(prefs)
            }
        }
    }

    suspend fun recordMemoryMatchWin(moves: Int) {
        appContext.scoreboardDataStore.edit { prefs ->
            prefs[Keys.MEMORY_WON] = (prefs[Keys.MEMORY_WON] ?: 0) + 1
            val existingBest = prefs[Keys.MEMORY_BEST_MOVES]
            if (existingBest == null || existingBest <= 0 || moves < existingBest) {
                prefs[Keys.MEMORY_BEST_MOVES] = moves
            }
            prefs[Keys.TOTAL_GAMES_PLAYED] = (prefs[Keys.TOTAL_GAMES_PLAYED] ?: 0) + 1
            touchDailyStreak(prefs)
        }
    }

    suspend fun recordTicTacToeRound(won: Boolean) {
        appContext.scoreboardDataStore.edit { prefs ->
            prefs[Keys.TTT_PLAYED] = (prefs[Keys.TTT_PLAYED] ?: 0) + 1
            if (won) {
                prefs[Keys.TTT_WON] = (prefs[Keys.TTT_WON] ?: 0) + 1
            }
            prefs[Keys.TOTAL_GAMES_PLAYED] = (prefs[Keys.TOTAL_GAMES_PLAYED] ?: 0) + 1
            touchDailyStreak(prefs)
        }
    }

    suspend fun resetAll() {
        appContext.scoreboardDataStore.edit { it.clear() }
    }

    private fun touchDailyStreak(prefs: MutablePreferences) {
        val today = currentLocalDayNumber()
        val lastPlayed = prefs[Keys.LAST_PLAYED_DAY] ?: -1L
        val storedStreak = prefs[Keys.STREAK_DAYS] ?: 0

        val updatedStreak = when {
            lastPlayed == today -> storedStreak.coerceAtLeast(1)
            lastPlayed == today - 1L -> storedStreak + 1
            else -> 1
        }
        prefs[Keys.STREAK_DAYS] = updatedStreak
        prefs[Keys.LAST_PLAYED_DAY] = today
    }

    private fun currentLocalDayNumber(): Long {
        val local = Calendar.getInstance()
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
        }
        return utc.timeInMillis / 86_400_000L
    }

    companion object {
        @Volatile
        private var instance: ScoreboardRepository? = null

        fun getInstance(context: Context): ScoreboardRepository {
            return instance ?: synchronized(this) {
                instance ?: ScoreboardRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
