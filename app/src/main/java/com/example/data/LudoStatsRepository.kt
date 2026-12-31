package com.example.data

import com.example.game.GameState
import com.example.game.Player
import kotlinx.coroutines.flow.Flow

class LudoStatsRepository(private val statsDao: LudoStatsDao) {

    val overallStats: Flow<OverallStatsSummary> = statsDao.observeOverallStats()
    val playerLeaderboard: Flow<List<PlayerStatSummary>> = statsDao.observePlayerLeaderboard()
    val recentMatches: Flow<List<MatchWithParticipants>> = statsDao.observeRecentMatches()
    val knownPlayerNames: Flow<List<String>> = statsDao.observeKnownPlayerNames()

    suspend fun recordCompletedMatch(gameState: GameState, winner: Player) {
        val duration = gameState.elapsedSeconds.coerceAtLeast(1L)
        val match = MatchRecordEntity(
            timestampMillis = System.currentTimeMillis(),
            durationSeconds = duration,
            winnerName = winner.name.trim(),
            winnerColorIndex = winner.color.seatIndex,
            playerCount = gameState.players.size,
            totalTurns = gameState.totalTurns,
            totalCaptures = gameState.totalCaptures
        )
        val participants = gameState.players.map { player ->
            MatchParticipantEntity(
                matchId = 0L,
                playerName = player.name.trim(),
                colorIndex = player.color.seatIndex,
                isWinner = player.color == winner.color,
                capturesMade = player.capturesMade,
                piecesFinished = gameState.finishedCountFor(player.color)
            )
        }
        statsDao.insertMatchWithParticipants(match, participants)
    }

    suspend fun clearAllStats() {
        statsDao.clearAllMatches()
    }
}
