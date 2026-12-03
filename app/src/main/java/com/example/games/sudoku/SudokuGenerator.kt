package com.example.games.sudoku

import kotlin.random.Random

enum class SudokuDifficulty(val label: String, val targetClues: Int) {
    EASY("Easy", 40),
    MEDIUM("Medium", 32),
    HARD("Hard", 25)
}

data class GeneratedSudoku(
    val puzzle: List<Int>,   // 81 ints, 0 for empty
    val solution: List<Int>  // 81 ints, 1..9
)

object SudokuGenerator {

    fun generate(difficulty: SudokuDifficulty): GeneratedSudoku {
        val solution = IntArray(81)
        // Fill the 3 independent diagonal 3x3 boxes randomly first for instant generation
        for (box in 0..2) {
            val digits = (1..9).shuffled(Random)
            var idx = 0
            for (r in 0..2) {
                for (c in 0..2) {
                    solution[(box * 3 + r) * 9 + (box * 3 + c)] = digits[idx++]
                }
            }
        }
        solveBoard(solution)

        val puzzle = solution.copyOf()
        val cellsToRemove = 81 - difficulty.targetClues
        val indices = (0 until 81).shuffled(Random)
        var removed = 0

        for (index in indices) {
            if (removed >= cellsToRemove) break
            val backup = puzzle[index]
            puzzle[index] = 0

            // Enforce uniqueness for easy/medium and fast bounded check for hard
            val copy = puzzle.copyOf()
            if (countSolutions(copy, limit = 2) == 1) {
                removed++
            } else {
                puzzle[index] = backup
            }
        }

        return GeneratedSudoku(
            puzzle = puzzle.toList(),
            solution = solution.toList()
        )
    }

    private fun isValidPlacement(board: IntArray, index: Int, num: Int): Boolean {
        val row = index / 9
        val col = index % 9
        val rowStart = row * 9
        for (c in 0..8) {
            if (board[rowStart + c] == num) return false
        }
        for (r in 0..8) {
            if (board[r * 9 + col] == num) return false
        }
        val boxRow = (row / 3) * 3
        val boxCol = (col / 3) * 3
        for (r in 0..2) {
            for (c in 0..2) {
                if (board[(boxRow + r) * 9 + (boxCol + c)] == num) return false
            }
        }
        return true
    }

    private fun solveBoard(board: IntArray): Boolean {
        val emptyIndex = findBestEmptyCell(board)
        if (emptyIndex == -1) return true
        val candidates = (1..9).shuffled(Random)
        for (num in candidates) {
            if (isValidPlacement(board, emptyIndex, num)) {
                board[emptyIndex] = num
                if (solveBoard(board)) return true
                board[emptyIndex] = 0
            }
        }
        return false
    }

    private fun countSolutions(board: IntArray, limit: Int): Int {
        val emptyIndex = findBestEmptyCell(board)
        if (emptyIndex == -1) return 1
        var count = 0
        for (num in 1..9) {
            if (isValidPlacement(board, emptyIndex, num)) {
                board[emptyIndex] = num
                count += countSolutions(board, limit - count)
                board[emptyIndex] = 0
                if (count >= limit) return count
            }
        }
        return count
    }

    // MRV (Minimum Remaining Values) heuristic keeps uniqueness solver lightning fast
    private fun findBestEmptyCell(board: IntArray): Int {
        var bestIdx = -1
        var bestCount = 10
        for (i in 0 until 81) {
            if (board[i] == 0) {
                var validCount = 0
                for (num in 1..9) {
                    if (isValidPlacement(board, i, num)) validCount++
                }
                if (validCount < bestCount) {
                    bestCount = validCount
                    bestIdx = i
                    if (validCount <= 1) return bestIdx
                }
            }
        }
        return bestIdx
    }
}
