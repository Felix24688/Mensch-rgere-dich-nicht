package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface LudoStatsDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatch(match: MatchRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParticipants(participants: List<MatchParticipantEntity>)

    @Transaction
    suspend fun insertMatchWithParticipants(
        match: MatchRecordEntity,
        participants: List<MatchParticipantEntity>
    ) {
        val matchId = insertMatch(match)
        insertParticipants(participants.map { it.copy(matchId = matchId) })
    }

    @Query(
        """
        SELECT 
            COUNT(*) AS totalMatches,
            COALESCE(AVG(durationSeconds), 0.0) AS avgDurationSeconds,
            COALESCE(SUM(totalCaptures), 0) AS totalCaptures
        FROM match_records
        """
    )
    fun observeOverallStats(): Flow<OverallStatsSummary>

    @Query(
        """
        SELECT 
            playerName AS playerName,
            SUM(CASE WHEN isWinner = 1 THEN 1 ELSE 0 END) AS wins,
            SUM(CASE WHEN isWinner = 0 THEN 1 ELSE 0 END) AS losses,
            COUNT(*) AS totalGames,
            COALESCE(SUM(capturesMade), 0) AS totalCaptures,
            MAX(colorIndex) AS lastColorIndex
        FROM match_participants
        GROUP BY playerName
        ORDER BY wins DESC, totalGames DESC, playerName ASC
        """
    )
    fun observePlayerLeaderboard(): Flow<List<PlayerStatSummary>>

    @Transaction
    @Query("SELECT * FROM match_records ORDER BY timestampMillis DESC LIMIT 25")
    fun observeRecentMatches(): Flow<List<MatchWithParticipants>>

    @Query("SELECT DISTINCT playerName FROM match_participants ORDER BY id DESC LIMIT 12")
    fun observeKnownPlayerNames(): Flow<List<String>>

    @Query("DELETE FROM match_records")
    suspend fun clearAllMatches()
}
