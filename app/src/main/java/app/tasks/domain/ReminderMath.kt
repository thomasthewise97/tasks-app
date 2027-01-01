package app.tasks.domain

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs

data class ParsedReminder(
    val minutesBefore: Int,
    val raw: String,
)

object ReminderMath {
    val ALL_DAY_DEFAULT_TIME: LocalTime = LocalTime.of(9, 0)

    fun dueDateTime(due: DueSpec, zone: ZoneId = ZoneId.systemDefault()): ZonedDateTime? {
        val date = due.date ?: return null
        val time = when {
            due.time != null -> due.time
            else -> ALL_DAY_DEFAULT_TIME
        }
        return LocalDateTime.of(date, time).atZone(zone)
    }

    fun fireAt(
        due: DueSpec,
        minutesBefore: Int,
        zone: ZoneId = ZoneId.systemDefault(),
    ): ZonedDateTime? {
        val dueAt = dueDateTime(due, zone) ?: return null
        return dueAt.minusMinutes(minutesBefore.toLong())
    }

    fun snoozeUntil(now: ZonedDateTime, choice: SnoozeChoice): ZonedDateTime = when (choice) {
        SnoozeChoice.MINUTES_15 -> now.plusMinutes(15)
        SnoozeChoice.HOUR_1 -> now.plusHours(1)
        SnoozeChoice.TOMORROW -> now.toLocalDate().plusDays(1).atTime(ALL_DAY_DEFAULT_TIME).atZone(now.zone)
    }

    fun parseTickTickReminderField(raw: String?): List<ParsedReminder> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(';', ',', '\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { parseOne(it) }
    }

    fun parseOne(token: String): ParsedReminder? {
        val cleaned = token.trim()
            .removePrefix("TRIGGER:")
            .removePrefix("TRIGGER;")
            .substringAfter(":")
            .ifBlank { token.trim().removePrefix("TRIGGER:") }
        val durationToken = when {
            token.contains("TRIGGER", ignoreCase = true) -> {
                val idx = token.lastIndexOf(':')
                if (idx >= 0) token.substring(idx + 1).trim() else token
            }
            else -> token.trim()
        }
        val minutes = parseIsoMinutes(durationToken) ?: return null
        // TickTick stores "before" as a negative duration. A positive duration
        // after midnight on an all-day task is treated as minutes after midnight
        // by converting to minutes-before relative to the 09:00 default only when
        // the caller asks; here we keep the signed offset as minutesBefore where
        // negative TickTick values become positive minutes-before.
        val minutesBefore = if (durationToken.startsWith("-") || minutes < 0) abs(minutes) else -minutes
        return ParsedReminder(minutesBefore = minutesBefore, raw = token)
    }

    fun parseIsoMinutes(raw: String): Int? {
        val text = raw.trim().uppercase()
        if (text.isEmpty()) return null
        val negative = text.startsWith("-")
        val body = text.removePrefix("-").removePrefix("+")
        if (!body.startsWith("P")) return null
        val duration = runCatching { Duration.parse(if (negative) "-$body" else body) }.getOrNull()
            ?: parseLoose(body) ?: return null
        val minutes = duration.toMinutes().toInt()
        return if (negative && minutes > 0) -minutes else minutes
    }

    private fun parseLoose(body: String): Duration? {
        // Duration.parse requires T when time parts exist; TickTick sometimes writes P0DT9H0M0S.
        return runCatching { Duration.parse(body) }.getOrNull()
    }

    fun habitFireAt(date: LocalDate, time: LocalTime, zone: ZoneId = ZoneId.systemDefault()): ZonedDateTime =
        date.atTime(time).atZone(zone)
}

enum class SnoozeChoice { MINUTES_15, HOUR_1, TOMORROW }
