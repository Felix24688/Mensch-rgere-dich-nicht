package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.DiceBorder
import com.example.ui.theme.DiceIvory
import com.example.ui.theme.DicePip
import com.example.ui.theme.DicePipSix
import kotlinx.coroutines.launch

@Composable
fun TactileDiceView(
    diceValue: Int,
    isRolling: Boolean,
    rollTriggerId: Long,
    canRoll: Boolean,
    accentColor: Color,
    onRollClick: () -> Unit,
    modifier: Modifier = Modifier,
    diceSize: Dp = 80.dp,
    testTagName: String = "dice_roll_button"
) {
    val haptic = LocalHapticFeedback.current
    val diceDescription = stringResource(R.string.cd_dice_face, diceValue)

    val rotation = remember { Animatable(0f) }
    val scale = remember { Animatable(1f) }
    val offsetX = remember { Animatable(0f) }

    LaunchedEffect(rollTriggerId) {
        if (rollTriggerId > 0L) {
            launch {
                rotation.snapTo(0f)
                rotation.animateTo(
                    targetValue = 360f,
                    animationSpec = tween(durationMillis = 480)
                )
                rotation.snapTo(0f)
            }
            launch {
                scale.animateTo(1.18f, animationSpec = tween(140))
                scale.animateTo(0.92f, animationSpec = tween(140))
                scale.animateTo(
                    1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            launch {
                val shakes = listOf(-8f, 9f, -6f, 5f, 0f)
                for (dx in shakes) {
                    offsetX.animateTo(dx, animationSpec = tween(75))
                }
            }
        }
    }

    val shape = RoundedCornerShape(20.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(diceSize)
            .graphicsLayer {
                rotationZ = rotation.value
                scaleX = scale.value
                scaleY = scale.value
                translationX = offsetX.value
            }
            .clip(shape)
            .testTag(testTagName)
            .semantics { contentDescription = diceDescription }
            .clickable(
                enabled = canRoll,
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = accentColor)
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onRollClick()
            }
    ) {
        Canvas(modifier = Modifier.size(diceSize)) {
            val w = size.width
            val h = size.height
            val pad = w * 0.06f
            val bodySize = Size(w - pad * 2f, h - pad * 2f)
            val corner = CornerRadius(w * 0.24f, h * 0.24f)

            // Soft drop shadow
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.18f),
                topLeft = Offset(pad, pad + w * 0.04f),
                size = bodySize,
                cornerRadius = corner
            )

            // Warm ivory wooden die body
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFFFEFA), DiceIvory, Color(0xFFEDE0C8)),
                    start = Offset.Zero,
                    end = Offset(w, h)
                ),
                topLeft = Offset(pad, pad),
                size = bodySize,
                cornerRadius = corner
            )

            // Border highlights active rollable turn
            drawRoundRect(
                color = if (canRoll || isRolling) accentColor else DiceBorder,
                topLeft = Offset(pad, pad),
                size = bodySize,
                cornerRadius = corner,
                style = Stroke(width = if (canRoll || isRolling) w * 0.045f else w * 0.03f)
            )

            // Subtle inner carved face highlight
            val innerPad = w * 0.14f
            drawRoundRect(
                color = Color.White.copy(alpha = 0.45f),
                topLeft = Offset(innerPad, innerPad),
                size = Size(w - innerPad * 2f, h - innerPad * 2f),
                cornerRadius = CornerRadius(w * 0.16f, h * 0.16f),
                style = Stroke(width = 2f)
            )

            // Recessed pips
            val pipRadius = w * 0.088f
            val pipColor = if (diceValue == 6) DicePipSix else DicePip
            val coords = pipCoordinatesFor(diceValue)

            coords.forEach { (nx, ny) ->
                val cx = w * nx
                val cy = h * ny
                // Highlight rim under pip to look carved
                drawCircle(
                    color = Color.White.copy(alpha = 0.7f),
                    radius = pipRadius,
                    center = Offset(cx, cy + w * 0.012f)
                )
                drawCircle(
                    color = pipColor,
                    radius = pipRadius,
                    center = Offset(cx, cy)
                )
            }
        }
    }
}

private fun pipCoordinatesFor(value: Int): List<Pair<Float, Float>> {
    val lo = 0.28f
    val mid = 0.50f
    val hi = 0.72f
    return when (value) {
        1 -> listOf(mid to mid)
        2 -> listOf(lo to lo, hi to hi)
        3 -> listOf(lo to lo, mid to mid, hi to hi)
        4 -> listOf(lo to lo, hi to lo, lo to hi, hi to hi)
        5 -> listOf(lo to lo, hi to lo, mid to mid, lo to hi, hi to hi)
        else -> listOf(lo to lo, hi to lo, lo to mid, hi to mid, lo to hi, hi to hi)
    }
}
