package com.example.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class LudoRulesEngineTest {

    @Test
    fun boardGeometry_has40UniqueAdjacentTrackSquares() {
        val track = BoardGeometry.mainTrack
        assertEquals(40, track.size)
        assertEquals(40, track.toSet().size)

        for (i in track.indices) {
            val a = track[i]
            val b = track[(i + 1) % track.size]
            val manhattan = abs(a.col - b.col) + abs(a.row - b.row)
            assertEquals("Step $i -> ${(i + 1) % 40} must be adjacent", 1, manhattan)
        }
    }

    @Test
    fun rollingSix_withAllInHouse_countsAsOneEffectiveAutoChoice() {
        val pieces = (0..3).map { Piece(it, PlayerColor.RED, -1) }
        val moves = LudoRulesEngine.computeLegalMoves(PlayerColor.RED, 6, pieces)
        assertEquals(4, moves.size)
        assertEquals(1, LudoRulesEngine.countEffectiveChoices(moves))
        assertTrue(moves.all { it.fromProgress == -1 && it.toProgress == 0 })
    }

    @Test
    fun startFieldOptional_whenAnotherPieceIsOnBoard_allowsManualChoice() {
        // Piece 0 just entered start square (progress 0), Piece 1 is already at progress 12.
        // Player must be able to choose freely between both pieces (2 effective choices -> Auto waits).
        val pieces = listOf(
            Piece(0, PlayerColor.RED, 0),
            Piece(1, PlayerColor.RED, 12),
            Piece(2, PlayerColor.RED, -1),
            Piece(3, PlayerColor.RED, -1)
        )
        val moves = LudoRulesEngine.computeLegalMoves(PlayerColor.RED, 4, pieces)
        assertEquals(2, moves.size)
        assertTrue(moves.any { it.pieceId == 0 && it.toProgress == 4 })
        assertTrue(moves.any { it.pieceId == 1 && it.toProgress == 16 })
        assertEquals(2, LudoRulesEngine.countEffectiveChoices(moves))
    }

    @Test
    fun startFieldOnlyPieceOnBoard_countsAsOneEffectiveAutoChoice() {
        // Piece 0 is the ONLY piece on the board (freshly entered at progress 0).
        // Only 1 move exists -> Auto automatically moves it off the start square.
        val pieces = listOf(
            Piece(0, PlayerColor.RED, 0),
            Piece(1, PlayerColor.RED, -1),
            Piece(2, PlayerColor.RED, -1),
            Piece(3, PlayerColor.RED, -1)
        )
        val moves = LudoRulesEngine.computeLegalMoves(PlayerColor.RED, 4, pieces)
        assertEquals(1, moves.size)
        assertEquals(0, moves.first().pieceId)
        assertEquals(4, moves.first().toProgress)
        assertEquals(1, LudoRulesEngine.countEffectiveChoices(moves))
    }

    @Test
    fun multipleTrackPieces_countsAsMultipleEffectiveAutoChoices() {
        val pieces = listOf(
            Piece(0, PlayerColor.RED, 5),
            Piece(1, PlayerColor.RED, 14),
            Piece(2, PlayerColor.RED, -1),
            Piece(3, PlayerColor.RED, -1)
        )
        val moves = LudoRulesEngine.computeLegalMoves(PlayerColor.RED, 3, pieces)
        assertEquals(2, moves.size)
        assertEquals(2, LudoRulesEngine.countEffectiveChoices(moves))
    }

    @Test
    fun captureOpponent_sendsVictimBackToHouse() {
        // RED at progress 8 -> moves 2 -> progress 10 (global track 10 == BLUE start index 10!)
        val pieces = listOf(
            Piece(0, PlayerColor.RED, 8),
            Piece(0, PlayerColor.BLUE, 0)
        )
        val moves = LudoRulesEngine.computeLegalMoves(PlayerColor.RED, 2, pieces)
        assertEquals(1, moves.size)
        assertNotNull(moves.first().capturedPiece)
        assertEquals(PlayerColor.BLUE, moves.first().capturedPiece?.color)

        val updated = LudoRulesEngine.applyMove(pieces, PlayerColor.RED, moves.first())
        val bluePiece = updated.first { it.color == PlayerColor.BLUE }
        assertEquals(-1, bluePiece.progress)
    }

    @Test
    fun finishLane_cannotJumpOverOwnPieceOrOvershoot() {
        val pieces = listOf(
            Piece(0, PlayerColor.RED, 39),
            Piece(1, PlayerColor.RED, 41),
            Piece(2, PlayerColor.RED, -1),
            Piece(3, PlayerColor.RED, -1)
        )
        // Rolling 3 from 39 would jump over own piece at 41 -> illegal!
        val movesOn3 = LudoRulesEngine.computeLegalMoves(PlayerColor.RED, 3, pieces)
        assertTrue(movesOn3.none { it.pieceId == 0 })

        // Rolling 1 from 39 -> lands on 40 -> legal!
        val movesOn1 = LudoRulesEngine.computeLegalMoves(PlayerColor.RED, 1, pieces)
        assertTrue(movesOn1.any { it.pieceId == 0 && it.toProgress == 40 })

        // Rolling 4 from 41 -> target 45 > 43 -> illegal!
        val movesOn4 = LudoRulesEngine.computeLegalMoves(PlayerColor.RED, 4, pieces)
        assertTrue(movesOn4.none { it.pieceId == 1 })
    }

    @Test
    fun winDetection_requiresAllFourPiecesInFinishLane() {
        val almostWon = listOf(
            Piece(0, PlayerColor.GREEN, 40),
            Piece(1, PlayerColor.GREEN, 41),
            Piece(2, PlayerColor.GREEN, 42),
            Piece(3, PlayerColor.GREEN, 39)
        )
        assertFalse(LudoRulesEngine.hasPlayerWon(PlayerColor.GREEN, almostWon))

        val won = listOf(
            Piece(0, PlayerColor.GREEN, 40),
            Piece(1, PlayerColor.GREEN, 41),
            Piece(2, PlayerColor.GREEN, 42),
            Piece(3, PlayerColor.GREEN, 43)
        )
        assertTrue(LudoRulesEngine.hasPlayerWon(PlayerColor.GREEN, won))
    }
}
