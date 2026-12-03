package com.example.games.memory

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

enum class MemoryGridSize(val label: String, val columns: Int, val pairs: Int) {
    CLASSIC_4X4("4×4 Classic", 4, 8),
    CHALLENGE_4X5("4×5 Challenge", 4, 10)
}

data class MemoryCard(
    val id: Int,
    val symbolId: Int,
    val isFaceUp: Boolean = false,
    val isMatched: Boolean = false
)

data class MemoryUiState(
    val gridSize: MemoryGridSize = MemoryGridSize.CLASSIC_4X4,
    val cards: List<MemoryCard> = emptyList(),
    val moves: Int = 0,
    val matchedPairs: Int = 0,
    val streak: Int = 0,
    val elapsedSeconds: Int = 0,
    val isComparing: Boolean = false,
    val isCompleted: Boolean = false
)

class MemoryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ScoreboardRepository.getInstance(application)
    private val _uiState = MutableStateFlow(MemoryUiState())
    val uiState: StateFlow<MemoryUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var compareJob: Job? = null
    private var firstSelectedId: Int? = null
    private var recordedCurrentGame = false

    init {
        startNewGame(MemoryGridSize.CLASSIC_4X4)
    }

    fun startNewGame(gridSize: MemoryGridSize = _uiState.value.gridSize) {
        timerJob?.cancel()
        compareJob?.cancel()
        firstSelectedId = null
        recordedCurrentGame = false

        val symbols = (0 until gridSize.pairs).flatMap { listOf(it, it) }.shuffled()
        val cards = symbols.mapIndexed { idx, sym -> MemoryCard(id = idx, symbolId = sym) }

        _uiState.value = MemoryUiState(
            gridSize = gridSize,
            cards = cards
        )
        startTimer()
    }

    fun onCardClicked(cardId: Int) {
        val current = _uiState.value
        if (current.isComparing || current.isCompleted) return
        val card = current.cards.firstOrNull { it.id == cardId } ?: return
        if (card.isFaceUp || card.isMatched) return

        val flippedCards = current.cards.map {
            if (it.id == cardId) it.copy(isFaceUp = true) else it
        }

        val firstId = firstSelectedId
        if (firstId == null) {
            firstSelectedId = cardId
            _uiState.update { it.copy(cards = flippedCards) }
            return
        }

        val firstCard = flippedCards.first { it.id == firstId }
        val secondCard = flippedCards.first { it.id == cardId }
        firstSelectedId = null
        val nextMoves = current.moves + 1

        if (firstCard.symbolId == secondCard.symbolId) {
            val matchedCards = flippedCards.map {
                if (it.id == firstCard.id || it.id == secondCard.id) it.copy(isMatched = true) else it
            }
            val nextPairs = current.matchedPairs + 1
            val completed = nextPairs >= current.gridSize.pairs
            if (completed) {
                timerJob?.cancel()
                if (!recordedCurrentGame) {
                    recordedCurrentGame = true
                    viewModelScope.launch { repository.recordMemoryMatchWin(nextMoves) }
                }
            }

            _uiState.update {
                it.copy(
                    cards = matchedCards,
                    moves = nextMoves,
                    matchedPairs = nextPairs,
                    streak = it.streak + 1,
                    isCompleted = completed
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    cards = flippedCards,
                    moves = nextMoves,
                    streak = 0,
                    isComparing = true
                )
            }
            compareJob?.cancel()
            compareJob = viewModelScope.launch {
                delay(650L)
                _uiState.update { state ->
                    state.copy(
                        cards = state.cards.map {
                            if (it.id == firstCard.id || it.id == secondCard.id) it.copy(isFaceUp = false) else it
                        },
                        isComparing = false
                    )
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
                    if (state.isCompleted) state
                    else state.copy(elapsedSeconds = state.elapsedSeconds + 1)
                }
            }
        }
    }
}
