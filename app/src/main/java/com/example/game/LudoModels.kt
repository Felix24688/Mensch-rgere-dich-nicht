package com.example.game

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.PawnBlue
import com.example.ui.theme.PawnBlueDark
import com.example.ui.theme.PawnBlueLight
import com.example.ui.theme.PawnBlueSoft
import com.example.ui.theme.PawnGreen
import com.example.ui.theme.PawnGreenDark
import com.example.ui.theme.PawnGreenLight
import com.example.ui.theme.PawnGreenSoft
import com.example.ui.theme.PawnRed
import com.example.ui.theme.PawnRedDark
import com.example.ui.theme.PawnRedLight
import com.example.ui.theme.PawnRedSoft
import com.example.ui.theme.PawnYellow
import com.example.ui.theme.PawnYellowDark
import com.example.ui.theme.PawnYellowLight
import com.example.ui.theme.PawnYellowSoft

/**
 * Classic 4-seat clockwise order around the 11x11 "Mensch ärgere dich nicht" board.
 * - RED: Bottom-Left corner, enters track at index 0 -> (4, 10)
 * - BLUE: Top-Left corner, enters track at index 10 -> (0, 4)
 * - GREEN: Top-Right corner, enters track at index 20 -> (6, 0)
 * - YELLOW: Bottom-Right corner, enters track at index 30 -> (10, 6)
 */
enum class PlayerColor(
    val seatIndex: Int,
    val startTrackIndex: Int,
    @StringRes val labelRes: Int,
    @StringRes val defaultNameRes: Int,
    val primaryColor: Color,
    val lightColor: Color,
    val darkColor: Color,
    val softColor: Color
) {
    RED(
        seatIndex = 0,
        startTrackIndex = 0,
        labelRes = R.string.color_red,
        defaultNameRes = R.string.default_player_red,
        primaryColor = PawnRed,
        lightColor = PawnRedLight,
        darkColor = PawnRedDark,
        softColor = PawnRedSoft
    ),
    BLUE(
        seatIndex = 1,
        startTrackIndex = 10,
        labelRes = R.string.color_blue,
        defaultNameRes = R.string.default_player_blue,
        primaryColor = PawnBlue,
        lightColor = PawnBlueLight,
        darkColor = PawnBlueDark,
        softColor = PawnBlueSoft
    ),
    GREEN(
        seatIndex = 2,
        startTrackIndex = 20,
        labelRes = R.string.color_green,
        defaultNameRes = R.string.default_player_green,
        primaryColor = PawnGreen,
        lightColor = PawnGreenLight,
        darkColor = PawnGreenDark,
        softColor = PawnGreenSoft
    ),
    YELLOW(
        seatIndex = 3,
        startTrackIndex = 30,
        labelRes = R.string.color_yellow,
        defaultNameRes = R.string.default_player_yellow,
        primaryColor = PawnYellow,
        lightColor = PawnYellowLight,
        darkColor = PawnYellowDark,
        softColor = PawnYellowSoft
    );

    companion object {
        fun fromSeatIndex(index: Int): PlayerColor =
            entries.firstOrNull { it.seatIndex == index } ?: RED
    }
}

data class BoardCoord(val col: Int, val row: Int)

/**
 * Exact 11x11 coordinate geometry of the classic 40-field German "Mensch ärgere dich nicht" board.
 */
object BoardGeometry {
    const val GRID_SIZE = 11
    const val TRACK_LENGTH = 40
    const val FINISH_START = 40
    const val FINISH_END = 43

    val mainTrack: List<BoardCoord> = listOf(
        // 0..9: RED start at bottom-left arm going up, then left arm
        BoardCoord(4, 10), // 0 - RED Start
        BoardCoord(4, 9),  // 1
        BoardCoord(4, 8),  // 2
        BoardCoord(4, 7),  // 3
        BoardCoord(4, 6),  // 4
        BoardCoord(3, 6),  // 5
        BoardCoord(2, 6),  // 6
        BoardCoord(1, 6),  // 7
        BoardCoord(0, 6),  // 8
        BoardCoord(0, 5),  // 9 - Entry turn for BLUE finish lane
        // 10..19: BLUE start at top of left arm going right, then top arm up
        BoardCoord(0, 4),  // 10 - BLUE Start
        BoardCoord(1, 4),  // 11
        BoardCoord(2, 4),  // 12
        BoardCoord(3, 4),  // 13
        BoardCoord(4, 4),  // 14
        BoardCoord(4, 3),  // 15
        BoardCoord(4, 2),  // 16
        BoardCoord(4, 1),  // 17
        BoardCoord(4, 0),  // 18
        BoardCoord(5, 0),  // 19 - Entry turn for GREEN finish lane
        // 20..29: GREEN start at right of top arm going down, then right arm
        BoardCoord(6, 0),  // 20 - GREEN Start
        BoardCoord(6, 1),  // 21
        BoardCoord(6, 2),  // 22
        BoardCoord(6, 3),  // 23
        BoardCoord(6, 4),  // 24
        BoardCoord(7, 4),  // 25
        BoardCoord(8, 4),  // 26
        BoardCoord(9, 4),  // 27
        BoardCoord(10, 4), // 28
        BoardCoord(10, 5), // 29 - Entry turn for YELLOW finish lane
        // 30..39: YELLOW start at bottom of right arm going left, then bottom arm down
        BoardCoord(10, 6), // 30 - YELLOW Start
        BoardCoord(9, 6),  // 31
        BoardCoord(8, 6),  // 32
        BoardCoord(7, 6),  // 33
        BoardCoord(6, 6),  // 34
        BoardCoord(6, 7),  // 35
        BoardCoord(6, 8),  // 36
        BoardCoord(6, 9),  // 37
        BoardCoord(6, 10), // 38
        BoardCoord(5, 10)  // 39 - Entry turn for RED finish lane
    )

    private val houseMap: Map<PlayerColor, List<BoardCoord>> = mapOf(
        PlayerColor.RED to listOf(
            BoardCoord(0, 9), BoardCoord(1, 9),
            BoardCoord(0, 10), BoardCoord(1, 10)
        ),
        PlayerColor.BLUE to listOf(
            BoardCoord(0, 0), BoardCoord(1, 0),
            BoardCoord(0, 1), BoardCoord(1, 1)
        ),
        PlayerColor.GREEN to listOf(
            BoardCoord(9, 0), BoardCoord(10, 0),
            BoardCoord(9, 1), BoardCoord(10, 1)
        ),
        PlayerColor.YELLOW to listOf(
            BoardCoord(9, 9), BoardCoord(10, 9),
            BoardCoord(9, 10), BoardCoord(10, 10)
        )
    )

    private val finishLaneMap: Map<PlayerColor, List<BoardCoord>> = mapOf(
        PlayerColor.RED to listOf(
            BoardCoord(5, 9), BoardCoord(5, 8), BoardCoord(5, 7), BoardCoord(5, 6)
        ),
        PlayerColor.BLUE to listOf(
            BoardCoord(1, 5), BoardCoord(2, 5), BoardCoord(3, 5), BoardCoord(4, 5)
        ),
        PlayerColor.GREEN to listOf(
            BoardCoord(5, 1), BoardCoord(5, 2), BoardCoord(5, 3), BoardCoord(5, 4)
        ),
        PlayerColor.YELLOW to listOf(
            BoardCoord(9, 5), BoardCoord(8, 5), BoardCoord(7, 5), BoardCoord(6, 5)
        )
    )

    fun houseSlots(color: PlayerColor): List<BoardCoord> = houseMap.getValue(color)

    fun finishSlots(color: PlayerColor): List<BoardCoord> = finishLaneMap.getValue(color)

    fun coordForPiece(color: PlayerColor, pieceId: Int, progress: Int): BoardCoord {
        return when {
            progress < 0 -> houseSlots(color)[pieceId.coerceIn(0, 3)]
            progress < TRACK_LENGTH -> {
                val trackIdx = (color.startTrackIndex + progress) % TRACK_LENGTH
                mainTrack[trackIdx]
            }
            else -> {
                val finishIdx = (progress - FINISH_START).coerceIn(0, 3)
                finishSlots(color)[finishIdx]
            }
        }
    }

    fun stepPathCoords(
        color: PlayerColor,
        pieceId: Int,
        fromProgress: Int,
        toProgress: Int
    ): List<BoardCoord> {
        if (fromProgress < 0 && toProgress == 0) {
            return listOf(
                coordForPiece(color, pieceId, -1),
                coordForPiece(color, pieceId, 0)
            )
        }
        val coords = mutableListOf<BoardCoord>()
        for (p in fromProgress..toProgress) {
            coords.add(coordForPiece(color, pieceId, p))
        }
        return coords
    }
}

data class Piece(
    val id: Int,
    val color: PlayerColor,
    val progress: Int = -1
) {
    val isInHouse: Boolean get() = progress == -1
    val isOnTrack: Boolean get() = progress in 0 until BoardGeometry.TRACK_LENGTH
    val isInFinish: Boolean get() = progress in BoardGeometry.FINISH_START..BoardGeometry.FINISH_END

    fun globalTrackIndex(): Int? =
        if (isOnTrack) (color.startTrackIndex + progress) % BoardGeometry.TRACK_LENGTH else null
}

data class Player(
    val color: PlayerColor,
    val name: String,
    val isAutoEnabled: Boolean = false,
    val capturesMade: Int = 0
)

data class PlayerSetupSeat(
    val color: PlayerColor,
    val name: String,
    val isEnabled: Boolean,
    val startWithAuto: Boolean = false
)

data class LegalMove(
    val pieceId: Int,
    val fromProgress: Int,
    val toProgress: Int,
    val capturedPiece: Piece? = null
)

enum class TurnPhase {
    WAITING_FOR_ROLL,
    ROLLING_DICE,
    WAITING_FOR_MOVE,
    ANIMATING_MOVE,
    GAME_OVER
}

sealed interface GameStatusEvent {
    data class WaitingForRoll(val playerName: String) : GameStatusEvent
    data class Rolling(val playerName: String) : GameStatusEvent
    data class ChoosePiece(val playerName: String, val isAutoPaused: Boolean) : GameStatusEvent
    data class BonusSix(val playerName: String) : GameStatusEvent
    data class NoMovesAvailable(val playerName: String) : GameStatusEvent
    data class Captured(val attackerName: String, val victimName: String) : GameStatusEvent
    data class EnteredBoard(val playerName: String) : GameStatusEvent
    data class ReachedFinish(val playerName: String) : GameStatusEvent
    data class Winner(val playerName: String) : GameStatusEvent
}

data class MoveHistoryEntry(
    val id: Long,
    val text: String,
    val playerColor: PlayerColor,
    val isAutoAction: Boolean = false
)

data class ActiveMoveAnimation(
    val color: PlayerColor,
    val pieceId: Int,
    val fromCoord: BoardCoord,
    val toCoord: BoardCoord,
    val hopFraction: Float
)

data class CaptureFlash(
    val coord: BoardCoord,
    val attackerColor: PlayerColor,
    val eventId: Long
)

data class GameState(
    val isGameActive: Boolean = false,
    val isPaused: Boolean = false,
    val players: List<Player> = emptyList(),
    val pieces: List<Piece> = emptyList(),
    val currentPlayerIndex: Int = 0,
    val turnPhase: TurnPhase = TurnPhase.WAITING_FOR_ROLL,
    val diceValue: Int = 6,
    val legalMoves: List<LegalMove> = emptyList(),
    val statusEvent: GameStatusEvent? = null,
    val moveHistory: List<MoveHistoryEntry> = emptyList(),
    val winner: Player? = null,
    val elapsedSeconds: Long = 0L,
    val totalTurns: Int = 0,
    val totalCaptures: Int = 0,
    val activeAnimation: ActiveMoveAnimation? = null,
    val captureFlash: CaptureFlash? = null,
    val diceRollTriggerId: Long = 0L
) {
    val currentPlayer: Player?
        get() = players.getOrNull(currentPlayerIndex)

    val selectablePieceIds: Set<Int>
        get() = if (turnPhase == TurnPhase.WAITING_FOR_MOVE) {
            legalMoves.map { it.pieceId }.toSet()
        } else {
            emptySet()
        }

    fun finishedCountFor(color: PlayerColor): Int =
        pieces.count { it.color == color && it.isInFinish }
}
