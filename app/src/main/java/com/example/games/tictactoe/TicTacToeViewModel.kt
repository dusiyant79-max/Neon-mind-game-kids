package com.example.games.tictactoe

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ScoreboardRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class TttMark { X, O }
enum class TttMode { VS_AI, TWO_PLAYER }
enum class TttAiDifficulty { CASUAL, UNBEATABLE }

data class TicTacToeUiState(
    val board: List<TttMark?> = List(9) { null },
    val currentTurn: TttMark = TttMark.X,
    val mode: TttMode = TttMode.VS_AI,
    val aiDifficulty: TttAiDifficulty = TttAiDifficulty.UNBEATABLE,
    val winner: TttMark? = null,
    val winningLine: List<Int> = emptyList(),
    val isDraw: Boolean = false,
    val isAiThinking: Boolean = false,
    val xScore: Int = 0,
    val oScore: Int = 0,
    val draws: Int = 0
) {
    val isRoundOver: Boolean get() = winner != null || isDraw
}

class TicTacToeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ScoreboardRepository.getInstance(application)
    private val _uiState = MutableStateFlow(TicTacToeUiState())
    val uiState: StateFlow<TicTacToeUiState> = _uiState.asStateFlow()

    private var aiJob: Job? = null

    private val winPatterns = listOf(
        listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
        listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
        listOf(0, 4, 8), listOf(2, 4, 6)
    )

    fun setMode(mode: TttMode) {
        if (_uiState.value.mode == mode) return
        aiJob?.cancel()
        _uiState.value = TicTacToeUiState(
            mode = mode,
            aiDifficulty = _uiState.value.aiDifficulty
        )
    }

    fun setDifficulty(difficulty: TttAiDifficulty) {
        if (_uiState.value.aiDifficulty == difficulty) return
        aiJob?.cancel()
        _uiState.update {
            it.copy(
                aiDifficulty = difficulty,
                board = List(9) { null },
                currentTurn = TttMark.X,
                winner = null,
                winningLine = emptyList(),
                isDraw = false,
                isAiThinking = false
            )
        }
    }

    fun nextRound() {
        aiJob?.cancel()
        _uiState.update {
            it.copy(
                board = List(9) { null },
                currentTurn = TttMark.X,
                winner = null,
                winningLine = emptyList(),
                isDraw = false,
                isAiThinking = false
            )
        }
    }

    fun resetAllScores() {
        aiJob?.cancel()
        val current = _uiState.value
        _uiState.value = TicTacToeUiState(
            mode = current.mode,
            aiDifficulty = current.aiDifficulty
        )
    }

    fun onCellClicked(index: Int) {
        val current = _uiState.value
        if (current.isRoundOver || current.isAiThinking) return
        if (current.board[index] != null) return
        if (current.mode == TttMode.VS_AI && current.currentTurn == TttMark.O) return

        applyMove(index)
    }

    private fun applyMove(index: Int) {
        val current = _uiState.value
        val nextBoard = current.board.toMutableList()
        val mark = current.currentTurn
        nextBoard[index] = mark

        val winLine = findWinLine(nextBoard, mark)
        val draw = winLine == null && nextBoard.none { it == null }

        _uiState.update { state ->
            state.copy(
                board = nextBoard,
                currentTurn = if (mark == TttMark.X) TttMark.O else TttMark.X,
                winner = if (winLine != null) mark else null,
                winningLine = winLine ?: emptyList(),
                isDraw = draw,
                isAiThinking = false,
                xScore = if (winLine != null && mark == TttMark.X) state.xScore + 1 else state.xScore,
                oScore = if (winLine != null && mark == TttMark.O) state.oScore + 1 else state.oScore,
                draws = if (draw) state.draws + 1 else state.draws
            )
        }

        val updated = _uiState.value
        if (updated.isRoundOver) {
            val won = when (updated.mode) {
                TttMode.VS_AI -> updated.winner == TttMark.X
                TttMode.TWO_PLAYER -> updated.winner != null
            }
            viewModelScope.launch { repository.recordTicTacToeRound(won) }
        } else if (updated.mode == TttMode.VS_AI && updated.currentTurn == TttMark.O) {
            triggerAiTurn(updated.board, updated.aiDifficulty)
        }
    }

    private fun triggerAiTurn(board: List<TttMark?>, difficulty: TttAiDifficulty) {
        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            _uiState.update { it.copy(isAiThinking = true) }
            delay(320L)
            val chosen = chooseAiMove(board, difficulty)
            if (chosen != null) {
                applyMove(chosen)
            } else {
                _uiState.update { it.copy(isAiThinking = false) }
            }
        }
    }

    private fun chooseAiMove(board: List<TttMark?>, difficulty: TttAiDifficulty): Int? {
        val empty = board.indices.filter { board[it] == null }
        if (empty.isEmpty()) return null

        if (difficulty == TttAiDifficulty.CASUAL && Random.nextFloat() < 0.45f) {
            return empty.random(Random)
        }

        var bestScore = Int.MIN_VALUE
        val bestMoves = mutableListOf<Int>()
        val mutable = board.toMutableList()

        for (idx in empty) {
            mutable[idx] = TttMark.O
            val score = minimax(mutable, depth = 0, isMaximizing = false)
            mutable[idx] = null
            if (score > bestScore) {
                bestScore = score
                bestMoves.clear()
                bestMoves.add(idx)
            } else if (score == bestScore) {
                bestMoves.add(idx)
            }
        }
        return bestMoves.randomOrNull() ?: empty.first()
    }

    private fun minimax(board: MutableList<TttMark?>, depth: Int, isMaximizing: Boolean): Int {
        if (findWinLine(board, TttMark.O) != null) return 10 - depth
        if (findWinLine(board, TttMark.X) != null) return depth - 10
        if (board.none { it == null }) return 0

        if (isMaximizing) {
            var best = Int.MIN_VALUE
            for (i in 0..8) {
                if (board[i] == null) {
                    board[i] = TttMark.O
                    best = maxOf(best, minimax(board, depth + 1, false))
                    board[i] = null
                }
            }
            return best
        } else {
            var best = Int.MAX_VALUE
            for (i in 0..8) {
                if (board[i] == null) {
                    board[i] = TttMark.X
                    best = minOf(best, minimax(board, depth + 1, true))
                    board[i] = null
                }
            }
            return best
        }
    }

    private fun findWinLine(board: List<TttMark?>, mark: TttMark): List<Int>? {
        return winPatterns.firstOrNull { pattern ->
            pattern.all { board[it] == mark }
        }
    }
}
