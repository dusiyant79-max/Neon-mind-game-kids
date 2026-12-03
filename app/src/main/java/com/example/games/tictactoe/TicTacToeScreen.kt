package com.example.games.tictactoe

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.components.GameTopBar
import com.example.ui.components.NeonActionChip
import com.example.ui.components.NeonArcadeBackground
import com.example.ui.components.NeonResultBanner
import com.example.ui.components.NeonSegmentedControl
import com.example.ui.components.NeonStatPill
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextSecondary

@Composable
fun TicTacToeScreen(
    onBackToHome: () -> Unit,
    onBackToMore: () -> Unit,
    viewModel: TicTacToeViewModel = viewModel()
) {
    BackHandler(onBack = onBackToMore)
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    NeonArcadeBackground(
        primaryGlow = NeonCyan,
        secondaryGlow = NeonCoral
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            GameTopBar(
                title = stringResource(R.string.game_tictactoe),
                accentColor = NeonCoral,
                onBackToHome = onBackToHome,
                onRestart = viewModel::nextRound
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 440.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    NeonSegmentedControl(
                        options = listOf(
                            TttMode.VS_AI to stringResource(R.string.mode_vs_ai),
                            TttMode.TWO_PLAYER to stringResource(R.string.mode_two_player)
                        ),
                        selected = state.mode,
                        accentColor = NeonCoral,
                        onSelect = viewModel::setMode,
                        modifier = Modifier.fillMaxWidth(),
                        testTagPrefix = "ttt_mode"
                    )

                    if (state.mode == TttMode.VS_AI) {
                        Spacer(modifier = Modifier.height(8.dp))
                        NeonSegmentedControl(
                            options = listOf(
                                TttAiDifficulty.CASUAL to "Casual",
                                TttAiDifficulty.UNBEATABLE to "Unbeatable"
                            ),
                            selected = state.aiDifficulty,
                            accentColor = NeonCyan,
                            onSelect = viewModel::setDifficulty,
                            modifier = Modifier.fillMaxWidth(),
                            testTagPrefix = "ttt_ai"
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeonStatPill(
                            label = if (state.mode == TttMode.VS_AI) "You (X)" else "Player X",
                            value = "${state.xScore}",
                            accentColor = NeonCyan,
                            modifier = Modifier.weight(1f)
                        )
                        NeonStatPill(
                            label = "Draws",
                            value = "${state.draws}",
                            accentColor = NeonAmber,
                            modifier = Modifier.weight(1f)
                        )
                        NeonStatPill(
                            label = if (state.mode == TttMode.VS_AI) "AI (O)" else "Player O",
                            value = "${state.oScore}",
                            accentColor = NeonMagenta,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val turnText = when {
                        state.winner == TttMark.X -> if (state.mode == TttMode.VS_AI) "You Win!" else "Player X Wins!"
                        state.winner == TttMark.O -> if (state.mode == TttMode.VS_AI) "AI Wins!" else "Player O Wins!"
                        state.isDraw -> "It's a Draw!"
                        state.isAiThinking -> "AI is thinking..."
                        state.currentTurn == TttMark.X -> if (state.mode == TttMode.VS_AI) "Your Turn (X)" else "Player X's Turn"
                        else -> "Player O's Turn"
                    }
                    val turnColor = when {
                        state.winner == TttMark.X || (!state.isRoundOver && state.currentTurn == TttMark.X) -> NeonCyan
                        state.winner == TttMark.O || (!state.isRoundOver && state.currentTurn == TttMark.O) -> NeonMagenta
                        else -> NeonAmber
                    }

                    Text(
                        text = turnText,
                        style = MaterialTheme.typography.titleMedium,
                        color = turnColor
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // 3x3 Board + Animated Winning Strike Line
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(ObsidianSurface)
                            .border(1.5.dp, ObsidianBorder, RoundedCornerShape(22.dp))
                            .padding(12.dp)
                            .testTag("ttt_board")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            for (row in 0..2) {
                                Row(
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    for (col in 0..2) {
                                        val idx = row * 3 + col
                                        val mark = state.board[idx]
                                        val isWinCell = idx in state.winningLine
                                        TttCell(
                                            mark = mark,
                                            isWinningCell = isWinCell,
                                            onClick = { viewModel.onCellClicked(idx) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxSize()
                                                .testTag("ttt_cell_$idx")
                                        )
                                    }
                                }
                            }
                        }

                        if (state.winningLine.size == 3) {
                            WinningStrikeOverlay(
                                line = state.winningLine,
                                color = if (state.winner == TttMark.X) NeonCyan else NeonMagenta
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    AnimatedVisibility(
                        visible = state.isRoundOver,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        val accent = when (state.winner) {
                            TttMark.X -> NeonCyan
                            TttMark.O -> NeonMagenta
                            null -> NeonAmber
                        }
                        NeonResultBanner(
                            title = turnText,
                            subtitle = "Score · X: ${state.xScore}  Draws: ${state.draws}  O: ${state.oScore}",
                            accentColor = accent,
                            primaryActionLabel = "Next Round",
                            onPrimaryAction = viewModel::nextRound,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NeonActionChip(
                            icon = Icons.Rounded.Refresh,
                            label = "New Round",
                            accentColor = NeonCyan,
                            onClick = viewModel::nextRound,
                            modifier = Modifier.weight(1f),
                            testTag = "ttt_next_round"
                        )
                        NeonActionChip(
                            icon = Icons.Rounded.Refresh,
                            label = "Reset Score",
                            accentColor = NeonCoral,
                            onClick = viewModel::resetAllScores,
                            modifier = Modifier.weight(1f),
                            testTag = "ttt_reset_score"
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun TttCell(
    mark: TttMark?,
    isWinningCell: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = remember(mark) { Animatable(if (mark == null) 0f else 0f) }
    LaunchedEffect(mark) {
        if (mark != null) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
        }
    }

    val accent = when (mark) {
        TttMark.X -> NeonCyan
        TttMark.O -> NeonMagenta
        null -> ObsidianBorder
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (isWinningCell) accent.copy(alpha = 0.22f) else ObsidianSurfaceElevated
            )
            .border(
                width = if (isWinningCell) 2.dp else 1.dp,
                color = if (isWinningCell) accent else ObsidianBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(enabled = mark == null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (mark != null) {
            Canvas(modifier = Modifier.fillMaxSize().padding(22.dp)) {
                val p = progress.value
                val strokeWidth = 8.dp.toPx()
                if (mark == TttMark.X) {
                    val p1 = (p * 2f).coerceIn(0f, 1f)
                    val p2 = ((p - 0.5f) * 2f).coerceIn(0f, 1f)
                    if (p1 > 0f) {
                        drawLine(
                            color = NeonCyan,
                            start = Offset(0f, 0f),
                            end = Offset(size.width * p1, size.height * p1),
                            strokeWidth = strokeWidth,
                            cap = StrokeCap.Round
                        )
                    }
                    if (p2 > 0f) {
                        drawLine(
                            color = NeonCyan,
                            start = Offset(size.width, 0f),
                            end = Offset(size.width * (1f - p2), size.height * p2),
                            strokeWidth = strokeWidth,
                            cap = StrokeCap.Round
                        )
                    }
                } else {
                    drawArc(
                        color = NeonMagenta,
                        startAngle = -90f,
                        sweepAngle = 360f * p,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}

@Composable
private fun WinningStrikeOverlay(
    line: List<Int>,
    color: androidx.compose.ui.graphics.Color
) {
    val progress = remember(line) { Animatable(0f) }
    LaunchedEffect(line) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val startIdx = line.first()
        val endIdx = line.last()
        val startCenter = Offset(
            x = ((startIdx % 3) + 0.5f) * (size.width / 3f),
            y = ((startIdx / 3) + 0.5f) * (size.height / 3f)
        )
        val endCenter = Offset(
            x = ((endIdx % 3) + 0.5f) * (size.width / 3f),
            y = ((endIdx / 3) + 0.5f) * (size.height / 3f)
        )
        val currentEnd = Offset(
            x = startCenter.x + (endCenter.x - startCenter.x) * progress.value,
            y = startCenter.y + (endCenter.y - startCenter.y) * progress.value
        )
        drawLine(
            color = color.copy(alpha = 0.35f),
            start = startCenter,
            end = currentEnd,
            strokeWidth = 18.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = startCenter,
            end = currentEnd,
            strokeWidth = 6.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}
