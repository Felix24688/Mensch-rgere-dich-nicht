package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.ActiveMoveAnimation
import com.example.game.BoardCoord
import com.example.game.BoardGeometry
import com.example.game.CaptureFlash
import com.example.game.GameState
import com.example.game.Piece
import com.example.game.PlayerColor
import com.example.ui.theme.MapleBoard
import com.example.ui.theme.MapleBorder
import com.example.ui.theme.MapleWood
import com.example.ui.theme.SelectableGold
import com.example.ui.theme.TabletopCard
import com.example.ui.theme.WalnutDark
import com.example.ui.theme.WalnutMedium
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun LudoBoardView(
    gameState: GameState,
    onPieceClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val boardDesc = stringResource(R.string.cd_board_canvas)

    val infiniteTransition = rememberInfiniteTransition(label = "board_pulse")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "selectable_pulse"
    )

    val activeColor = gameState.currentPlayer?.color
    val selectableIds = gameState.selectablePieceIds

    Surface(
        modifier = modifier
            .aspectRatio(1f)
            .testTag("ludo_board"),
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 10.dp,
        color = MapleBorder
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .semantics { contentDescription = boardDesc }
                    .pointerInput(gameState.pieces, gameState.legalMoves, activeColor) {
                        detectTapGestures { tapOffset ->
                            if (activeColor == null || gameState.legalMoves.isEmpty()) return@detectTapGestures

                            val boardPadding = size.width * 0.045f
                            val gridWidth = size.width - boardPadding * 2f
                            val cellSize = gridWidth / BoardGeometry.GRID_SIZE

                            fun centerOf(coord: BoardCoord): Offset = Offset(
                                x = boardPadding + (coord.col + 0.5f) * cellSize,
                                y = boardPadding + (coord.row + 0.5f) * cellSize
                            )

                            val selectablePieces = gameState.pieces.filter {
                                it.color == activeColor && it.id in selectableIds
                            }

                            // 1. Direct tap on a selectable piece
                            var bestPieceId: Int? = null
                            var bestDistance = cellSize * 1.15f
                            for (piece in selectablePieces) {
                                val coord = BoardGeometry.coordForPiece(piece.color, piece.id, piece.progress)
                                val dist = hypot(
                                    tapOffset.x - centerOf(coord).x,
                                    tapOffset.y - centerOf(coord).y
                                )
                                if (dist < bestDistance) {
                                    bestDistance = dist
                                    bestPieceId = piece.id
                                }
                            }

                            // 2. Fallback: Tap on the destination square of an unambiguous legal move
                            if (bestPieceId == null) {
                                var destBestDist = cellSize * 0.9f
                                for (move in gameState.legalMoves) {
                                    val destCoord = BoardGeometry.coordForPiece(
                                        activeColor,
                                        move.pieceId,
                                        move.toProgress
                                    )
                                    val dist = hypot(
                                        tapOffset.x - centerOf(destCoord).x,
                                        tapOffset.y - centerOf(destCoord).y
                                    )
                                    if (dist < destBestDist) {
                                        destBestDist = dist
                                        bestPieceId = move.pieceId
                                    }
                                }
                            }

                            if (bestPieceId != null) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPieceClick(bestPieceId)
                            }
                        }
                    }
            ) {
                val outerPad = size.width * 0.045f
                val gridSpan = size.width - outerPad * 2f
                val cellSize = gridSpan / BoardGeometry.GRID_SIZE

                fun cellCenter(coord: BoardCoord): Offset = Offset(
                    x = outerPad + (coord.col + 0.5f) * cellSize,
                    y = outerPad + (coord.row + 0.5f) * cellSize
                )

                // 1. Classic wooden frame & warm parchment/maple board surface
                drawBoardSurface(outerPad = outerPad)

                // 2. Connecting track lines between the 40 outer squares
                drawTrackConnectors(cellCenter = ::cellCenter, strokeWidth = cellSize * 0.14f)

                // 3. Corner home house medallions & slots
                PlayerColor.entries.forEach { color ->
                    val isSeatInGame = gameState.players.any { it.color == color }
                    val isCurrentTurn = activeColor == color
                    drawHomeHouse(
                        color = color,
                        isSeatInGame = isSeatInGame,
                        isCurrentTurn = isCurrentTurn,
                        cellSize = cellSize,
                        outerPad = outerPad,
                        cellCenter = ::cellCenter
                    )
                }

                // 4. Outer 40-square circular track
                drawMainTrackFields(cellSize = cellSize, cellCenter = ::cellCenter)

                // 5. Four colored finish lanes (Zielfelder)
                PlayerColor.entries.forEach { color ->
                    drawFinishLane(color = color, cellSize = cellSize, cellCenter = ::cellCenter)
                }

                // 6. Center compass emblem
                drawCenterCompass(center = cellCenter(BoardCoord(5, 5)), radius = cellSize * 0.42f)

                // 7. Destination target hints when player needs to pick a piece
                if (activeColor != null && gameState.legalMoves.isNotEmpty()) {
                    val uniqueDestCoords = gameState.legalMoves
                        .map { move ->
                            BoardGeometry.coordForPiece(activeColor, move.pieceId, move.toProgress)
                        }
                        .distinct()

                    uniqueDestCoords.forEach { destCoord ->
                        val c = cellCenter(destCoord)
                        drawCircle(
                            color = activeColor.primaryColor.copy(alpha = 0.18f + 0.14f * pulseProgress),
                            radius = cellSize * (0.43f + 0.05f * pulseProgress),
                            center = c
                        )
                        drawCircle(
                            color = activeColor.primaryColor.copy(alpha = 0.72f),
                            radius = cellSize * 0.37f,
                            center = c,
                            style = Stroke(width = cellSize * 0.07f)
                        )
                    }
                }

                // 8. Capture burst visual effect
                val flash = gameState.captureFlash
                if (flash != null) {
                    drawCaptureBurst(
                        center = cellCenter(flash.coord),
                        color = flash.attackerColor.primaryColor,
                        cellSize = cellSize,
                        pulse = pulseProgress
                    )
                }

                // 9. Draw all classic wooden pawns (sorted by row for natural 2.5D depth overlap!)
                val animating = gameState.activeAnimation
                val staticPieces = gameState.pieces
                    .filterNot { animating != null && it.color == animating.color && it.id == animating.pieceId }
                    .sortedBy { piece ->
                        BoardGeometry.coordForPiece(piece.color, piece.id, piece.progress).row
                    }

                staticPieces.forEach { piece ->
                    val coord = BoardGeometry.coordForPiece(piece.color, piece.id, piece.progress)
                    val isSelectable = piece.color == activeColor && piece.id in selectableIds
                    val center = cellCenter(coord)
                    val bobOffset = if (isSelectable) -cellSize * 0.11f * pulseProgress else 0f

                    if (isSelectable) {
                        drawSelectableHalo(
                            center = center,
                            color = piece.color.primaryColor,
                            cellSize = cellSize,
                            pulse = pulseProgress
                        )
                    }

                    drawClassicPawn(
                        baseCenter = center.copy(y = center.y + bobOffset),
                        shadowCenter = center,
                        color = piece.color,
                        cellSize = cellSize,
                        liftFactor = if (isSelectable) pulseProgress * 0.35f else 0f,
                        isHighlighted = isSelectable
                    )
                }

                // 10. Draw currently hopping piece on top of everything
                if (animating != null) {
                    drawAnimatingPawn(
                        anim = animating,
                        cellSize = cellSize,
                        cellCenter = ::cellCenter
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawBoardSurface(outerPad: Float) {
    // Rich walnut wooden outer bevel
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF7D5438), Color(0xFF5A3923)),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
    )

    val inset = outerPad * 0.42f
    val innerSize = Size(size.width - inset * 2f, size.height - inset * 2f)
    val cornerRadius = CornerRadius(size.width * 0.045f, size.width * 0.045f)

    // Warm maple-parchment board surface
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFBF3E3), MapleBoard, Color(0xFFE7D1A6)),
            center = Offset(size.width * 0.45f, size.height * 0.42f),
            radius = size.width * 0.85f
        ),
        topLeft = Offset(inset, inset),
        size = innerSize,
        cornerRadius = cornerRadius
    )

    // Crisp classic inner inlay line
    drawRoundRect(
        color = WalnutMedium.copy(alpha = 0.42f),
        topLeft = Offset(inset + 4f, inset + 4f),
        size = Size(innerSize.width - 8f, innerSize.height - 8f),
        cornerRadius = cornerRadius,
        style = Stroke(width = 2.5f)
    )
}

private fun DrawScope.drawTrackConnectors(
    cellCenter: (BoardCoord) -> Offset,
    strokeWidth: Float
) {
    val track = BoardGeometry.mainTrack
    val path = Path().apply {
        val first = cellCenter(track.first())
        moveTo(first.x, first.y)
        for (i in 1 until track.size) {
            val pt = cellCenter(track[i])
            lineTo(pt.x, pt.y)
        }
        close()
    }
    drawPath(
        path = path,
        color = WalnutMedium.copy(alpha = 0.34f),
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
    )

    // Subtle connector into each finish lane
    PlayerColor.entries.forEach { color ->
        val entryTrackIdx = (color.startTrackIndex + 39) % BoardGeometry.TRACK_LENGTH
        val from = cellCenter(BoardGeometry.mainTrack[entryTrackIdx])
        val slots = BoardGeometry.finishSlots(color)
        val last = cellCenter(slots.last())
        drawLine(
            color = color.primaryColor.copy(alpha = 0.35f),
            start = from,
            end = last,
            strokeWidth = strokeWidth * 0.9f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawHomeHouse(
    color: PlayerColor,
    isSeatInGame: Boolean,
    isCurrentTurn: Boolean,
    cellSize: Float,
    outerPad: Float,
    cellCenter: (BoardCoord) -> Offset
) {
    val slots = BoardGeometry.houseSlots(color)
    val minCol = slots.minOf { it.col }
    val minRow = slots.minOf { it.row }
    val pad = cellSize * 0.12f
    val topLeft = Offset(
        x = outerPad + minCol * cellSize - pad,
        y = outerPad + minRow * cellSize - pad
    )
    val boxSize = Size(cellSize * 2f + pad * 2f, cellSize * 2f + pad * 2f)
    val cr = CornerRadius(cellSize * 0.42f, cellSize * 0.42f)

    // Tinted wooden corner house panel
    drawRoundRect(
        color = color.primaryColor.copy(alpha = if (isSeatInGame) 0.14f else 0.05f),
        topLeft = topLeft,
        size = boxSize,
        cornerRadius = cr
    )
    drawRoundRect(
        color = if (isCurrentTurn) color.primaryColor else color.primaryColor.copy(alpha = if (isSeatInGame) 0.55f else 0.22f),
        topLeft = topLeft,
        size = boxSize,
        cornerRadius = cr,
        style = Stroke(width = if (isCurrentTurn) cellSize * 0.08f else cellSize * 0.045f)
    )

    // 4 recessed home circles
    slots.forEach { coord ->
        val c = cellCenter(coord)
        val r = cellSize * 0.33f
        drawCircle(
            color = color.softColor.copy(alpha = if (isSeatInGame) 0.95f else 0.5f),
            radius = r,
            center = c
        )
        drawCircle(
            color = color.primaryColor.copy(alpha = if (isSeatInGame) 0.85f else 0.35f),
            radius = r,
            center = c,
            style = Stroke(width = cellSize * 0.06f)
        )
    }
}

private fun DrawScope.drawMainTrackFields(
    cellSize: Float,
    cellCenter: (BoardCoord) -> Offset
) {
    val startOwners = PlayerColor.entries.associateBy { it.startTrackIndex }
    val entryTurnOwners = PlayerColor.entries.associateBy { (it.startTrackIndex + 39) % BoardGeometry.TRACK_LENGTH }

    BoardGeometry.mainTrack.forEachIndexed { index, coord ->
        val center = cellCenter(coord)
        val radius = cellSize * 0.36f
        val startColor = startOwners[index]
        val entryColor = entryTurnOwners[index]

        // Soft carved shadow under circle
        drawCircle(
            color = WalnutDark.copy(alpha = 0.12f),
            radius = radius,
            center = Offset(center.x, center.y + cellSize * 0.03f)
        )

        if (startColor != null) {
            // Classic solid colored Startfeld (A-Feld)
            drawCircle(
                color = startColor.primaryColor,
                radius = radius * 1.05f,
                center = center
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.88f),
                radius = radius * 0.78f,
                center = center,
                style = Stroke(width = cellSize * 0.045f)
            )
            // Directional arrow pointing clockwise into the next square
            val nextCenter = cellCenter(BoardGeometry.mainTrack[(index + 1) % BoardGeometry.TRACK_LENGTH])
            drawMiniArrow(
                center = center,
                target = nextCenter,
                arrowLength = radius * 0.56f,
                color = Color.White
            )
        } else {
            // Standard ivory field
            drawCircle(
                color = TabletopCard,
                radius = radius,
                center = center
            )
            drawCircle(
                color = WalnutDark.copy(alpha = 0.55f),
                radius = radius,
                center = center,
                style = Stroke(width = cellSize * 0.05f)
            )
            // Subtle dot for finish lane entry turn
            if (entryColor != null) {
                drawCircle(
                    color = entryColor.primaryColor.copy(alpha = 0.55f),
                    radius = radius * 0.28f,
                    center = center
                )
            }
        }
    }
}

private fun DrawScope.drawFinishLane(
    color: PlayerColor,
    cellSize: Float,
    cellCenter: (BoardCoord) -> Offset
) {
    val slots = BoardGeometry.finishSlots(color)
    slots.forEachIndexed { idx, coord ->
        val center = cellCenter(coord)
        val radius = cellSize * 0.35f

        drawCircle(
            color = color.primaryColor.copy(alpha = 0.22f + idx * 0.07f),
            radius = radius,
            center = center
        )
        drawCircle(
            color = color.primaryColor,
            radius = radius,
            center = center,
            style = Stroke(width = cellSize * 0.06f)
        )
        // Subtle inner ring marking finish slot
        drawCircle(
            color = color.primaryColor.copy(alpha = 0.4f),
            radius = radius * 0.32f,
            center = center
        )
    }
}

private fun DrawScope.drawCenterCompass(center: Offset, radius: Float) {
    drawCircle(
        color = MapleWood,
        radius = radius,
        center = center
    )
    drawCircle(
        color = WalnutMedium.copy(alpha = 0.55f),
        radius = radius,
        center = center,
        style = Stroke(width = radius * 0.1f)
    )

    // 4-point classic heritage rosette pointing to each finish lane
    val colors = listOf(PlayerColor.GREEN, PlayerColor.YELLOW, PlayerColor.RED, PlayerColor.BLUE)
    val angles = listOf(-90.0, 0.0, 90.0, 180.0)
    for (i in 0 until 4) {
        val rad = Math.toRadians(angles[i])
        val tip = Offset(
            center.x + (cos(rad) * radius * 0.78f).toFloat(),
            center.y + (sin(rad) * radius * 0.78f).toFloat()
        )
        val leftRad = Math.toRadians(angles[i] - 45.0)
        val rightRad = Math.toRadians(angles[i] + 45.0)
        val left = Offset(
            center.x + (cos(leftRad) * radius * 0.28f).toFloat(),
            center.y + (sin(leftRad) * radius * 0.28f).toFloat()
        )
        val right = Offset(
            center.x + (cos(rightRad) * radius * 0.28f).toFloat(),
            center.y + (sin(rightRad) * radius * 0.28f).toFloat()
        )
        val path = Path().apply {
            moveTo(center.x, center.y)
            lineTo(left.x, left.y)
            lineTo(tip.x, tip.y)
            lineTo(right.x, right.y)
            close()
        }
        drawPath(path = path, color = colors[i].primaryColor.copy(alpha = 0.85f))
    }
    drawCircle(
        color = TabletopCard,
        radius = radius * 0.18f,
        center = center
    )
}

private fun DrawScope.drawMiniArrow(
    center: Offset,
    target: Offset,
    arrowLength: Float,
    color: Color
) {
    val dx = target.x - center.x
    val dy = target.y - center.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    val ux = dx / len
    val uy = dy / len
    val px = -uy
    val py = ux

    val tip = Offset(center.x + ux * arrowLength * 0.65f, center.y + uy * arrowLength * 0.65f)
    val tail = Offset(center.x - ux * arrowLength * 0.55f, center.y - uy * arrowLength * 0.55f)
    val wingL = Offset(tip.x - ux * arrowLength * 0.45f + px * arrowLength * 0.36f, tip.y - uy * arrowLength * 0.45f + py * arrowLength * 0.36f)
    val wingR = Offset(tip.x - ux * arrowLength * 0.45f - px * arrowLength * 0.36f, tip.y - uy * arrowLength * 0.45f - py * arrowLength * 0.36f)

    val stroke = Stroke(width = arrowLength * 0.24f, cap = StrokeCap.Round)
    drawLine(color = color, start = tail, end = tip, strokeWidth = stroke.width, cap = StrokeCap.Round)
    drawLine(color = color, start = tip, end = wingL, strokeWidth = stroke.width, cap = StrokeCap.Round)
    drawLine(color = color, start = tip, end = wingR, strokeWidth = stroke.width, cap = StrokeCap.Round)
}

private fun DrawScope.drawSelectableHalo(
    center: Offset,
    color: Color,
    cellSize: Float,
    pulse: Float
) {
    drawCircle(
        color = SelectableGold.copy(alpha = 0.32f + 0.25f * pulse),
        radius = cellSize * (0.42f + 0.08f * pulse),
        center = center
    )
    drawCircle(
        color = SelectableGold,
        radius = cellSize * (0.40f + 0.04f * pulse),
        center = center,
        style = Stroke(width = cellSize * 0.075f)
    )
    drawCircle(
        color = color.copy(alpha = 0.2f),
        radius = cellSize * 0.36f,
        center = center
    )
}

private fun DrawScope.drawCaptureBurst(
    center: Offset,
    color: Color,
    cellSize: Float,
    pulse: Float
) {
    drawCircle(
        color = SelectableGold.copy(alpha = 0.55f),
        radius = cellSize * (0.55f + 0.2f * pulse),
        center = center
    )
    drawCircle(
        color = color.copy(alpha = 0.7f),
        radius = cellSize * (0.68f + 0.15f * pulse),
        center = center,
        style = Stroke(width = cellSize * 0.09f)
    )
}

private fun DrawScope.drawAnimatingPawn(
    anim: ActiveMoveAnimation,
    cellSize: Float,
    cellCenter: (BoardCoord) -> Offset
) {
    val start = cellCenter(anim.fromCoord)
    val end = cellCenter(anim.toCoord)
    val t = anim.hopFraction.coerceIn(0f, 1f)

    val groundX = start.x + (end.x - start.x) * t
    val groundY = start.y + (end.y - start.y) * t
    val arcHeight = sin(t * PI).toFloat() * cellSize * 0.52f

    drawClassicPawn(
        baseCenter = Offset(groundX, groundY - arcHeight),
        shadowCenter = Offset(groundX, groundY),
        color = anim.color,
        cellSize = cellSize,
        liftFactor = sin(t * PI).toFloat(),
        isHighlighted = true
    )
}

/**
 * Renders a classic German wooden "Mensch ärgere dich nicht" Kegel pawn with grounded shadow,
 * tapered glossy lacquered body, spherical wooden head, and bright specular reflection.
 */
private fun DrawScope.drawClassicPawn(
    baseCenter: Offset,
    shadowCenter: Offset,
    color: PlayerColor,
    cellSize: Float,
    liftFactor: Float,
    isHighlighted: Boolean
) {
    val baseRadius = cellSize * 0.30f
    val pawnHeight = cellSize * 0.76f
    val shadowScale = (1f - liftFactor * 0.25f).coerceIn(0.65f, 1f)

    // Grounded elliptical shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.26f * shadowScale),
        topLeft = Offset(
            shadowCenter.x - baseRadius * 1.05f * shadowScale,
            shadowCenter.y - baseRadius * 0.35f * shadowScale + cellSize * 0.08f
        ),
        size = Size(
            baseRadius * 2.1f * shadowScale,
            baseRadius * 0.9f * shadowScale
        )
    )

    val footY = baseCenter.y + cellSize * 0.14f
    val neckY = footY - pawnHeight * 0.58f
    val headCenter = Offset(baseCenter.x, footY - pawnHeight * 0.75f)
    val headRadius = cellSize * 0.195f

    // Tapered classic Kegel body path
    val bodyPath = Path().apply {
        moveTo(baseCenter.x - baseRadius, footY)
        cubicTo(
            baseCenter.x - baseRadius * 0.95f, footY - pawnHeight * 0.24f,
            baseCenter.x - headRadius * 0.78f, neckY + pawnHeight * 0.14f,
            baseCenter.x - headRadius * 0.58f, neckY
        )
        lineTo(baseCenter.x + headRadius * 0.58f, neckY)
        cubicTo(
            baseCenter.x + headRadius * 0.78f, neckY + pawnHeight * 0.14f,
            baseCenter.x + baseRadius * 0.95f, footY - pawnHeight * 0.24f,
            baseCenter.x + baseRadius, footY
        )
        quadraticTo(
            baseCenter.x, footY + baseRadius * 0.34f,
            baseCenter.x - baseRadius, footY
        )
        close()
    }

    val bodyBrush = Brush.horizontalGradient(
        colors = listOf(color.lightColor, color.primaryColor, color.darkColor),
        startX = baseCenter.x - baseRadius,
        endX = baseCenter.x + baseRadius
    )
    drawPath(path = bodyPath, brush = bodyBrush)

    // Crisp rim outline for contrast on colored squares
    val outlineColor = if (isHighlighted) Color.White else color.darkColor.copy(alpha = 0.85f)
    drawPath(
        path = bodyPath,
        color = outlineColor,
        style = Stroke(width = if (isHighlighted) cellSize * 0.055f else cellSize * 0.032f)
    )

    // Body glossy specular streak
    val shinePath = Path().apply {
        moveTo(baseCenter.x - baseRadius * 0.46f, footY - pawnHeight * 0.08f)
        quadraticTo(
            baseCenter.x - baseRadius * 0.34f, footY - pawnHeight * 0.30f,
            baseCenter.x - headRadius * 0.28f, neckY + pawnHeight * 0.06f
        )
    }
    drawPath(
        path = shinePath,
        color = Color.White.copy(alpha = 0.42f),
        style = Stroke(width = cellSize * 0.055f, cap = StrokeCap.Round)
    )

    // Spherical wooden head
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.lightColor, color.primaryColor, color.darkColor),
            center = Offset(headCenter.x - headRadius * 0.32f, headCenter.y - headRadius * 0.32f),
            radius = headRadius * 1.4f
        ),
        radius = headRadius,
        center = headCenter
    )
    drawCircle(
        color = outlineColor,
        radius = headRadius,
        center = headCenter,
        style = Stroke(width = if (isHighlighted) cellSize * 0.05f else cellSize * 0.03f)
    )

    // Bright lacquer specular dot on head
    drawCircle(
        color = Color.White.copy(alpha = 0.68f),
        radius = headRadius * 0.26f,
        center = Offset(headCenter.x - headRadius * 0.32f, headCenter.y - headRadius * 0.32f)
    )
}
