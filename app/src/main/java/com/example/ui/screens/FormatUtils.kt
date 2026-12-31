package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.game.GameStatusEvent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

fun formatDurationClock(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val hours = safe / 3600L
    val minutes = (safe % 3600L) / 60L
    val seconds = safe % 60L
    return if (hours > 0L) {
        String.format(Locale.GERMANY, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.GERMANY, "%02d:%02d", minutes, seconds)
    }
}

fun formatAverageDurationLabel(avgSeconds: Double): String {
    val rounded = avgSeconds.roundToLong().coerceAtLeast(0L)
    if (rounded == 0L) return "–"
    val minutes = rounded / 60L
    val seconds = rounded % 60L
    return when {
        minutes == 0L -> "${seconds} Sek."
        seconds == 0L -> "${minutes} Min."
        else -> "${minutes}m ${seconds}s"
    }
}

fun formatMatchTimestamp(timestampMillis: Long): String {
    val formatter = SimpleDateFormat("dd.MM.yyyy, HH:mm", Locale.GERMANY)
    return formatter.format(Date(timestampMillis))
}

@Composable
fun formatGameStatusEvent(event: GameStatusEvent?): String {
    return when (event) {
        null -> ""
        is GameStatusEvent.WaitingForRoll -> {
            stringResource(R.string.game_turn_roll, event.playerName)
        }
        is GameStatusEvent.Rolling -> stringResource(R.string.game_rolling)
        is GameStatusEvent.ChoosePiece -> {
            if (event.isAutoPaused) {
                stringResource(R.string.game_turn_auto_choose, event.playerName)
            } else {
                stringResource(R.string.game_turn_choose_piece, event.playerName)
            }
        }
        is GameStatusEvent.BonusSix -> stringResource(R.string.game_turn_bonus_six, event.playerName)
        is GameStatusEvent.NoMovesAvailable -> stringResource(R.string.game_turn_no_moves)
        is GameStatusEvent.Captured -> stringResource(R.string.game_turn_captured, event.attackerName, event.victimName)
        is GameStatusEvent.EnteredBoard -> stringResource(R.string.game_turn_entered_board, event.playerName)
        is GameStatusEvent.ReachedFinish -> stringResource(R.string.game_turn_reached_home, event.playerName)
        is GameStatusEvent.Winner -> stringResource(R.string.victory_winner_message, event.playerName)
    }
}
