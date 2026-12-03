package com.example.games.sudoku

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ScoreboardRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SudokuCell(
    val value: Int = 0,
    val isFixed: Boolean = false,
    val notes: Set<Int> = emptySet()
)

data class SudokuUiState(
    val difficulty: SudokuDifficulty = SudokuDifficulty.EASY,
    val cells: List<SudokuCell> = List(81) { SudokuCell() },
    val solution: List<Int> = List(81) { 0 },
    val selectedIndex: Int? = null,
    val notesMode: Boolean = false,
    val mistakes: Int = 0,
    val hintsUsed: Int = 0,
    val elapsedSeconds: Int = 0,
    val isSolved: Boolean = false,
    val isGenerating: Boolean = true,
    val undoStack: List<List<SudokuCell>> = emptyList()
) {
    val canUndo: Boolean get() = undoStack.isNotEmpty() && !isSolved
    val emptyCount: Int get() = cells.count { it.value == 0 }

    fun countOfDigit(digit: Int): Int = cells.count { it.value == digit }

    fun isErrorCell(index: Int): Boolean {
        val cell = cells[index]
        if (cell.value == 0 || cell.isFixed) return false
        return cell.value != solution[index]
    }
}

class SudokuViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ScoreboardRepository.getInstance(application)
    private val _uiState = MutableStateFlow(SudokuUiState())
    val uiState: StateFlow<SudokuUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var generationJob: Job? = null
    private var recordedCurrentPuzzle = false

    init {
        startNewGame(SudokuDifficulty.EASY)
    }

    fun startNewGame(difficulty: SudokuDifficulty = _uiState.value.difficulty) {
        timerJob?.cancel()
        generationJob?.cancel()
        recordedCurrentPuzzle = false

        _uiState.update {
            it.copy(
                difficulty = difficulty,
                isGenerating = true,
                isSolved = false,
                selectedIndex = null
            )
        }

        generationJob = viewModelScope.launch {
            val generated = withContext(Dispatchers.Default) {
                SudokuGenerator.generate(difficulty)
            }
            val cells = generated.puzzle.map { digit ->
                SudokuCell(value = digit, isFixed = digit != 0)
            }
            _uiState.value = SudokuUiState(
                difficulty = difficulty,
                cells = cells,
                solution = generated.solution,
                selectedIndex = cells.indexOfFirst { !it.isFixed }.takeIf { it >= 0 },
                isGenerating = false
            )
            startTimer()
        }
    }

    fun selectCell(index: Int) {
        if (_uiState.value.isGenerating) return
        _uiState.update { it.copy(selectedIndex = index) }
    }

    fun toggleNotesMode() {
        _uiState.update { it.copy(notesMode = !it.notesMode) }
    }

    fun inputDigit(digit: Int) {
        val current = _uiState.value
        val index = current.selectedIndex ?: return
        if (current.isSolved || current.isGenerating) return
        val cell = current.cells[index]
        if (cell.isFixed) return

        val updatedCells = current.cells.toMutableList()
        if (current.notesMode) {
            if (cell.value != 0) return
            val nextNotes = if (digit in cell.notes) cell.notes - digit else cell.notes + digit
            updatedCells[index] = cell.copy(notes = nextNotes)
            _uiState.update {
                it.copy(
                    cells = updatedCells,
                    undoStack = (it.undoStack + listOf(current.cells)).takeLast(40)
                )
            }
            return
        }

        if (cell.value == digit) {
            updatedCells[index] = cell.copy(value = 0)
            _uiState.update {
                it.copy(
                    cells = updatedCells,
                    undoStack = (it.undoStack + listOf(current.cells)).takeLast(40)
                )
            }
            return
        }

        val isCorrect = current.solution[index] == digit
        updatedCells[index] = cell.copy(value = digit, notes = emptySet())

        // Auto-clear pencil notes in peers when placing a valid digit
        if (isCorrect) {
            clearPeerNotes(updatedCells, index, digit)
        }

        val solved = updatedCells.indices.all { i -> updatedCells[i].value == current.solution[i] }
        if (solved) {
            timerJob?.cancel()
            recordPuzzleSolved(current.elapsedSeconds, current.difficulty)
        }

        _uiState.update {
            it.copy(
                cells = updatedCells,
                mistakes = if (isCorrect) it.mistakes else it.mistakes + 1,
                isSolved = solved,
                undoStack = (it.undoStack + listOf(current.cells)).takeLast(40)
            )
        }
    }

    fun eraseSelected() {
        val current = _uiState.value
        val index = current.selectedIndex ?: return
        if (current.isSolved || current.isGenerating) return
        val cell = current.cells[index]
        if (cell.isFixed || (cell.value == 0 && cell.notes.isEmpty())) return

        val updated = current.cells.toMutableList()
        updated[index] = cell.copy(value = 0, notes = emptySet())
        _uiState.update {
            it.copy(
                cells = updated,
                undoStack = (it.undoStack + listOf(current.cells)).takeLast(40)
            )
        }
    }

    fun undo() {
        val current = _uiState.value
        if (!current.canUndo) return
        val previous = current.undoStack.last()
        _uiState.update {
            it.copy(
                cells = previous,
                undoStack = current.undoStack.dropLast(1)
            )
        }
    }

    fun useHint() {
        val current = _uiState.value
        if (current.isSolved || current.isGenerating) return

        val selectedIdx = current.selectedIndex
        val targetIdx = when {
            selectedIdx != null && !current.cells[selectedIdx].isFixed &&
                current.cells[selectedIdx].value != current.solution[selectedIdx] -> selectedIdx
            else -> current.cells.indices.firstOrNull {
                !current.cells[it].isFixed && current.cells[it].value != current.solution[it]
            }
        } ?: return

        val answer = current.solution[targetIdx]
        val updated = current.cells.toMutableList()
        updated[targetIdx] = updated[targetIdx].copy(value = answer, notes = emptySet())
        clearPeerNotes(updated, targetIdx, answer)

        val solved = updated.indices.all { i -> updated[i].value == current.solution[i] }
        if (solved) {
            timerJob?.cancel()
            recordPuzzleSolved(current.elapsedSeconds, current.difficulty)
        }

        _uiState.update {
            it.copy(
                cells = updated,
                selectedIndex = targetIdx,
                hintsUsed = it.hintsUsed + 1,
                isSolved = solved,
                undoStack = (it.undoStack + listOf(current.cells)).takeLast(40)
            )
        }
    }

    private fun recordPuzzleSolved(elapsedSeconds: Int, difficulty: SudokuDifficulty) {
        if (recordedCurrentPuzzle) return
        recordedCurrentPuzzle = true
        viewModelScope.launch {
            repository.recordSudokuSolved(elapsedSeconds, difficulty)
        }
    }

    private fun clearPeerNotes(cells: MutableList<SudokuCell>, index: Int, digit: Int) {
        val row = index / 9
        val col = index % 9
        val boxRow = (row / 3) * 3
        val boxCol = (col / 3) * 3
        for (i in 0 until 81) {
            if (i == index || cells[i].notes.isEmpty()) continue
            val r = i / 9
            val c = i % 9
            val sameBox = (r / 3) * 3 == boxRow && (c / 3) * 3 == boxCol
            if (r == row || c == col || sameBox) {
                if (digit in cells[i].notes) {
                    cells[i] = cells[i].copy(notes = cells[i].notes - digit)
                }
            }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _uiState.update { state ->
                    if (state.isSolved || state.isGenerating) state
                    else state.copy(elapsedSeconds = state.elapsedSeconds + 1)
                }
            }
        }
    }
}
