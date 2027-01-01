package app.tasks.domain

import java.time.LocalDate

object HabitStreaks {
    fun currentStreak(
        schedule: HabitSchedule,
        completedDates: Set<LocalDate>,
        today: LocalDate,
    ): Int {
        var cursor = today
        if (!completedDates.contains(today) && schedule.isScheduled(today)) {
            cursor = previousScheduled(schedule, today) ?: return 0
        } else if (!schedule.isScheduled(today)) {
            cursor = previousScheduled(schedule, today.plusDays(1)) ?: return 0
        }
        var streak = 0
        var guard = 0
        while (guard < 4000) {
            if (!schedule.isScheduled(cursor)) {
                cursor = cursor.minusDays(1)
                guard++
                continue
            }
            if (cursor in completedDates) {
                streak++
                cursor = cursor.minusDays(1)
            } else {
                break
            }
            guard++
        }
        return streak
    }

    fun bestStreak(schedule: HabitSchedule, completedDates: Set<LocalDate>): Int {
        if (completedDates.isEmpty()) return 0
        val start = completedDates.minOrNull() ?: return 0
        val end = completedDates.maxOrNull() ?: return 0
        var best = 0
        var current = 0
        var day = start
        while (!day.isAfter(end)) {
            if (schedule.isScheduled(day)) {
                if (day in completedDates) {
                    current++
                    if (current > best) best = current
                } else {
                    current = 0
                }
            }
            day = day.plusDays(1)
        }
        return best
    }

    private fun previousScheduled(schedule: HabitSchedule, before: LocalDate): LocalDate? {
        var day = before.minusDays(1)
        repeat(14) {
            if (schedule.isScheduled(day)) return day
            day = day.minusDays(1)
        }
        return null
    }
}
