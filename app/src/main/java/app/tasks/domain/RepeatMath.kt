package app.tasks.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

object RepeatMath {
    /**
     * Next due date after completing an occurrence.
     *
     * Due-date based rules advance from [currentDue]. After-completion rules
     * advance from [completedOn]. If the computed date is still before
     * [today], calendar rules keep advancing so an overdue repeating task
     * lands on today or later.
     */
    fun nextDueAfterCompletion(
        rule: RepeatRule,
        currentDue: LocalDate?,
        completedOn: LocalDate,
        today: LocalDate = completedOn,
    ): LocalDate? {
        if (!rule.isRepeating) return null
        val start = when (rule.kind) {
            RepeatKind.AFTER_COMPLETION -> completedOn
            else -> currentDue ?: completedOn
        }
        var next = nextOccurrence(rule, start) ?: return null
        if (rule.kind != RepeatKind.AFTER_COMPLETION) {
            var guard = 0
            while (next.isBefore(today) && guard < 400) {
                next = nextOccurrence(rule, next) ?: return next
                guard++
            }
        }
        return next
    }

    fun nextOccurrence(rule: RepeatRule, from: LocalDate): LocalDate? {
        val interval = rule.interval.coerceAtLeast(1)
        return when (rule.kind) {
            RepeatKind.NONE -> null
            RepeatKind.DAILY, RepeatKind.EVERY_N_DAYS, RepeatKind.AFTER_COMPLETION ->
                from.plusDays(interval.toLong())
            RepeatKind.WEEKLY -> nextWeekly(from, rule.weekdays.ifEmpty { setOf(from.dayOfWeek) }, interval)
            RepeatKind.MONTHLY -> nextMonthly(from, interval, rule.monthDay ?: from.dayOfMonth)
            RepeatKind.YEARLY -> nextYearly(from, interval)
        }
    }

    fun parseTickTickRepeat(raw: String?): RepeatRule {
        if (raw.isNullOrBlank()) return RepeatRule()
        val text = raw.trim()
        val afterCompletion = text.contains("TT_COMPLETED", ignoreCase = true) ||
            text.contains("REPEATFROM=1", ignoreCase = true) ||
            text.contains("AFTER_COMPLETION", ignoreCase = true)
        val body = text
            .removePrefix("RRULE:")
            .removePrefix("rrule:")
            .substringBefore("\n")
            .trim()
        if (body.startsWith("ERULE:", ignoreCase = true)) {
            return RepeatRule()
        }
        val fields = body.split(";")
            .mapNotNull { part ->
                val idx = part.indexOf('=')
                if (idx <= 0) null else part.substring(0, idx).uppercase() to part.substring(idx + 1)
            }
            .toMap()
        val freq = fields["FREQ"]?.uppercase() ?: return RepeatRule()
        val interval = fields["INTERVAL"]?.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val byDay = fields["BYDAY"]
            ?.split(",")
            ?.mapNotNull { RepeatRule.weekdayFromToken(it.takeLast(2).ifBlank { it }) }
            ?.toSet()
            .orEmpty()
        val monthDay = fields["BYMONTHDAY"]?.split(",")?.firstOrNull()?.toIntOrNull()
        val kind = when {
            afterCompletion -> RepeatKind.AFTER_COMPLETION
            freq == "DAILY" && interval > 1 -> RepeatKind.EVERY_N_DAYS
            freq == "DAILY" -> RepeatKind.DAILY
            freq == "WEEKLY" -> RepeatKind.WEEKLY
            freq == "MONTHLY" -> RepeatKind.MONTHLY
            freq == "YEARLY" -> RepeatKind.YEARLY
            else -> RepeatKind.NONE
        }
        return RepeatRule(kind = kind, interval = interval, weekdays = byDay, monthDay = monthDay)
    }

    private fun nextWeekly(from: LocalDate, days: Set<DayOfWeek>, interval: Int): LocalDate {
        val ordered = days.sortedBy { it.value }
        val laterThisWeek = ordered.firstOrNull { it.value > from.dayOfWeek.value }
        if (laterThisWeek != null) {
            return from.with(TemporalAdjusters.next(laterThisWeek))
        }
        val first = ordered.first()
        val weekStart = from.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return weekStart.plusWeeks(interval.toLong()).with(TemporalAdjusters.nextOrSame(first))
    }

    private fun nextMonthly(from: LocalDate, interval: Int, monthDay: Int): LocalDate {
        val targetMonth = YearMonth.from(from).plusMonths(interval.toLong())
        val day = monthDay.coerceIn(1, targetMonth.lengthOfMonth())
        return targetMonth.atDay(day)
    }

    private fun nextYearly(from: LocalDate, interval: Int): LocalDate {
        val year = from.year + interval
        val month = from.month
        val maxDay = YearMonth.of(year, month).lengthOfMonth()
        return LocalDate.of(year, month, from.dayOfMonth.coerceAtMost(maxDay))
    }
}
