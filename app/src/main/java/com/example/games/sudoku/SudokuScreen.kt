package com.example.games.sudoku

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.components.GameTopBar
import com.example.ui.components.NeonActionChip
import com.example.ui.components.NeonArcadeBackground
import com.example.ui.components.NeonResultBanner
import com.example.ui.components.NeonSegmentedControl
import com.example.ui.components.NeonStatPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SudokuScreen(
    onBackToHome: () -> Unit,
    viewModel: SudokuViewModel = viewModel()
) {
    BackHandler(onBack = onBackToHome)
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    NeonArcadeBackground(
        primaryGlow = NeonMagenta,
        secondaryGlow = NeonCyan
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            GameTopBar(
                title = stringResource(R.string.game_sudoku),
                accentColor = NeonMagenta,
                onBackToHome = onBackToHome,
                onRestart = { viewModel.startNewGame(state.difficulty) }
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
                    // Difficulty selector: Easy / Medium / Hard
                    NeonSegmentedControl(
                        options = listOf(
                            SudokuDifficulty.EASY to stringResource(R.string.difficulty_easy),
                            SudokuDifficulty.MEDIUM to stringResource(R.string.difficulty_medium),
                            SudokuDifficulty.HARD to stringResource(R.string.difficulty_hard)
                        ),
                        selected = state.difficulty,
                        accentColor = NeonMagenta,
                        onSelect = viewModel::startNewGame,
                        modifier = Modifier.fillMaxWidth(),
                        testTagPrefix = "sudoku_diff"
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Stats row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeonStatPill(
                            label = "Time",
                            value = formatTimer(state.elapsedSeconds),
                            accentColor = NeonCyan,
                            modifier = Modifier.weight(1f)
                        )
                        NeonStatPill(
                            label = "Mistakes",
                            value = "${state.mistakes}",
                            accentColor = if (state.mistakes == 0) NeonEmerald else NeonCoral,
                            modifier = Modifier.weight(1f)
                        )
                        NeonStatPill(
                            label = "Left",
                            value = "${state.emptyCount}",
                            accentColor = NeonMagenta,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 9x9 Sudoku Board
                    if (state.isGenerating) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(ObsidianSurface)
                                .border(1.5.dp, NeonMagenta.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = NeonMagenta)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Generating ${state.difficulty.label} puzzle...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    } else {
                        SudokuBoardGrid(
                            state = state,
                            onCellClick = viewModel::selectCell
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    AnimatedVisibility(
                        visible = state.isSolved,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        NeonResultBanner(
                            title = "Puzzle Solved!",
                            subtitle = "${state.difficulty.label} cleared in ${formatTimer(state.elapsedSeconds)} · ${state.mistakes} mistakes",
                            accentColor = NeonEmerald,
                            primaryActionLabel = stringResource(R.string.action_new_game),
                            onPrimaryAction = { viewModel.startNewGame(state.difficulty) },
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }

                    // Action tools: Undo, Erase, Notes, Hint
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeonActionChip(
                            icon = Icons.AutoMirrored.Rounded.Undo,
                            label = stringResource(R.string.action_undo),
                            accentColor = NeonCyan,
                            enabled = state.canUndo,
                            onClick = viewModel::undo,
                            modifier = Modifier.weight(1f),
                            testTag = "sudoku_undo_button"
                        )
                        NeonActionChip(
                            icon = Icons.AutoMirrored.Rounded.Backspace,
                            label = stringResource(R.string.action_erase),
                            accentColor = NeonCoral,
                            enabled = !state.isSolved,
                            onClick = viewModel::eraseSelected,
                            modifier = Modifier.weight(1f),
                            testTag = "sudoku_erase_button"
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeonActionChip(
                            icon = Icons.Rounded.EditNote,
                            label = if (state.notesMode) "Notes: ON" else stringResource(R.string.action_notes),
                            accentColor = NeonMagenta,
                            active = state.notesMode,
                            enabled = !state.isSolved,
                            onClick = viewModel::toggleNotesMode,
                            modifier = Modifier.weight(1f),
                            testTag = "sudoku_notes_button"
                        )
                        NeonActionChip(
                            icon = Icons.Rounded.Lightbulb,
                            label = stringResource(R.string.action_hint),
                            accentColor = NeonAmber,
                            enabled = !state.isSolved,
                            onClick = viewModel::useHint,
                            modifier = Modifier.weight(1f),
                            testTag = "sudoku_hint_button"
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 1-9 Touch Number Pad
                    SudokuNumberPad(
                        state = state,
                        onDigitClick = viewModel::inputDigit
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun SudokuBoardGrid(
    state: SudokuUiState,
    onCellClick: (Int) -> Unit
) {
    val selectedIdx = state.selectedIndex
    val selectedRow = selectedIdx?.div(9)
    val selectedCol = selectedIdx?.rem(9)
    val selectedBox = selectedIdx?.let { (it / 9 / 3) * 3 + (it % 9 / 3) }
    val selectedValue = selectedIdx?.let { state.cells[it].value }?.takeIf { it != 0 }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianSurface)
            .border(1.8.dp, NeonMagenta.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            .testTag("sudoku_board")
    ) {
        val cellSizeDp = maxWidth / 9
        val digitFontSize = (cellSizeDp.value * 0.56f).sp
        val noteFontSize = (cellSizeDp.value * 0.24f).sp

        Column(modifier = Modifier.fillMaxSize()) {
            for (row in 0..8) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (col in 0..8) {
                        val idx = row * 9 + col
                        val cell = state.cells[idx]
                        val boxIdx = (row / 3) * 3 + (col / 3)
                        val isSelected = selectedIdx == idx
                        val isPeer = selectedIdx != null && !isSelected &&
                            (row == selectedRow || col == selectedCol || boxIdx == selectedBox)
                        val isSameValue = selectedValue != null && cell.value == selectedValue && !isSelected
                        val isError = state.isErrorCell(idx)

                        val bgColor = when {
                            isSelected -> NeonMagenta.copy(alpha = 0.30f)
                            isError -> NeonCoral.copy(alpha = 0.24f)
                            isSameValue -> NeonCyan.copy(alpha = 0.20f)
                            isPeer -> ObsidianSurfaceElevated.copy(alpha = 0.92f)
                            (row / 3 + col / 3) % 2 == 0 -> ObsidianSurface
                            else -> Color(0xFF0C1222)
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .background(bgColor)
                                .clickable { onCellClick(idx) }
                                .testTag("sudoku_cell_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (cell.value != 0) {
                                Text(
                                    text = "${cell.value}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = if (cell.isFixed) FontWeight.Bold else FontWeight.SemiBold,
                                    fontSize = digitFontSize,
                                    color = when {
                                        isError -> NeonCoral
                                        cell.isFixed -> TextPrimary
                                        else -> NeonCyan
                                    }
                                )
                            } else if (cell.notes.isNotEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(1.5.dp),
                                    verticalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    for (nr in 0..2) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f),
                                            horizontalArrangement = Arrangement.SpaceEvenly,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            for (nc in 0..2) {
                                                val num = nr * 3 + nc + 1
                                                Text(
                                                    text = if (num in cell.notes) "$num" else "",
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = noteFontSize,
                                                    color = TextSecondary,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Crisp 9x9 thin cell grid lines + thick neon 3x3 subgrid dividers
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stepX = size.width / 9f
            val stepY = size.height / 9f
            for (i in 1..8) {
                val isBoxBorder = i % 3 == 0
                val stroke = if (isBoxBorder) 2.2.dp.toPx() else 0.75.dp.toPx()
                val lineColor = if (isBoxBorder) NeonMagenta.copy(alpha = 0.75f) else ObsidianBorder.copy(alpha = 0.7f)
                drawLine(lineColor, Offset(stepX * i, 0f), Offset(stepX * i, size.height), stroke)
                drawLine(lineColor, Offset(0f, stepY * i), Offset(size.width, stepY * i), stroke)
            }
        }
    }
}

@Composable
private fun SudokuNumberPad(
    state: SudokuUiState,
    onDigitClick: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        for (digit in 1..9) {
            val remaining = (9 - state.countOfDigit(digit)).coerceAtLeast(0)
            val isCompleted = remaining == 0 && !state.notesMode
            Column(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 56.dp)
                    .alpha(if (isCompleted) 0.35f else 1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianSurfaceElevated)
                    .border(
                        width = 1.dp,
                        color = if (state.notesMode) NeonMagenta.copy(alpha = 0.65f) else NeonCyan.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable(enabled = !state.isSolved) { onDigitClick(digit) }
                    .padding(vertical = 8.dp)
                    .testTag("sudoku_num_$digit"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "$digit",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = if (state.notesMode) NeonMagenta else TextPrimary
                )
                Text(
                    text = "$remaining",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = if (remaining == 0) TextMuted else NeonCyan
                )
            }
        }
    }
}

private fun formatTimer(totalSeconds: Int): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return "%02d:%02d".format(mins, secs)
}
