package app.tasks.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

enum class Priority(val tickTickValue: Int, val label: String) {
    NONE(0, "None"),
    LOW(1, "Low"),
    MEDIUM(3, "Medium"),
    HIGH(5, "High");

    companion object {
        fun fromTickTick(value: Int): Priority = when (value) {
            5 -> HIGH
            3 -> MEDIUM
            1 -> LOW
            else -> NONE
        }

        fun fromStorage(value: Int): Priority = entries.firstOrNull { it.tickTickValue == value } ?: NONE
    }
}

enum class RepeatKind {
    NONE,
    DAILY,
    WEEKLY,
    MONTHLY,
    YEARLY,
    EVERY_N_DAYS,
    AFTER_COMPLETION,
}

data class RepeatRule(
    val kind: RepeatKind = RepeatKind.NONE,
    val interval: Int = 1,
    val weekdays: Set<DayOfWeek> = emptySet(),
    val monthDay: Int? = null,
) {
    val isRepeating: Boolean get() = kind != RepeatKind.NONE

    fun encode(): String {
        if (!isRepeating) return ""
        val days = weekdays.sortedBy { it.value }.joinToString(",") { it.name.take(2) }
        return listOf(kind.name, interval.toString(), days, monthDay?.toString().orEmpty()).joinToString("|")
    }

    companion object {
        fun decode(raw: String?): RepeatRule {
            if (raw.isNullOrBlank()) return RepeatRule()
            val parts = raw.split("|")
            val kind = runCatching { RepeatKind.valueOf(parts[0]) }.getOrDefault(RepeatKind.NONE)
            val interval = parts.getOrNull(1)?.toIntOrNull()?.coerceAtLeast(1) ?: 1
            val weekdays = parts.getOrNull(2)
                ?.split(",")
                ?.mapNotNull { token -> weekdayFromToken(token) }
                ?.toSet()
                .orEmpty()
            val monthDay = parts.getOrNull(3)?.toIntOrNull()
            return RepeatRule(kind, interval, weekdays, monthDay)
        }

        fun weekdayFromToken(token: String): DayOfWeek? {
            val t = token.trim().uppercase()
            return when (t) {
                "MO", "MON", "MONDAY" -> DayOfWeek.MONDAY
                "TU", "TUE", "TUESDAY" -> DayOfWeek.TUESDAY
                "WE", "WED", "WEDNESDAY" -> DayOfWeek.WEDNESDAY
                "TH", "THU", "THURSDAY" -> DayOfWeek.THURSDAY
                "FR", "FRI", "FRIDAY" -> DayOfWeek.FRIDAY
                "SA", "SAT", "SATURDAY" -> DayOfWeek.SATURDAY
                "SU", "SUN", "SUNDAY" -> DayOfWeek.SUNDAY
                else -> null
            }
        }
    }
}

data class DueSpec(
    val date: LocalDate?,
    val time: LocalTime? = null,
    val allDay: Boolean = true,
)

enum class SmartView { TODAY, NEXT_7, ALL, INBOX, COMPLETED }

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class HabitSchedule(
    val daily: Boolean = true,
    val weekdays: Set<DayOfWeek> = emptySet(),
) {
    fun isScheduled(date: LocalDate): Boolean =
        daily || weekdays.isEmpty() || date.dayOfWeek in weekdays

    fun encode(): String =
        if (daily || weekdays.isEmpty()) "DAILY" else weekdays.sortedBy { it.value }.joinToString(",") { it.name }

    companion object {
        fun decode(raw: String?): HabitSchedule {
            if (raw.isNullOrBlank() || raw == "DAILY") return HabitSchedule(daily = true)
            val days = raw.split(",").mapNotNull { RepeatRule.weekdayFromToken(it) }.toSet()
            return if (days.isEmpty()) HabitSchedule(daily = true) else HabitSchedule(daily = false, weekdays = days)
        }
    }
}
