package com.example.game

/**
 * Pure, deterministic rules engine for classic German "Mensch ärgere dich nicht".
 */
object LudoRulesEngine {

    /**
     * Creates the initial 4 pieces in the house (progress = -1) for each active player.
     */
    fun createInitialPieces(players: List<Player>): List<Piece> {
        return players.flatMap { player ->
            (0 until 4).map { pieceIndex ->
                Piece(id = pieceIndex, color = player.color, progress = -1)
            }
        }
    }

    /**
     * Computes all legal moves for [playerColor] given [diceValue] and current [allPieces].
     * Enforces:
     * 1. Rolling 6 brings a piece out from the house if the start square (progress 0) is free of own pieces.
     * 2. Leaving the start square is NOT mandatory when another own piece is also movable on the board —
     *    the player decides manually which piece to move. If the freshly entered piece is the ONLY
     *    movable piece, only 1 move is returned and Auto executes it automatically.
     * 3. Cannot land on own piece anywhere; cannot jump over own pieces inside the finish lane (40..43).
     * 4. Must roll exact number to enter or advance inside finish lane (max progress 43).
     * 5. Landing on an opponent on the outer track (0..39) captures that opponent.
     */
    fun computeLegalMoves(
        playerColor: PlayerColor,
        diceValue: Int,
        allPieces: List<Piece>
    ): List<LegalMove> {
        val ownPieces = allPieces.filter { it.color == playerColor }
        val hasPieceInHouse = ownPieces.any { it.isInHouse }
        val ownPieceOnStart = ownPieces.firstOrNull { it.progress == 0 }

        // Rule 1: Rolled 6 with pieces in house & start square free of own pieces -> enter board
        if (diceValue == 6 && hasPieceInHouse && ownPieceOnStart == null) {
            val opponentOnStart = findOpponentAtTrackIndex(
                trackIndex = playerColor.startTrackIndex,
                movingColor = playerColor,
                allPieces = allPieces
            )
            return ownPieces
                .filter { it.isInHouse }
                .map { housePiece ->
                    LegalMove(
                        pieceId = housePiece.id,
                        fromProgress = -1,
                        toProgress = 0,
                        capturedPiece = opponentOnStart
                    )
                }
        }

        // General moves across all pieces on track or in finish lane
        // (Including a piece sitting on progress == 0 alongside any other movable pieces!)
        return ownPieces.mapNotNull { piece ->
            computeMoveForSinglePiece(
                piece = piece,
                diceValue = diceValue,
                ownPieces = ownPieces,
                allPieces = allPieces
            )
        }
    }

    /**
     * Counts distinct effective choices for Auto-mode:
     * Multiple pieces inside the house moving to progress 0 represent 1 identical move.
     */
    fun countEffectiveChoices(legalMoves: List<LegalMove>): Int {
        if (legalMoves.isEmpty()) return 0
        return legalMoves.distinctBy { it.fromProgress to it.toProgress }.size
    }

    /**
     * Applies [move] for [playerColor], returning the updated piece list.
     * Captured opponent pieces are returned to their house (progress = -1).
     */
    fun applyMove(
        allPieces: List<Piece>,
        playerColor: PlayerColor,
        move: LegalMove
    ): List<Piece> {
        return allPieces.map { piece ->
            when {
                piece.color == playerColor && piece.id == move.pieceId -> {
                    piece.copy(progress = move.toProgress)
                }
                move.capturedPiece != null &&
                    piece.color == move.capturedPiece.color &&
                    piece.id == move.capturedPiece.id -> {
                    piece.copy(progress = -1)
                }
                else -> piece
            }
        }
    }

    fun hasPlayerWon(playerColor: PlayerColor, allPieces: List<Piece>): Boolean {
        val ownPieces = allPieces.filter { it.color == playerColor }
        return ownPieces.size == 4 && ownPieces.all { it.isInFinish }
    }

    private fun computeMoveForSinglePiece(
        piece: Piece,
        diceValue: Int,
        ownPieces: List<Piece>,
        allPieces: List<Piece>
    ): LegalMove? {
        if (piece.isInHouse) {
            if (diceValue != 6) return null
            val startBlockedByOwn = ownPieces.any { it.progress == 0 }
            if (startBlockedByOwn) return null
            val opponentOnStart = findOpponentAtTrackIndex(
                trackIndex = piece.color.startTrackIndex,
                movingColor = piece.color,
                allPieces = allPieces
            )
            return LegalMove(
                pieceId = piece.id,
                fromProgress = -1,
                toProgress = 0,
                capturedPiece = opponentOnStart
            )
        }

        val targetProgress = piece.progress + diceValue
        if (targetProgress > BoardGeometry.FINISH_END) return null

        // Moving onto outer track
        if (targetProgress < BoardGeometry.TRACK_LENGTH) {
            val ownBlockingTarget = ownPieces.any { it.id != piece.id && it.progress == targetProgress }
            if (ownBlockingTarget) return null

            val targetTrackIndex = (piece.color.startTrackIndex + targetProgress) % BoardGeometry.TRACK_LENGTH
            val opponentAtTarget = findOpponentAtTrackIndex(
                trackIndex = targetTrackIndex,
                movingColor = piece.color,
                allPieces = allPieces
            )
            return LegalMove(
                pieceId = piece.id,
                fromProgress = piece.progress,
                toProgress = targetProgress,
                capturedPiece = opponentAtTarget
            )
        }

        // Entering or advancing within finish lane (40..43):
        // Cannot land on OR jump over any own piece inside the finish lane.
        val firstFinishStepToCheck = maxOf(BoardGeometry.FINISH_START, piece.progress + 1)
        val blockedInFinish = ownPieces.any { other ->
            other.id != piece.id && other.progress in firstFinishStepToCheck..targetProgress
        }
        if (blockedInFinish) return null

        return LegalMove(
            pieceId = piece.id,
            fromProgress = piece.progress,
            toProgress = targetProgress,
            capturedPiece = null
        )
    }

    private fun findOpponentAtTrackIndex(
        trackIndex: Int,
        movingColor: PlayerColor,
        allPieces: List<Piece>
    ): Piece? {
        return allPieces.firstOrNull { piece ->
            piece.color != movingColor && piece.globalTrackIndex() == trackIndex
        }
    }
}
