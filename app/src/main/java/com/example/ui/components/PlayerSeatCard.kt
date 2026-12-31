package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.Player
import com.example.game.PlayerColor

@Composable
fun PlayerSeatCard(
    player: Player,
    finishedCount: Int,
    isCurrentTurn: Boolean,
    compact: Boolean,
    onToggleAuto: () -> Unit,
    modifier: Modifier = Modifier,
    rotatedUpsideDown: Boolean = false
) {
    val borderColor by animateColorAsState(
        targetValue = if (isCurrentTurn) {
            player.color.primaryColor
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(260),
        label = "seat_border"
    )
    val elevation by animateDpAsState(
        targetValue = if (isCurrentTurn) 8.dp else 1.dp,
        animationSpec = tween(260),
        label = "seat_elevation"
    )
    val containerColor by animateColorAsState(
        targetValue = if (isCurrentTurn) {
            MaterialTheme.colorScheme.surfaceContainerLowest
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
        },
        animationSpec = tween(260),
        label = "seat_bg"
    )

    val autoDesc = if (player.isAutoEnabled) {
        stringResource(R.string.game_auto_active_desc, player.name)
    } else {
        stringResource(R.string.game_auto_inactive_desc, player.name)
    }

    Surface(
        modifier = modifier
            .graphicsLayer {
                rotationZ = if (rotatedUpsideDown) 180f else 0f
            }
            .testTag("player_card_${player.color.name.lowercase()}"),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        shadowElevation = elevation,
        border = BorderStroke(
            width = if (isCurrentTurn) 2.5.dp else 1.dp,
            color = borderColor
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 10.dp else 14.dp, vertical = if (compact) 8.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                PawnBadgeIcon(
                    color = player.color,
                    size = if (compact) 30.dp else 36.dp
                )
                Spacer(modifier = Modifier.width(if (compact) 8.dp else 12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = player.name,
                            style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                            fontWeight = if (isCurrentTurn) FontWeight.Bold else FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    // 4 finish lane progress dots
                    Row(
                        modifier = Modifier.padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(4) { idx ->
                            val reached = idx < finishedCount
                            Surface(
                                modifier = Modifier.size(if (compact) 8.dp else 10.dp),
                                shape = CircleShape,
                                color = if (reached) {
                                    player.color.primaryColor
                                } else {
                                    player.color.primaryColor.copy(alpha = 0.16f)
                                },
                                border = if (!reached) {
                                    BorderStroke(1.dp, player.color.primaryColor.copy(alpha = 0.4f))
                                } else {
                                    null
                                }
                            ) {}
                        }
                        if (!compact) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.game_pieces_home_format, finishedCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Dedicated per-player Auto Toggle Button (always >= 48.dp touch height)
            val toggleTag = "auto_toggle_${player.color.name.lowercase()}"
            if (player.isAutoEnabled) {
                FilledTonalButton(
                    onClick = onToggleAuto,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag(toggleTag)
                        .semantics { contentDescription = autoDesc },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = player.color.primaryColor,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = if (compact) 10.dp else 14.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = stringResource(R.string.game_auto_label),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onToggleAuto,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag(toggleTag)
                        .semantics { contentDescription = autoDesc },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(horizontal = if (compact) 10.dp else 14.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.game_auto_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun PawnBadgeIcon(
    color: PlayerColor,
    size: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f

            // Soft circular wooden plate behind mini pawn
            drawCircle(
                color = color.softColor,
                radius = w * 0.48f,
                center = Offset(cx, h / 2f)
            )

            val footY = h * 0.84f
            val neckY = h * 0.45f
            val baseR = w * 0.25f
            val headR = w * 0.16f
            val headCenter = Offset(cx, h * 0.31f)

            val body = Path().apply {
                moveTo(cx - baseR, footY)
                cubicTo(cx - baseR * 0.9f, h * 0.65f, cx - headR * 0.7f, h * 0.52f, cx - headR * 0.55f, neckY)
                lineTo(cx + headR * 0.55f, neckY)
                cubicTo(cx + headR * 0.7f, h * 0.52f, cx + baseR * 0.9f, h * 0.65f, cx + baseR, footY)
                quadraticTo(cx, footY + h * 0.06f, cx - baseR, footY)
                close()
            }
            drawPath(
                path = body,
                brush = Brush.horizontalGradient(
                    colors = listOf(color.lightColor, color.primaryColor, color.darkColor),
                    startX = cx - baseR,
                    endX = cx + baseR
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.lightColor, color.primaryColor, color.darkColor),
                    center = Offset(headCenter.x - headR * 0.3f, headCenter.y - headR * 0.3f),
                    radius = headR * 1.4f
                ),
                radius = headR,
                center = headCenter
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.65f),
                radius = headR * 0.28f,
                center = Offset(headCenter.x - headR * 0.3f, headCenter.y - headR * 0.3f)
            )
        }
    }
}
