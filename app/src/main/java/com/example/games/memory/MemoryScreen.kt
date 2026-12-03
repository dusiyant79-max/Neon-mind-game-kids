package com.example.games.memory

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QuestionMark
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.components.GameTopBar
import com.example.ui.components.NeonArcadeBackground
import com.example.ui.components.NeonResultBanner
import com.example.ui.components.NeonSegmentedControl
import com.example.ui.components.NeonStatPill
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextMuted

private data class MemorySymbolSpec(val icon: ImageVector, val color: Color, val name: String)

private val MemorySymbols = listOf(
    MemorySymbolSpec(Icons.Rounded.Bolt, NeonAmber, "Bolt"),
    MemorySymbolSpec(Icons.Rounded.RocketLaunch, NeonCyan, "Rocket"),
    MemorySymbolSpec(Icons.Rounded.Diamond, NeonMagenta, "Diamond"),
    MemorySymbolSpec(Icons.Rounded.AutoAwesome, NeonGold, "Sparkles"),
    MemorySymbolSpec(Icons.Rounded.Psychology, NeonViolet, "Mind"),
    MemorySymbolSpec(Icons.Rounded.Public, NeonEmerald, "Globe"),
    MemorySymbolSpec(Icons.Rounded.LocalFireDepartment, NeonOrange, "Flame"),
    MemorySymbolSpec(Icons.Rounded.Favorite, NeonCoral, "Heart"),
    MemorySymbolSpec(Icons.Rounded.Shield, Color(0xFF4CC9F0), "Shield"),
    MemorySymbolSpec(Icons.Rounded.Star, Color(0xFFB5FF4D), "Star")
)

@Composable
fun MemoryScreen(
    onBackToHome: () -> Unit,
    onBackToMore: () -> Unit,
    viewModel: MemoryViewModel = viewModel()
) {
    BackHandler(onBack = onBackToMore)
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    NeonArcadeBackground(
        primaryGlow = NeonEmerald,
        secondaryGlow = NeonCyan
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            GameTopBar(
                title = stringResource(R.string.game_memory),
                accentColor = NeonEmerald,
                onBackToHome = onBackToHome,
                onRestart = { viewModel.startNewGame(state.gridSize) }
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
                        .widthIn(max = 480.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    NeonSegmentedControl(
                        options = listOf(
                            MemoryGridSize.CLASSIC_4X4 to MemoryGridSize.CLASSIC_4X4.label,
                            MemoryGridSize.CHALLENGE_4X5 to MemoryGridSize.CHALLENGE_4X5.label
                        ),
                        selected = state.gridSize,
                        accentColor = NeonEmerald,
                        onSelect = viewModel::startNewGame,
                        modifier = Modifier.fillMaxWidth(),
                        testTagPrefix = "memory_size"
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeonStatPill(
                            label = "Moves",
                            value = "${state.moves}",
                            accentColor = NeonCyan,
                            modifier = Modifier.weight(1f)
                        )
                        NeonStatPill(
                            label = "Pairs",
                            value = "${state.matchedPairs}/${state.gridSize.pairs}",
                            accentColor = NeonEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        NeonStatPill(
                            label = "Time",
                            value = "%02d:%02d".format(state.elapsedSeconds / 60, state.elapsedSeconds % 60),
                            accentColor = NeonAmber,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val cols = state.gridSize.columns
                    val rows = state.cards.chunked(cols)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("memory_grid"),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rows.forEach { rowCards ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowCards.forEach { card ->
                                    MemoryFlipCard(
                                        card = card,
                                        onClick = { viewModel.onCardClicked(card.id) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .testTag("memory_card_${card.id}")
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    AnimatedVisibility(
                        visible = state.isCompleted,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        NeonResultBanner(
                            title = "All Pairs Matched!",
                            subtitle = "Cleared in ${state.moves} moves · %02d:%02d".format(
                                state.elapsedSeconds / 60,
                                state.elapsedSeconds % 60
                            ),
                            accentColor = NeonEmerald,
                            primaryActionLabel = "Play Again",
                            onPrimaryAction = { viewModel.startNewGame(state.gridSize) }
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun MemoryFlipCard(
    card: MemoryCard,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isRevealed = card.isFaceUp || card.isMatched
    val rotation by animateFloatAsState(
        targetValue = if (isRevealed) 180f else 0f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "card_flip"
    )
    val spec = MemorySymbols[card.symbolId % MemorySymbols.size]
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density
            }
            .clip(shape)
            .clickable(enabled = !isRevealed, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (rotation <= 90f) {
            // Card Back
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(ObsidianSurfaceElevated, ObsidianSurface)
                        )
                    )
                    .border(1.2.dp, ObsidianBorder, shape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.QuestionMark,
                    contentDescription = "Hidden card",
                    tint = TextMuted.copy(alpha = 0.6f),
                    modifier = Modifier.size(28.dp)
                )
            }
        } else {
            // Card Front (counter-rotated so icon isn't mirrored)
            val borderColor = if (card.isMatched) NeonEmerald else spec.color
            val bgColor = if (card.isMatched) {
                NeonEmerald.copy(alpha = 0.16f)
            } else {
                spec.color.copy(alpha = 0.16f)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationY = 180f }
                    .background(bgColor)
                    .border(if (card.isMatched) 2.dp else 1.5.dp, borderColor, shape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = spec.name,
                    tint = spec.color,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
    }
}
