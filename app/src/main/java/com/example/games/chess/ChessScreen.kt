package com.example.games.chess

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.components.GameTopBar
import com.example.ui.components.NeonActionChip
import com.example.ui.components.NeonArcadeBackground
import com.example.ui.components.NeonResultBanner
import com.example.ui.components.NeonSegmentedControl
import com.example.ui.theme.ChessBlackPiece
import com.example.ui.theme.ChessCheckSquare
import com.example.ui.theme.ChessDarkSquare
import com.example.ui.theme.ChessLastMoveSquare
import com.example.ui.theme.ChessLightSquare
import com.example.ui.theme.ChessSelectedSquare
import com.example.ui.theme.ChessWhitePiece
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ChessScreen(
    onBackToHome: () -> Unit,
    viewModel: ChessViewModel = viewModel()
) {
    BackHandler(onBack = onBackToHome)
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    NeonArcadeBackground(
        primaryGlow = NeonCyan,
        secondaryGlow = NeonMagenta
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            GameTopBar(
                title = stringResource(R.string.game_chess),
                accentColor = NeonCyan,
                onBackToHome = onBackToHome,
                onRestart = viewModel::newGame
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Mode selector: vs AI / 2-Player
                    NeonSegmentedControl(
                        options = listOf(
                            ChessMode.VS_AI to stringResource(R.string.mode_vs_ai),
                            ChessMode.TWO_PLAYER to stringResource(R.string.mode_two_player)
                        ),
                        selected = state.mode,
                        accentColor = NeonCyan,
                        onSelect = viewModel::setMode,
                        modifier = Modifier.fillMaxWidth(),
                        testTagPrefix = "chess_mode"
                    )

                    if (state.mode == ChessMode.VS_AI) {
                        Spacer(modifier = Modifier.height(8.dp))
                        NeonSegmentedControl(
                            options = listOf(
                                ChessAiLevel.CASUAL to "Casual AI",
                                ChessAiLevel.TACTICAL to "Tactical AI"
                            ),
                            selected = state.aiLevel,
                            accentColor = NeonMagenta,
                            onSelect = viewModel::setAiLevel,
                            modifier = Modifier.fillMaxWidth(),
                            testTagPrefix = "chess_ai"
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Top Player Bar (Black / AI)
                    PlayerStatusStrip(
                        label = if (state.mode == ChessMode.VS_AI) "Neon AI (Magenta)" else "Player 2 (Magenta)",
                        pieceAccent = ChessBlackPiece,
                        isActiveTurn = state.gameState.turn == PieceColor.BLACK && !state.gameState.status.isGameOver,
                        isThinking = state.isAiThinking,
                        capturedPieces = state.gameState.capturedByBlack
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // 8x8 Chess Board
                    ChessBoardGrid(
                        state = state,
                        onSquareClick = viewModel::onSquareClicked
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Bottom Player Bar (White / Player 1)
                    PlayerStatusStrip(
                        label = if (state.mode == ChessMode.VS_AI) "You (Cyan)" else "Player 1 (Cyan)",
                        pieceAccent = ChessWhitePiece,
                        isActiveTurn = state.gameState.turn == PieceColor.WHITE && !state.gameState.status.isGameOver,
                        isThinking = false,
                        capturedPieces = state.gameState.capturedByWhite
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Status & Game Over Banner or Turn Chip
                    AnimatedVisibility(
                        visible = state.gameState.status.isGameOver,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        val (title, subtitle, accent) = when (state.gameState.status) {
                            ChessGameStatus.CHECKMATE_WHITE_WINS -> Triple(
                                if (state.mode == ChessMode.VS_AI) "Checkmate — You Win!" else "Checkmate — Cyan Wins!",
                                "Completed in ${(state.gameState.moveCount + 1) / 2} moves",
                                NeonCyan
                            )
                            ChessGameStatus.CHECKMATE_BLACK_WINS -> Triple(
                                if (state.mode == ChessMode.VS_AI) "Checkmate — AI Wins" else "Checkmate — Magenta Wins!",
                                "Completed in ${(state.gameState.moveCount + 1) / 2} moves",
                                NeonMagenta
                            )
                            ChessGameStatus.STALEMATE -> Triple("Stalemate", "No legal moves remaining — Draw", NeonCoral)
                            ChessGameStatus.DRAW_INSUFFICIENT -> Triple("Draw", "Insufficient checkmating material", NeonCoral)
                            else -> Triple("Draw", "50-move rule reached", NeonCoral)
                        }
                        NeonResultBanner(
                            title = title,
                            subtitle = subtitle,
                            accentColor = accent,
                            primaryActionLabel = stringResource(R.string.action_new_game),
                            onPrimaryAction = viewModel::newGame,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }

                    if (!state.gameState.status.isGameOver && state.gameState.status == ChessGameStatus.CHECK) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NeonCoral.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, NeonCoral),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                        ) {
                            Text(
                                text = if (state.gameState.turn == PieceColor.WHITE) "CHECK! Cyan King is under attack"
                                else "CHECK! Magenta King is under attack",
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonCoral,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }

                    // Bottom Action Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NeonActionChip(
                            icon = Icons.AutoMirrored.Rounded.Undo,
                            label = stringResource(R.string.action_undo),
                            accentColor = NeonCyan,
                            enabled = state.canUndo,
                            onClick = viewModel::undoMove,
                            modifier = Modifier.weight(1f),
                            testTag = "chess_undo_button"
                        )
                        NeonActionChip(
                            icon = Icons.Rounded.Refresh,
                            label = stringResource(R.string.action_new_game),
                            accentColor = NeonMagenta,
                            onClick = viewModel::newGame,
                            modifier = Modifier.weight(1f),
                            testTag = "chess_new_game_button"
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (state.pendingPromotion != null) {
        PromotionPickerDialog(
            color = state.gameState.turn,
            onSelect = viewModel::selectPromotion,
            onDismiss = viewModel::cancelPromotion
        )
    }
}

@Composable
private fun PlayerStatusStrip(
    label: String,
    pieceAccent: Color,
    isActiveTurn: Boolean,
    isThinking: Boolean,
    capturedPieces: List<PieceType>
) {
    val borderColor = if (isActiveTurn) pieceAccent.copy(alpha = 0.85f) else ObsidianBorder
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianSurface.copy(alpha = 0.92f))
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (isActiveTurn) pieceAccent else TextMuted)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = if (isActiveTurn) TextPrimary else TextSecondary
            )
            if (isThinking) {
                Spacer(modifier = Modifier.width(10.dp))
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = pieceAccent
                )
            }
        }

        if (capturedPieces.isNotEmpty()) {
            Text(
                text = capturedPieces.take(10).joinToString("") { it.symbol },
                fontSize = 15.sp,
                color = pieceAccent.copy(alpha = 0.9f),
                maxLines = 1
            )
        } else if (isActiveTurn) {
            Text(
                text = "TURN",
                style = MaterialTheme.typography.labelSmall,
                color = pieceAccent
            )
        }
    }
}

@Composable
private fun ChessBoardGrid(
    state: ChessUiState,
    onSquareClick: (Int) -> Unit
) {
    val legalTargets = state.legalMovesForSelected.associateBy { it.to }
    val lastMove = state.gameState.lastMove
    val checkedKing = state.checkedKingSquare

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .border(1.5.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .background(ChessDarkSquare)
            .testTag("chess_board")
    ) {
        val squareSize = maxWidth / 8
        val pieceFontSize = (squareSize.value * 0.66f).sp

        Column(modifier = Modifier.fillMaxSize()) {
            for (row in 0..7) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (col in 0..7) {
                        val sq = row * 8 + col
                        val piece = state.gameState.board[sq]
                        val isLight = (row + col) % 2 == 0
                        val isSelected = state.selectedSquare == sq
                        val isLastMove = lastMove != null && (lastMove.from == sq || lastMove.to == sq)
                        val isChecked = checkedKing == sq
                        val isLegalTarget = legalTargets.containsKey(sq)

                        val bgColor = when {
                            isChecked -> ChessCheckSquare
                            isSelected -> ChessSelectedSquare
                            isLastMove -> ChessLastMoveSquare
                            isLight -> ChessLightSquare
                            else -> ChessDarkSquare
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .background(bgColor)
                                .clickable { onSquareClick(sq) }
                                .testTag("chess_sq_$sq"),
                            contentAlignment = Alignment.Center
                        ) {
                            // Coordinates on outer edges
                            if (col == 0) {
                                Text(
                                    text = "${8 - row}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.sp,
                                    color = TextMuted.copy(alpha = 0.7f),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(2.dp)
                                )
                            }
                            if (row == 7) {
                                Text(
                                    text = "${'a' + col}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.sp,
                                    color = TextMuted.copy(alpha = 0.7f),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(2.dp)
                                )
                            }

                            // Legal move indicator
                            if (isLegalTarget) {
                                if (piece == null) {
                                    Box(
                                        modifier = Modifier
                                            .size(squareSize * 0.28f)
                                            .clip(CircleShape)
                                            .background(NeonCyan.copy(alpha = 0.65f))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(3.dp)
                                            .border(2.5.dp, NeonCoral.copy(alpha = 0.9f), CircleShape)
                                    )
                                }
                            }

                            // Piece glyph with strong neon readability contrast
                            if (piece != null) {
                                val isWhite = piece.color == PieceColor.WHITE
                                Text(
                                    text = piece.type.symbol,
                                    style = TextStyle(
                                        fontSize = pieceFontSize,
                                        color = if (isWhite) ChessWhitePiece else ChessBlackPiece,
                                        shadow = Shadow(
                                            color = if (isWhite) NeonCyan.copy(alpha = 0.7f) else Color.Black.copy(alpha = 0.9f),
                                            offset = Offset(0f, 1.5f),
                                            blurRadius = if (isWhite) 8f else 6f
                                        )
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PromotionPickerDialog(
    color: PieceColor,
    onSelect: (PieceType) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)
    val pieceColor = if (color == PieceColor.WHITE) ChessWhitePiece else ChessBlackPiece
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ObsidianSurfaceElevated,
            border = BorderStroke(1.5.dp, NeonCyan.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Promote Pawn",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    options.forEach { type ->
                        Surface(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelect(type) }
                                .testTag("promote_${type.name.lowercase()}"),
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianSurface,
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = type.symbol,
                                    fontSize = 32.sp,
                                    color = pieceColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
