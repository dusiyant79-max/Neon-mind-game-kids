package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Grid4x4
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.GameTopBar
import com.example.ui.components.NeonArcadeBackground
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MoreGamesScreen(
    onBackToHome: () -> Unit,
    onOpen2048: () -> Unit,
    onOpenMemoryMatch: () -> Unit,
    onOpenTicTacToe: () -> Unit
) {
    BackHandler(onBack = onBackToHome)

    NeonArcadeBackground(
        primaryGlow = NeonEmerald,
        secondaryGlow = NeonAmber
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            GameTopBar(
                title = stringResource(R.string.more_mind_games),
                accentColor = NeonEmerald,
                onBackToHome = onBackToHome
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "BONUS BRAIN CHALLENGES",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonEmerald,
                        letterSpacing = 1.6.sp
                    )
                    Text(
                        text = "Pick a quick puzzle or duel",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    SubMenuGameCard(
                        title = stringResource(R.string.game_2048),
                        subtitle = stringResource(R.string.game_2048_desc),
                        tag = "SLIDE PUZZLE",
                        accentColor = NeonAmber,
                        icon = Icons.Rounded.Grid4x4,
                        customSymbol = "2048",
                        onClick = onOpen2048,
                        modifier = Modifier.testTag("more_game_2048_card")
                    )

                    SubMenuGameCard(
                        title = stringResource(R.string.game_memory),
                        subtitle = stringResource(R.string.game_memory_desc),
                        tag = "MEMORY",
                        accentColor = NeonEmerald,
                        icon = Icons.Rounded.Extension,
                        customSymbol = null,
                        onClick = onOpenMemoryMatch,
                        modifier = Modifier.testTag("more_game_memory_card")
                    )

                    SubMenuGameCard(
                        title = stringResource(R.string.game_tictactoe),
                        subtitle = stringResource(R.string.game_tictactoe_desc),
                        tag = "VS AI & 2P",
                        accentColor = NeonCoral,
                        icon = Icons.Rounded.Close,
                        customSymbol = "X/O",
                        onClick = onOpenTicTacToe,
                        modifier = Modifier.testTag("more_game_tictactoe_card")
                    )
                }
            }
        }
    }
}

@Composable
private fun SubMenuGameCard(
    title: String,
    subtitle: String,
    tag: String,
    accentColor: Color,
    icon: ImageVector,
    customSymbol: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val isActive = isHovered || isPressed

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.97f
            isHovered -> 1.02f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "submenu_card_scale"
    )

    val shape = RoundedCornerShape(22.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .defaultMinSize(minHeight = 104.dp)
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        accentColor.copy(alpha = if (isActive) 0.18f else 0.10f),
                        ObsidianSurfaceElevated,
                        ObsidianSurface
                    )
                )
            )
            .border(
                width = if (isActive) 2.dp else 1.2.dp,
                color = if (isActive) accentColor else accentColor.copy(alpha = 0.4f),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = accentColor),
                onClick = onClick
            )
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(accentColor.copy(alpha = 0.16f))
                .border(1.2.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (customSymbol != null) {
                Text(
                    text = customSymbol,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (customSymbol.length > 3) 16.sp else 20.sp,
                    color = accentColor
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(30.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tag,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                letterSpacing = 1.2.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.15f))
                .border(1.dp, accentColor.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Play $title",
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
