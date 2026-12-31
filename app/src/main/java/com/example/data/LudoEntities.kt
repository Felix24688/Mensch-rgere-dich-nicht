package com.example.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "match_records")
data class MatchRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMillis: Long,
    val durationSeconds: Long,
    val winnerName: String,
    val winnerColorIndex: Int,
    val playerCount: Int,
    val totalTurns: Int,
    val totalCaptures: Int
)

@Entity(
    tableName = "match_participants",
    foreignKeys = [
        ForeignKey(
            entity = MatchRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["matchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["matchId"]), Index(value = ["playerName"])]
)
data class MatchParticipantEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val matchId: Long,
    val playerName: String,
    val colorIndex: Int,
    val isWinner: Boolean,
    val capturesMade: Int,
    val piecesFinished: Int
)

data class MatchWithParticipants(
    @Embedded val match: MatchRecordEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "matchId"
    )
    val participants: List<MatchParticipantEntity>
)

data class PlayerStatSummary(
    val playerName: String,
    val wins: Int,
    val losses: Int,
    val totalGames: Int,
    val totalCaptures: Int,
    val lastColorIndex: Int
) {
    val winRatePercent: Int
        get() = if (totalGames > 0) ((wins * 100f) / totalGames).toInt() else 0
}

data class OverallStatsSummary(
    val totalMatches: Int = 0,
    val avgDurationSeconds: Double = 0.0,
    val totalCaptures: Int = 0
)
