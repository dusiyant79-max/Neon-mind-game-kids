package com.example.games.game2048

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ScoreboardRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class SwipeDirection { UP, DOWN, LEFT, RIGHT }

data class Game2048Snapshot(
    val board: List<Int>,
    val score: Int
)

data class Game2048UiState(
    val board: List<Int> = List(16) { 0 },
    val score: Int = 0,
    val bestScore: Int = 0,
    val hasWon: Boolean = false,
    val keepPlayingAfterWin: Boolean = false,
    val isGameOver: Boolean = false,
    val lastMergedIndices: Set<Int> = emptySet(),
    val lastSpawnedIndex: Int? = null,
    val undoStack: List<Game2048Snapshot> = emptyList()
) {
    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val showWinBanner: Boolean get() = hasWon && !keepPlayingAfterWin
}

class Game2048ViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ScoreboardRepository.getInstance(application)
    private val _uiState = MutableStateFlow(Game2048UiState())
    val uiState: StateFlow<Game2048UiState> = _uiState.asStateFlow()

    private var recordedWinThisRun = false
    private var recordedRunPlayed = false

    init {
        newGame()
        viewModelScope.launch {
            repository.statsFlow.collect { stats ->
                _uiState.update { current ->
                    current.copy(bestScore = maxOf(stats.game2048HighScore, current.score))
                }
            }
        }
    }

    fun newGame() {
        recordedWinThisRun = false
        recordedRunPlayed = false
        val board = MutableList(16) { 0 }
        spawnTile(board)
        val secondIdx = spawnTile(board)
        _uiState.update { current ->
            Game2048UiState(
                board = board,
                score = 0,
                bestScore = current.bestScore,
                lastSpawnedIndex = secondIdx
            )
        }
    }

    fun continueAfterWin() {
        _uiState.update { it.copy(keepPlayingAfterWin = true) }
    }

    fun undo() {
        val current = _uiState.value
        if (current.undoStack.isEmpty()) return
        val prev = current.undoStack.last()
        _uiState.update {
            it.copy(
                board = prev.board,
                score = prev.score,
                isGameOver = false,
                lastMergedIndices = emptySet(),
                lastSpawnedIndex = null,
                undoStack = current.undoStack.dropLast(1)
            )
        }
    }

    fun move(direction: SwipeDirection) {
        val current = _uiState.value
        if (current.isGameOver || current.showWinBanner) return

        val nextBoard = current.board.toMutableList()
        var pointsGained = 0
        var moved = false
        val mergedIndices = mutableSetOf<Int>()

        for (lineIdx in 0..3) {
            val lineIndices = when (direction) {
                SwipeDirection.LEFT -> List(4) { c -> lineIdx * 4 + c }
                SwipeDirection.RIGHT -> List(4) { c -> lineIdx * 4 + (3 - c) }
                SwipeDirection.UP -> List(4) { r -> r * 4 + lineIdx }
                SwipeDirection.DOWN -> List(4) { r -> (3 - r) * 4 + lineIdx }
            }

            val nonZero = lineIndices.map { nextBoard[it] }.filter { it != 0 }
            val result = mutableListOf<Int>()
            val mergedPositionsInLine = mutableSetOf<Int>()

            var i = 0
            while (i < nonZero.size) {
                if (i + 1 < nonZero.size && nonZero[i] == nonZero[i + 1]) {
                    val mergedVal = nonZero[i] * 2
                    mergedPositionsInLine.add(result.size)
                    result.add(mergedVal)
                    pointsGained += mergedVal
                    i += 2
                } else {
                    result.add(nonZero[i])
                    i += 1
                }
            }
            while (result.size < 4) result.add(0)

            for (pos in 0..3) {
                val boardIdx = lineIndices[pos]
                if (nextBoard[boardIdx] != result[pos]) {
                    moved = true
                }
                nextBoard[boardIdx] = result[pos]
                if (pos in mergedPositionsInLine) {
                    mergedIndices.add(boardIdx)
                }
            }
        }

        if (!moved) return

        val spawned = spawnTile(nextBoard)
        val newScore = current.score + pointsGained
        val newBest = maxOf(current.bestScore, newScore)
        val reached2048 = current.hasWon || nextBoard.any { it >= 2048 }
        val gameOver = !hasAvailableMove(nextBoard)

        _uiState.update {
            it.copy(
                board = nextBoard,
                score = newScore,
                bestScore = newBest,
                hasWon = reached2048,
                isGameOver = gameOver,
                lastMergedIndices = mergedIndices,
                lastSpawnedIndex = spawned,
                undoStack = (it.undoStack + Game2048Snapshot(current.board, current.score)).takeLast(15)
            )
        }

        if (reached2048 && !recordedWinThisRun) {
            recordedWinThisRun = true
            recordedRunPlayed = true
            viewModelScope.launch { repository.record2048Win(newScore) }
        } else if (gameOver) {
            val alreadyCounted = recordedRunPlayed
            recordedRunPlayed = true
            viewModelScope.launch { repository.record2048GameOver(newScore, alreadyCounted) }
        } else if (newScore > current.bestScore) {
            viewModelScope.launch { repository.record2048ScoreUpdate(newScore) }
        }
    }

    private fun spawnTile(board: MutableList<Int>): Int? {
        val empty = board.indices.filter { board[it] == 0 }
        if (empty.isEmpty()) return null
        val idx = empty.random(Random)
        board[idx] = if (Random.nextFloat() < 0.9f) 2 else 4
        return idx
    }

    private fun hasAvailableMove(board: List<Int>): Boolean {
        if (board.any { it == 0 }) return true
        for (r in 0..3) {
            for (c in 0..3) {
                val v = board[r * 4 + c]
                if (c < 3 && board[r * 4 + c + 1] == v) return true
                if (r < 3 && board[(r + 1) * 4 + c] == v) return true
            }
        }
        return false
    }
}
