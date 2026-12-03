package com.example.games.game2048

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.components.GameTopBar
import com.example.ui.components.NeonActionChip
import com.example.ui.components.NeonArcadeBackground
import com.example.ui.components.NeonResultBanner
import com.example.ui.components.NeonStatPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.abs

@Composable
fun Game2048Screen(
    onBackToHome: () -> Unit,
    onBackToMore: () -> Unit,
    viewModel: Game2048ViewModel = viewModel()
) {
    BackHandler(onBack = onBackToMore)
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    NeonArcadeBackground(
        primaryGlow = NeonAmber,
        secondaryGlow = NeonMagenta
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            GameTopBar(
                title = stringResource(R.string.game_2048),
                accentColor = NeonAmber,
                onBackToHome = onBackToHome,
                onRestart = viewModel::newGame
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
                        .widthIn(max = 460.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NeonStatPill(
                            label = "Score",
                            value = "${state.score}",
                            accentColor = NeonAmber,
                            modifier = Modifier.weight(1f)
                        )
                        NeonStatPill(
                            label = "Best",
                            value = "${state.bestScore}",
                            accentColor = NeonCyan,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Swipe anywhere on the board or tap arrows to merge tiles",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // 4x4 Interactive Swipe Board
                    var totalDx by remember { mutableFloatStateOf(0f) }
                    var totalDy by remember { mutableFloatStateOf(0f) }

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(ObsidianSurface)
                            .border(1.5.dp, NeonAmber.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = {
                                        totalDx = 0f
                                        totalDy = 0f
                                    },
                                    onDragEnd = {
                                        val threshold = 42f
                                        if (abs(totalDx) > abs(totalDy) && abs(totalDx) > threshold) {
                                            viewModel.move(if (totalDx > 0) SwipeDirection.RIGHT else SwipeDirection.LEFT)
                                        } else if (abs(totalDy) > threshold) {
                                            viewModel.move(if (totalDy > 0) SwipeDirection.DOWN else SwipeDirection.UP)
                                        }
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        totalDx += dragAmount.x
                                        totalDy += dragAmount.y
                                    }
                                )
                            }
                            .padding(10.dp)
                            .testTag("game_2048_board")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (row in 0..3) {
                                Row(
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    for (col in 0..3) {
                                        val idx = row * 4 + col
                                        val value = state.board[idx]
                                        val isPop = idx in state.lastMergedIndices || idx == state.lastSpawnedIndex
                                        Neon2048Tile(
                                            value = value,
                                            popTrigger = isPop,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxSize()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    AnimatedVisibility(
                        visible = state.showWinBanner,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        NeonResultBanner(
                            title = "2048 Reached!",
                            subtitle = "Score: ${state.score} — Keep pushing for 4096!",
                            accentColor = NeonGold,
                            primaryActionLabel = "Keep Playing",
                            onPrimaryAction = viewModel::continueAfterWin,
                            secondaryActionLabel = stringResource(R.string.action_new_game),
                            onSecondaryAction = viewModel::newGame,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }

                    AnimatedVisibility(
                        visible = state.isGameOver,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        NeonResultBanner(
                            title = "No Moves Left",
                            subtitle = "Final Score: ${state.score} · Best: ${state.bestScore}",
                            accentColor = NeonCoral,
                            primaryActionLabel = "Try Again",
                            onPrimaryAction = viewModel::newGame,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }

                    // Undo & Restart Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NeonActionChip(
                            icon = Icons.AutoMirrored.Rounded.Undo,
                            label = stringResource(R.string.action_undo),
                            accentColor = NeonCyan,
                            enabled = state.canUndo,
                            onClick = viewModel::undo,
                            modifier = Modifier.weight(1f),
                            testTag = "game_2048_undo"
                        )
                        NeonActionChip(
                            icon = Icons.Rounded.Refresh,
                            label = stringResource(R.string.action_new_game),
                            accentColor = NeonAmber,
                            onClick = viewModel::newGame,
                            modifier = Modifier.weight(1f),
                            testTag = "game_2048_restart"
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Tactile Directional Pad (great alongside touch swipe!)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DirectionKeyButton(
                            icon = Icons.Rounded.KeyboardArrowUp,
                            description = "Swipe Up",
                            onClick = { viewModel.move(SwipeDirection.UP) },
                            testTag = "pad_up"
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            DirectionKeyButton(
                                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                description = "Swipe Left",
                                onClick = { viewModel.move(SwipeDirection.LEFT) },
                                testTag = "pad_left"
                            )
                            DirectionKeyButton(
                                icon = Icons.Rounded.KeyboardArrowDown,
                                description = "Swipe Down",
                                onClick = { viewModel.move(SwipeDirection.DOWN) },
                                testTag = "pad_down"
                            )
                            DirectionKeyButton(
                                icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                description = "Swipe Right",
                                onClick = { viewModel.move(SwipeDirection.RIGHT) },
                                testTag = "pad_right"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun Neon2048Tile(
    value: Int,
    popTrigger: Boolean,
    modifier: Modifier = Modifier
) {
    var bumped by remember(value, popTrigger) { mutableStateOf(popTrigger && value > 0) }
    LaunchedEffect(value, popTrigger) {
        if (bumped) bumped = false
    }
    val scale by animateFloatAsState(
        targetValue = if (bumped) 1.12f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tile_scale"
    )

    val (bg, border, textColor) = tileColorsFor(value)
    val fontSize = when {
        value >= 1024 -> 20.sp
        value >= 128 -> 24.sp
        else -> 28.sp
    }

    Box(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(if (value > 0) 1.2.dp else 1.dp, border, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (value > 0) {
            Text(
                text = "$value",
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                color = textColor,
                maxLines = 1
            )
        }
    }
}

private fun tileColorsFor(value: Int): Triple<Color, Color, Color> = when (value) {
    0 -> Triple(Color(0xFF0C1222), ObsidianBorder.copy(alpha = 0.45f), Color.Transparent)
    2 -> Triple(Color(0xFF172540), NeonCyan.copy(alpha = 0.35f), TextPrimary)
    4 -> Triple(Color(0xFF16354E), NeonCyan.copy(alpha = 0.65f), NeonCyan)
    8 -> Triple(Color(0xFF12464B), NeonEmerald.copy(alpha = 0.8f), NeonEmerald)
    16 -> Triple(Color(0xFF282058), NeonViolet.copy(alpha = 0.85f), Color(0xFFD0A3FF))
    32 -> Triple(Color(0xFF47185C), NeonMagenta.copy(alpha = 0.9f), NeonMagenta)
    64 -> Triple(Color(0xFF5D183A), NeonCoral, Color(0xFFFF88A8))
    128 -> Triple(Color(0xFF5A330B), NeonOrange, NeonAmber)
    256 -> Triple(Color(0xFF6B4308), NeonAmber, Color(0xFFFFDF7E))
    512 -> Triple(Color(0xFF7D5808), NeonGold, ObsidianBg)
    1024 -> Triple(NeonCyan, TextPrimary, ObsidianBg)
    else -> Triple(NeonGold, TextPrimary, ObsidianBg)
}

@Composable
private fun DirectionKeyButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianSurfaceElevated)
            .border(1.dp, NeonAmber.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = NeonAmber,
            modifier = Modifier.size(30.dp)
        )
    }
}
