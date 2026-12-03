package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Grid4x4
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.ScoreboardStats
import com.example.ui.components.NeonArcadeBackground
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ScoreboardScreen(
    onNavigateHome: () -> Unit,
    viewModel: ScoreboardViewModel = viewModel()
) {
    BackHandler(onBack = onNavigateHome)
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    var showResetDialog by remember { mutableStateOf(false) }

    NeonArcadeBackground(
        primaryGlow = NeonAmber,
        secondaryGlow = NeonCyan
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(NeonAmber.copy(alpha = 0.16f))
                            .border(1.dp, NeonAmber.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = NeonAmber,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "PERFORMANCE & STREAKS",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonAmber,
                            letterSpacing = 1.4.sp
                        )
                        Text(
                            text = stringResource(R.string.scoreboard_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextPrimary
                        )
                    }
                }

                // 1. TOP HIGHLIGHT CARD: 'Your Daily Streak' + Total Games Played
                DailyStreakHighlightCard(
                    stats = stats,
                    modifier = Modifier.testTag("daily_streak_card")
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = stringResource(R.string.scoreboard_breakdown_header),
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan,
                    letterSpacing = 1.5.sp
                )

                // 2. GAME-WISE SCORE BREAKDOWN
                // Chess Card
                GameBreakdownGlassCard(
                    title = stringResource(R.string.game_chess),
                    subtitle = "Strategy & Tactics",
                    accentColor = NeonCyan,
                    iconContent = {
                        Text(
                            text = "♞",
                            fontSize = 26.sp,
                            color = NeonCyan
                        )
                    },
                    metrics = listOf(
                        MetricItem("Matches Won", "${stats.chessMatchesWon}", NeonCyan),
                        MetricItem("Played", "${stats.chessMatchesPlayed}", TextPrimary),
                        MetricItem("Win Rate", "${stats.chessWinPercentage}%", NeonEmerald)
                    ),
                    modifier = Modifier.testTag("scoreboard_chess_card")
                )

                // Sudoku Card
                GameBreakdownGlassCard(
                    title = stringResource(R.string.game_sudoku),
                    subtitle = "9×9 Logic Grid",
                    accentColor = NeonMagenta,
                    iconVector = Icons.Rounded.GridOn,
                    metrics = listOf(
                        MetricItem("Solved", "${stats.sudokuPuzzlesSolved}", NeonMagenta),
                        MetricItem("Best Time", stats.sudokuBestTimeFormatted, NeonCyan),
                        MetricItem("Top Diff", stats.sudokuHighestDifficultyLabel, NeonAmber)
                    ),
                    modifier = Modifier.testTag("scoreboard_sudoku_card")
                )

                // 2048 Card
                GameBreakdownGlassCard(
                    title = stringResource(R.string.game_2048),
                    subtitle = "Tile Merge Puzzle",
                    accentColor = NeonAmber,
                    iconVector = Icons.Rounded.Grid4x4,
                    metrics = listOf(
                        MetricItem("High Score", "${stats.game2048HighScore}", NeonGold),
                        MetricItem("Total Wins", "${stats.game2048Wins}", NeonEmerald)
                    ),
                    modifier = Modifier.testTag("scoreboard_2048_card")
                )

                // Memory Match Card
                GameBreakdownGlassCard(
                    title = stringResource(R.string.game_memory),
                    subtitle = "Neon Pair Recall",
                    accentColor = NeonEmerald,
                    iconVector = Icons.Rounded.Extension,
                    metrics = listOf(
                        MetricItem("Games Won", "${stats.memoryGamesWon}", NeonEmerald),
                        MetricItem("Best Moves", stats.memoryBestMoves?.toString() ?: "—", NeonCyan)
                    ),
                    modifier = Modifier.testTag("scoreboard_memory_card")
                )

                // Tic-Tac-Toe Card (bonus consistency with More Mind Games)
                val tttWinPct = if (stats.tttPlayed == 0) 0 else ((stats.tttWins * 100.0) / stats.tttPlayed).toInt()
                GameBreakdownGlassCard(
                    title = stringResource(R.string.game_tictactoe),
                    subtitle = "3×3 Quick Duel",
                    accentColor = NeonCoral,
                    iconContent = {
                        Text(
                            text = "X/O",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = NeonCoral
                        )
                    },
                    metrics = listOf(
                        MetricItem("Wins", "${stats.tttWins}", NeonCoral),
                        MetricItem("Played", "${stats.tttPlayed}", TextPrimary),
                        MetricItem("Win Rate", "$tttWinPct%", NeonCyan)
                    ),
                    modifier = Modifier.testTag("scoreboard_ttt_card")
                )

                Spacer(modifier = Modifier.height(6.dp))

                // 3. Subtle 'Reset Scores' button at the bottom of Scoreboard
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ObsidianSurface.copy(alpha = 0.65f))
                            .border(1.dp, ObsidianBorder.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                            .clickable { showResetDialog = true }
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .testTag("scoreboard_reset_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.scoreboard_reset),
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.scoreboard_reset),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = ObsidianSurfaceElevated,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Text(
                    text = stringResource(R.string.scoreboard_reset_confirm_title),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.scoreboard_reset_confirm_body),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetDialog = false },
                    modifier = Modifier.testTag("reset_cancel_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = TextSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.resetScores()
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = NeonCoral),
                    modifier = Modifier.testTag("reset_confirm_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_reset),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }
}

@Composable
private fun DailyStreakHighlightCard(
    stats: ScoreboardStats,
    modifier: Modifier = Modifier
) {
    val streakLabel = when (stats.dailyStreak) {
        1 -> "🔥 1 Day Streak"
        else -> "🔥 ${stats.dailyStreak} Days Streak"
    }
    val statusCaption = when {
        stats.isPlayedToday -> "Active today · Keep your momentum going!"
        stats.dailyStreak > 0 -> "Play any game today to extend your streak"
        else -> "Finish any game to ignite your Daily Streak"
    }

    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        NeonOrange.copy(alpha = 0.22f),
                        ObsidianSurfaceElevated.copy(alpha = 0.90f),
                        NeonMagenta.copy(alpha = 0.16f)
                    )
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(NeonAmber, NeonOrange, NeonMagenta)
                ),
                shape = shape
            )
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.scoreboard_daily_streak).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonAmber,
                        letterSpacing = 1.4.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = streakLabel,
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = statusCaption,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    NeonOrange.copy(alpha = 0.4f),
                                    NeonAmber.copy(alpha = 0.12f)
                                )
                            )
                        )
                        .border(1.5.dp, NeonAmber.copy(alpha = 0.8f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = NeonAmber,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            // Total Games Played highlight bar inside the card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianBg.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, ObsidianBorder.copy(alpha = 0.85f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.SportsEsports,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.scoreboard_total_games),
                            style = MaterialTheme.typography.titleSmall,
                            color = TextSecondary
                        )
                    }
                    Text(
                        text = "${stats.totalGamesPlayed}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = NeonCyan
                    )
                }
            }
        }
    }
}

private data class MetricItem(
    val label: String,
    val value: String,
    val valueColor: Color
)

@Composable
private fun GameBreakdownGlassCard(
    title: String,
    subtitle: String,
    accentColor: Color,
    metrics: List<MetricItem>,
    modifier: Modifier = Modifier,
    iconVector: ImageVector? = null,
    iconContent: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ObsidianSurfaceElevated.copy(alpha = 0.78f),
                        ObsidianSurface.copy(alpha = 0.88f)
                    )
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.55f),
                        ObsidianBorder.copy(alpha = 0.7f)
                    )
                ),
                shape = shape
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accentColor.copy(alpha = 0.14f))
                    .border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (iconContent != null) {
                    iconContent()
                } else if (iconVector != null) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            metrics.forEach { metric ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianBg.copy(alpha = 0.52f))
                        .border(1.dp, ObsidianBorder.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = metric.value,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = metric.valueColor,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = metric.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
