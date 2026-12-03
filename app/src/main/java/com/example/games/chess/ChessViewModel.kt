package com.example.games.chess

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

data class ChessUiState(
    val gameState: ChessBoardState = ChessEngine.initialState(),
    val mode: ChessMode = ChessMode.VS_AI,
    val aiLevel: ChessAiLevel = ChessAiLevel.TACTICAL,
    val selectedSquare: Int? = null,
    val legalMovesForSelected: List<ChessMove> = emptyList(),
    val pendingPromotion: Pair<Int, Int>? = null,
    val isAiThinking: Boolean = false,
    val history: List<ChessBoardState> = emptyList()
) {
    val canUndo: Boolean get() = history.isNotEmpty() && !isAiThinking
    val checkedKingSquare: Int?
        get() = if (gameState.status == ChessGameStatus.CHECK ||
            gameState.status == ChessGameStatus.CHECKMATE_WHITE_WINS ||
            gameState.status == ChessGameStatus.CHECKMATE_BLACK_WINS
        ) {
            ChessEngine.findKingSquare(gameState.board, gameState.turn).takeIf { it >= 0 }
        } else null
}

class ChessViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ScoreboardRepository.getInstance(application)
    private val _uiState = MutableStateFlow(ChessUiState())
    val uiState: StateFlow<ChessUiState> = _uiState.asStateFlow()

    private var aiJob: Job? = null
    private var recordedCurrentMatch = false

    fun setMode(mode: ChessMode) {
        if (_uiState.value.mode == mode) return
        aiJob?.cancel()
        recordedCurrentMatch = false
        _uiState.value = ChessUiState(
            mode = mode,
            aiLevel = _uiState.value.aiLevel
        )
    }

    fun setAiLevel(level: ChessAiLevel) {
        _uiState.update { it.copy(aiLevel = level) }
    }

    fun newGame() {
        aiJob?.cancel()
        recordedCurrentMatch = false
        val current = _uiState.value
        _uiState.value = ChessUiState(
            mode = current.mode,
            aiLevel = current.aiLevel
        )
    }

    fun onSquareClicked(square: Int) {
        val current = _uiState.value
        if (current.isAiThinking || current.gameState.status.isGameOver || current.pendingPromotion != null) {
            return
        }
        if (current.mode == ChessMode.VS_AI && current.gameState.turn == PieceColor.BLACK) {
            return
        }

        val matchingMove = current.legalMovesForSelected.firstOrNull { it.to == square }
        if (matchingMove != null) {
            if (matchingMove.promotion != null) {
                _uiState.update { it.copy(pendingPromotion = matchingMove.from to matchingMove.to) }
                return
            }
            commitMove(matchingMove)
            return
        }

        val clickedPiece = current.gameState.board[square]
        if (clickedPiece != null && clickedPiece.color == current.gameState.turn) {
            if (current.selectedSquare == square) {
                _uiState.update { it.copy(selectedSquare = null, legalMovesForSelected = emptyList()) }
            } else {
                val legal = ChessEngine.legalMovesForSquare(current.gameState, square)
                _uiState.update { it.copy(selectedSquare = square, legalMovesForSelected = legal) }
            }
        } else {
            _uiState.update { it.copy(selectedSquare = null, legalMovesForSelected = emptyList()) }
        }
    }

    fun selectPromotion(pieceType: PieceType) {
        val pending = _uiState.value.pendingPromotion ?: return
        _uiState.update { it.copy(pendingPromotion = null) }
        commitMove(ChessMove(from = pending.first, to = pending.second, promotion = pieceType))
    }

    fun cancelPromotion() {
        _uiState.update { it.copy(pendingPromotion = null) }
    }

    fun undoMove() {
        val current = _uiState.value
        if (!current.canUndo) return
        aiJob?.cancel()

        val stepsToPop = if (current.mode == ChessMode.VS_AI && current.history.size >= 2 && current.gameState.turn == PieceColor.WHITE) {
            2
        } else {
            1
        }
        val targetIndex = (current.history.size - stepsToPop).coerceAtLeast(0)
        val restored = current.history[targetIndex]
        _uiState.update {
            it.copy(
                gameState = restored,
                history = current.history.take(targetIndex),
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                pendingPromotion = null,
                isAiThinking = false
            )
        }
    }

    private fun commitMove(move: ChessMove) {
        val current = _uiState.value
        val nextState = ChessEngine.applyMove(current.gameState, move)
        _uiState.update {
            it.copy(
                gameState = nextState,
                history = it.history + current.gameState,
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                pendingPromotion = null
            )
        }

        if (nextState.status.isGameOver) {
            recordMatchResult(nextState.status, current.mode)
        } else if (current.mode == ChessMode.VS_AI && nextState.turn == PieceColor.BLACK) {
            triggerAiMove(nextState, current.aiLevel)
        }
    }

    private fun triggerAiMove(stateForAi: ChessBoardState, level: ChessAiLevel) {
        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            _uiState.update { it.copy(isAiThinking = true) }
            delay(280L)
            val bestMove = withContext(Dispatchers.Default) {
                ChessEngine.chooseBestMove(stateForAi, level)
            }
            if (bestMove != null) {
                val afterAi = ChessEngine.applyMove(stateForAi, bestMove)
                _uiState.update { current ->
                    current.copy(
                        gameState = afterAi,
                        history = current.history + stateForAi,
                        isAiThinking = false
                    )
                }
                if (afterAi.status.isGameOver) {
                    recordMatchResult(afterAi.status, _uiState.value.mode)
                }
            } else {
                _uiState.update { it.copy(isAiThinking = false) }
            }
        }
    }

    private fun recordMatchResult(status: ChessGameStatus, mode: ChessMode) {
        if (recordedCurrentMatch) return
        recordedCurrentMatch = true
        val won = when (mode) {
            ChessMode.VS_AI -> status == ChessGameStatus.CHECKMATE_WHITE_WINS
            ChessMode.TWO_PLAYER ->
                status == ChessGameStatus.CHECKMATE_WHITE_WINS || status == ChessGameStatus.CHECKMATE_BLACK_WINS
        }
        viewModelScope.launch {
            repository.recordChessMatch(won)
        }
    }
}
