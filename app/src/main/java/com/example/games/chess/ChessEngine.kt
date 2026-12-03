package com.example.games.chess

import kotlin.math.abs
import kotlin.random.Random

enum class PieceColor {
    WHITE, BLACK;
    fun opposite(): PieceColor = if (this == WHITE) BLACK else WHITE
}

enum class PieceType(val value: Int, val symbol: String) {
    PAWN(100, "♟"),
    KNIGHT(320, "♞"),
    BISHOP(330, "♝"),
    ROOK(500, "♜"),
    QUEEN(900, "♛"),
    KING(20000, "♚")
}

data class ChessPiece(
    val type: PieceType,
    val color: PieceColor
)

data class CastlingRights(
    val whiteKingSide: Boolean = true,
    val whiteQueenSide: Boolean = true,
    val blackKingSide: Boolean = true,
    val blackQueenSide: Boolean = true
)

data class ChessMove(
    val from: Int,
    val to: Int,
    val promotion: PieceType? = null,
    val isEnPassant: Boolean = false,
    val isCastleKingSide: Boolean = false,
    val isCastleQueenSide: Boolean = false
)

enum class ChessGameStatus {
    IN_PROGRESS,
    CHECK,
    CHECKMATE_WHITE_WINS,
    CHECKMATE_BLACK_WINS,
    STALEMATE,
    DRAW_INSUFFICIENT,
    DRAW_FIFTY_MOVE;

    val isGameOver: Boolean
        get() = this != IN_PROGRESS && this != CHECK
}

enum class ChessMode { VS_AI, TWO_PLAYER }
enum class ChessAiLevel { CASUAL, TACTICAL }

data class ChessBoardState(
    val board: List<ChessPiece?>,
    val turn: PieceColor = PieceColor.WHITE,
    val castlingRights: CastlingRights = CastlingRights(),
    val enPassantTarget: Int? = null,
    val lastMove: ChessMove? = null,
    val capturedByWhite: List<PieceType> = emptyList(),
    val capturedByBlack: List<PieceType> = emptyList(),
    val halfMoveClock: Int = 0,
    val moveCount: Int = 0,
    val status: ChessGameStatus = ChessGameStatus.IN_PROGRESS
)

object ChessEngine {

    fun initialState(): ChessBoardState {
        val board = MutableList<ChessPiece?>(64) { null }
        val backRank = listOf(
            PieceType.ROOK, PieceType.KNIGHT, PieceType.BISHOP, PieceType.QUEEN,
            PieceType.KING, PieceType.BISHOP, PieceType.KNIGHT, PieceType.ROOK
        )
        for (col in 0..7) {
            board[col] = ChessPiece(backRank[col], PieceColor.BLACK)
            board[8 + col] = ChessPiece(PieceType.PAWN, PieceColor.BLACK)
            board[48 + col] = ChessPiece(PieceType.PAWN, PieceColor.WHITE)
            board[56 + col] = ChessPiece(backRank[col], PieceColor.WHITE)
        }
        return ChessBoardState(board = board)
    }

    fun rowOf(sq: Int): Int = sq / 8
    fun colOf(sq: Int): Int = sq % 8
    fun sqOf(row: Int, col: Int): Int = row * 8 + col
    fun inBounds(row: Int, col: Int): Boolean = row in 0..7 && col in 0..7

    fun legalMovesForSquare(state: ChessBoardState, from: Int): List<ChessMove> {
        val piece = state.board[from] ?: return emptyList()
        if (piece.color != state.turn) return emptyList()
        return generatePseudoMovesForSquare(state, from, piece).filter { move ->
            val next = applyMoveUnchecked(state, move)
            !isKingInCheck(next.board, piece.color)
        }
    }

    fun allLegalMoves(state: ChessBoardState): List<ChessMove> {
        val result = mutableListOf<ChessMove>()
        for (sq in 0..63) {
            val p = state.board[sq]
            if (p != null && p.color == state.turn) {
                result.addAll(legalMovesForSquare(state, sq))
            }
        }
        return result
    }

    fun applyMove(state: ChessBoardState, move: ChessMove): ChessBoardState {
        val next = applyMoveUnchecked(state, move)
        val opponent = next.turn
        val oppMoves = allLegalMoves(next)
        val oppInCheck = isKingInCheck(next.board, opponent)

        val status = when {
            oppMoves.isEmpty() && oppInCheck ->
                if (opponent == PieceColor.BLACK) ChessGameStatus.CHECKMATE_WHITE_WINS
                else ChessGameStatus.CHECKMATE_BLACK_WINS
            oppMoves.isEmpty() -> ChessGameStatus.STALEMATE
            isInsufficientMaterial(next.board) -> ChessGameStatus.DRAW_INSUFFICIENT
            next.halfMoveClock >= 100 -> ChessGameStatus.DRAW_FIFTY_MOVE
            oppInCheck -> ChessGameStatus.CHECK
            else -> ChessGameStatus.IN_PROGRESS
        }
        return next.copy(status = status)
    }

    fun findKingSquare(board: List<ChessPiece?>, color: PieceColor): Int {
        for (i in 0..63) {
            val p = board[i]
            if (p != null && p.color == color && p.type == PieceType.KING) return i
        }
        return -1
    }

    fun isKingInCheck(board: List<ChessPiece?>, color: PieceColor): Boolean {
        val kingSq = findKingSquare(board, color)
        if (kingSq == -1) return false
        return isSquareAttacked(board, kingSq, color.opposite())
    }

    private fun isSquareAttacked(board: List<ChessPiece?>, target: Int, byColor: PieceColor): Boolean {
        val r = rowOf(target)
        val c = colOf(target)

        // Pawn attacks
        val pawnSourceRow = if (byColor == PieceColor.WHITE) r + 1 else r - 1
        if (pawnSourceRow in 0..7) {
            for (dc in listOf(-1, 1)) {
                val pc = c + dc
                if (pc in 0..7) {
                    val p = board[sqOf(pawnSourceRow, pc)]
                    if (p != null && p.color == byColor && p.type == PieceType.PAWN) return true
                }
            }
        }

        // Knight attacks
        val knightOffsets = arrayOf(
            -2 to -1, -2 to 1, -1 to -2, -1 to 2,
            1 to -2, 1 to 2, 2 to -1, 2 to 1
        )
        for ((dr, dc) in knightOffsets) {
            val nr = r + dr
            val nc = c + dc
            if (inBounds(nr, nc)) {
                val p = board[sqOf(nr, nc)]
                if (p != null && p.color == byColor && p.type == PieceType.KNIGHT) return true
            }
        }

        // King attacks
        for (dr in -1..1) {
            for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val nr = r + dr
                val nc = c + dc
                if (inBounds(nr, nc)) {
                    val p = board[sqOf(nr, nc)]
                    if (p != null && p.color == byColor && p.type == PieceType.KING) return true
                }
            }
        }

        // Rook / Queen orthogonal rays
        val orthoDirs = arrayOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
        for ((dr, dc) in orthoDirs) {
            var nr = r + dr
            var nc = c + dc
            while (inBounds(nr, nc)) {
                val p = board[sqOf(nr, nc)]
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                nr += dr
                nc += dc
            }
        }

        // Bishop / Queen diagonal rays
        val diagDirs = arrayOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
        for ((dr, dc) in diagDirs) {
            var nr = r + dr
            var nc = c + dc
            while (inBounds(nr, nc)) {
                val p = board[sqOf(nr, nc)]
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                nr += dr
                nc += dc
            }
        }

        return false
    }

    private fun generatePseudoMovesForSquare(
        state: ChessBoardState,
        from: Int,
        piece: ChessPiece
    ): List<ChessMove> {
        val moves = mutableListOf<ChessMove>()
        val r = rowOf(from)
        val c = colOf(from)
        val board = state.board

        when (piece.type) {
            PieceType.PAWN -> {
                val dir = if (piece.color == PieceColor.WHITE) -1 else 1
                val startRow = if (piece.color == PieceColor.WHITE) 6 else 1
                val promoRow = if (piece.color == PieceColor.WHITE) 0 else 7

                val oneRow = r + dir
                if (oneRow in 0..7 && board[sqOf(oneRow, c)] == null) {
                    if (oneRow == promoRow) {
                        moves.add(ChessMove(from, sqOf(oneRow, c), promotion = PieceType.QUEEN))
                    } else {
                        moves.add(ChessMove(from, sqOf(oneRow, c)))
                        val twoRow = r + dir * 2
                        if (r == startRow && board[sqOf(twoRow, c)] == null) {
                            moves.add(ChessMove(from, sqOf(twoRow, c)))
                        }
                    }
                }

                for (dc in listOf(-1, 1)) {
                    val nc = c + dc
                    if (oneRow in 0..7 && nc in 0..7) {
                        val targetSq = sqOf(oneRow, nc)
                        val targetPiece = board[targetSq]
                        if (targetPiece != null && targetPiece.color != piece.color) {
                            if (oneRow == promoRow) {
                                moves.add(ChessMove(from, targetSq, promotion = PieceType.QUEEN))
                            } else {
                                moves.add(ChessMove(from, targetSq))
                            }
                        } else if (state.enPassantTarget == targetSq) {
                            moves.add(ChessMove(from, targetSq, isEnPassant = true))
                        }
                    }
                }
            }

            PieceType.KNIGHT -> {
                val offsets = arrayOf(
                    -2 to -1, -2 to 1, -1 to -2, -1 to 2,
                    1 to -2, 1 to 2, 2 to -1, 2 to 1
                )
                for ((dr, dc) in offsets) {
                    val nr = r + dr
                    val nc = c + dc
                    if (inBounds(nr, nc)) {
                        val target = board[sqOf(nr, nc)]
                        if (target == null || target.color != piece.color) {
                            moves.add(ChessMove(from, sqOf(nr, nc)))
                        }
                    }
                }
            }

            PieceType.BISHOP -> addSlidingMoves(board, from, r, c, piece.color, arrayOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1), moves)
            PieceType.ROOK -> addSlidingMoves(board, from, r, c, piece.color, arrayOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1), moves)
            PieceType.QUEEN -> addSlidingMoves(
                board, from, r, c, piece.color,
                arrayOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1, -1 to 0, 1 to 0, 0 to -1, 0 to 1),
                moves
            )

            PieceType.KING -> {
                for (dr in -1..1) {
                    for (dc in -1..1) {
                        if (dr == 0 && dc == 0) continue
                        val nr = r + dr
                        val nc = c + dc
                        if (inBounds(nr, nc)) {
                            val target = board[sqOf(nr, nc)]
                            if (target == null || target.color != piece.color) {
                                moves.add(ChessMove(from, sqOf(nr, nc)))
                            }
                        }
                    }
                }
                // Castling
                val opp = piece.color.opposite()
                if (piece.color == PieceColor.WHITE && from == 60 && !isSquareAttacked(board, 60, opp)) {
                    if (state.castlingRights.whiteKingSide &&
                        board[61] == null && board[62] == null &&
                        board[63]?.type == PieceType.ROOK && board[63]?.color == PieceColor.WHITE &&
                        !isSquareAttacked(board, 61, opp) && !isSquareAttacked(board, 62, opp)
                    ) {
                        moves.add(ChessMove(60, 62, isCastleKingSide = true))
                    }
                    if (state.castlingRights.whiteQueenSide &&
                        board[59] == null && board[58] == null && board[57] == null &&
                        board[56]?.type == PieceType.ROOK && board[56]?.color == PieceColor.WHITE &&
                        !isSquareAttacked(board, 59, opp) && !isSquareAttacked(board, 58, opp)
                    ) {
                        moves.add(ChessMove(60, 58, isCastleQueenSide = true))
                    }
                } else if (piece.color == PieceColor.BLACK && from == 4 && !isSquareAttacked(board, 4, opp)) {
                    if (state.castlingRights.blackKingSide &&
                        board[5] == null && board[6] == null &&
                        board[7]?.type == PieceType.ROOK && board[7]?.color == PieceColor.BLACK &&
                        !isSquareAttacked(board, 5, opp) && !isSquareAttacked(board, 6, opp)
                    ) {
                        moves.add(ChessMove(4, 6, isCastleKingSide = true))
                    }
                    if (state.castlingRights.blackQueenSide &&
                        board[3] == null && board[2] == null && board[1] == null &&
                        board[0]?.type == PieceType.ROOK && board[0]?.color == PieceColor.BLACK &&
                        !isSquareAttacked(board, 3, opp) && !isSquareAttacked(board, 2, opp)
                    ) {
                        moves.add(ChessMove(4, 2, isCastleQueenSide = true))
                    }
                }
            }
        }
        return moves
    }

    private fun addSlidingMoves(
        board: List<ChessPiece?>,
        from: Int,
        r: Int,
        c: Int,
        color: PieceColor,
        dirs: Array<Pair<Int, Int>>,
        out: MutableList<ChessMove>
    ) {
        for ((dr, dc) in dirs) {
            var nr = r + dr
            var nc = c + dc
            while (inBounds(nr, nc)) {
                val targetSq = sqOf(nr, nc)
                val target = board[targetSq]
                if (target == null) {
                    out.add(ChessMove(from, targetSq))
                } else {
                    if (target.color != color) out.add(ChessMove(from, targetSq))
                    break
                }
                nr += dr
                nc += dc
            }
        }
    }

    private fun applyMoveUnchecked(state: ChessBoardState, move: ChessMove): ChessBoardState {
        val nextBoard = state.board.toMutableList()
        val moving = nextBoard[move.from] ?: return state
        var capturedPiece = nextBoard[move.to]

        nextBoard[move.from] = null
        nextBoard[move.to] = if (move.promotion != null) {
            ChessPiece(move.promotion, moving.color)
        } else {
            moving
        }

        if (move.isEnPassant) {
            val capturedSq = if (moving.color == PieceColor.WHITE) move.to + 8 else move.to - 8
            capturedPiece = nextBoard[capturedSq]
            nextBoard[capturedSq] = null
        }

        if (move.isCastleKingSide) {
            if (moving.color == PieceColor.WHITE) {
                nextBoard[61] = nextBoard[63]
                nextBoard[63] = null
            } else {
                nextBoard[5] = nextBoard[7]
                nextBoard[7] = null
            }
        } else if (move.isCastleQueenSide) {
            if (moving.color == PieceColor.WHITE) {
                nextBoard[59] = nextBoard[56]
                nextBoard[56] = null
            } else {
                nextBoard[3] = nextBoard[0]
                nextBoard[0] = null
            }
        }

        // Update castling rights
        var rights = state.castlingRights
        if (moving.type == PieceType.KING) {
            rights = if (moving.color == PieceColor.WHITE) {
                rights.copy(whiteKingSide = false, whiteQueenSide = false)
            } else {
                rights.copy(blackKingSide = false, blackQueenSide = false)
            }
        }
        if (move.from == 63 || move.to == 63) rights = rights.copy(whiteKingSide = false)
        if (move.from == 56 || move.to == 56) rights = rights.copy(whiteQueenSide = false)
        if (move.from == 7 || move.to == 7) rights = rights.copy(blackKingSide = false)
        if (move.from == 0 || move.to == 0) rights = rights.copy(blackQueenSide = false)

        val newEnPassant = if (moving.type == PieceType.PAWN && abs(rowOf(move.to) - rowOf(move.from)) == 2) {
            (move.from + move.to) / 2
        } else {
            null
        }

        val capByWhite = if (moving.color == PieceColor.WHITE && capturedPiece != null) {
            (state.capturedByWhite + capturedPiece.type).sortedByDescending { it.value }
        } else state.capturedByWhite

        val capByBlack = if (moving.color == PieceColor.BLACK && capturedPiece != null) {
            (state.capturedByBlack + capturedPiece.type).sortedByDescending { it.value }
        } else state.capturedByBlack

        val nextClock = if (moving.type == PieceType.PAWN || capturedPiece != null) 0 else state.halfMoveClock + 1

        return state.copy(
            board = nextBoard,
            turn = state.turn.opposite(),
            castlingRights = rights,
            enPassantTarget = newEnPassant,
            lastMove = move,
            capturedByWhite = capByWhite,
            capturedByBlack = capByBlack,
            halfMoveClock = nextClock,
            moveCount = state.moveCount + 1
        )
    }

    private fun isInsufficientMaterial(board: List<ChessPiece?>): Boolean {
        val nonKings = board.filterNotNull().filter { it.type != PieceType.KING }
        if (nonKings.isEmpty()) return true
        if (nonKings.size == 1 && (nonKings[0].type == PieceType.KNIGHT || nonKings[0].type == PieceType.BISHOP)) {
            return true
        }
        return false
    }

    // --- Tactical Alpha-Beta AI ---

    private val pawnPst = intArrayOf(
        0, 0, 0, 0, 0, 0, 0, 0,
        50, 50, 50, 50, 50, 50, 50, 50,
        10, 10, 20, 30, 30, 20, 10, 10,
        5, 5, 10, 27, 27, 10, 5, 5,
        0, 0, 0, 24, 24, 0, 0, 0,
        5, -5, -10, 0, 0, -10, -5, 5,
        5, 10, 10, -20, -20, 10, 10, 5,
        0, 0, 0, 0, 0, 0, 0, 0
    )

    private val knightPst = intArrayOf(
        -50, -40, -30, -30, -30, -30, -40, -50,
        -40, -20, 0, 0, 0, 0, -20, -40,
        -30, 0, 10, 15, 15, 10, 0, -30,
        -30, 5, 15, 20, 20, 15, 5, -30,
        -30, 0, 15, 20, 20, 15, 0, -30,
        -30, 5, 10, 15, 15, 10, 5, -30,
        -40, -20, 0, 5, 5, 0, -20, -40,
        -50, -40, -30, -30, -30, -30, -40, -50
    )

    private val bishopPst = intArrayOf(
        -20, -10, -10, -10, -10, -10, -10, -20,
        -10, 0, 0, 0, 0, 0, 0, -10,
        -10, 0, 5, 10, 10, 5, 0, -10,
        -10, 5, 5, 10, 10, 5, 5, -10,
        -10, 0, 10, 10, 10, 10, 0, -10,
        -10, 10, 10, 10, 10, 10, 10, -10,
        -10, 5, 0, 0, 0, 0, 5, -10,
        -20, -10, -10, -10, -10, -10, -10, -20
    )

    private val centerControlPst = intArrayOf(
        -10, -5, 0, 0, 0, 0, -5, -10,
        -5, 0, 5, 5, 5, 5, 0, -5,
        0, 5, 10, 10, 10, 10, 5, 0,
        0, 5, 10, 15, 15, 10, 5, 0,
        0, 5, 10, 15, 15, 10, 5, 0,
        0, 5, 10, 10, 10, 10, 5, 0,
        -5, 0, 5, 5, 5, 5, 0, -5,
        -10, -5, 0, 0, 0, 0, -5, -10
    )

    fun chooseBestMove(state: ChessBoardState, level: ChessAiLevel): ChessMove? {
        val legal = orderMoves(state, allLegalMoves(state))
        if (legal.isEmpty()) return null

        val depth = if (level == ChessAiLevel.TACTICAL) 3 else 2
        val maximizingWhite = state.turn == PieceColor.WHITE
        var bestScore = if (maximizingWhite) Int.MIN_VALUE / 2 else Int.MAX_VALUE / 2
        val bestMoves = mutableListOf<ChessMove>()
        var alpha = Int.MIN_VALUE / 2
        var beta = Int.MAX_VALUE / 2

        for (move in legal) {
            val next = applyMoveUnchecked(state, move)
            val jitter = if (level == ChessAiLevel.CASUAL) Random.nextInt(-25, 26) else Random.nextInt(-4, 5)
            val score = minimax(next, depth - 1, alpha, beta, !maximizingWhite) + jitter
            if (maximizingWhite) {
                if (score > bestScore) {
                    bestScore = score
                    bestMoves.clear()
                    bestMoves.add(move)
                } else if (score == bestScore) {
                    bestMoves.add(move)
                }
                if (score > alpha) alpha = score
            } else {
                if (score < bestScore) {
                    bestScore = score
                    bestMoves.clear()
                    bestMoves.add(move)
                } else if (score == bestScore) {
                    bestMoves.add(move)
                }
                if (score < beta) beta = score
            }
        }
        return bestMoves.randomOrNull() ?: legal.first()
    }

    private fun orderMoves(state: ChessBoardState, moves: List<ChessMove>): List<ChessMove> {
        return moves.sortedByDescending { move ->
            val victim = state.board[move.to]?.type?.value ?: 0
            val attacker = state.board[move.from]?.type?.value ?: 0
            val promo = if (move.promotion != null) 800 else 0
            (victim * 10 - attacker) + promo
        }
    }

    private fun minimax(
        state: ChessBoardState,
        depth: Int,
        alphaInit: Int,
        betaInit: Int,
        maximizingWhite: Boolean
    ): Int {
        if (depth == 0) return evaluateBoard(state.board)

        val moves = orderMoves(state, allLegalMoves(state))
        if (moves.isEmpty()) {
            return if (isKingInCheck(state.board, state.turn)) {
                if (state.turn == PieceColor.WHITE) -100000 - depth else 100000 + depth
            } else {
                0
            }
        }

        var alpha = alphaInit
        var beta = betaInit

        if (maximizingWhite) {
            var maxEval = Int.MIN_VALUE / 2
            for (move in moves) {
                val eval = minimax(applyMoveUnchecked(state, move), depth - 1, alpha, beta, false)
                if (eval > maxEval) maxEval = eval
                if (eval > alpha) alpha = eval
                if (beta <= alpha) break
            }
            return maxEval
        } else {
            var minEval = Int.MAX_VALUE / 2
            for (move in moves) {
                val eval = minimax(applyMoveUnchecked(state, move), depth - 1, alpha, beta, true)
                if (eval < minEval) minEval = eval
                if (eval < beta) beta = eval
                if (beta <= alpha) break
            }
            return minEval
        }
    }

    private fun evaluateBoard(board: List<ChessPiece?>): Int {
        var score = 0
        for (sq in 0..63) {
            val p = board[sq] ?: continue
            val pstSq = if (p.color == PieceColor.WHITE) sq else (7 - rowOf(sq)) * 8 + colOf(sq)
            val positional = when (p.type) {
                PieceType.PAWN -> pawnPst[pstSq]
                PieceType.KNIGHT -> knightPst[pstSq]
                PieceType.BISHOP -> bishopPst[pstSq]
                PieceType.QUEEN, PieceType.ROOK -> centerControlPst[pstSq] / 2
                PieceType.KING -> 0
            }
            val total = p.type.value + positional
            score += if (p.color == PieceColor.WHITE) total else -total
        }
        return score
    }
}
