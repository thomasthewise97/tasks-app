package app.tasks

import app.tasks.domain.RepeatKind
import app.tasks.domain.RepeatMath
import app.tasks.domain.RepeatRule
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class RepeatMathTest {
    @Test
    fun dailyAdvancesOneDay() {
        val next = RepeatMath.nextOccurrence(RepeatRule(RepeatKind.DAILY), LocalDate.of(2026, 3, 10))
        assertThat(next).isEqualTo(LocalDate.of(2026, 3, 11))
    }

    @Test
    fun everyNDaysUsesInterval() {
        val next = RepeatMath.nextOccurrence(RepeatRule(RepeatKind.EVERY_N_DAYS, interval = 3), LocalDate.of(2026, 3, 10))
        assertThat(next).isEqualTo(LocalDate.of(2026, 3, 13))
    }

    @Test
    fun weeklyMovesToNextChosenDay() {
        val rule = RepeatRule(RepeatKind.WEEKLY, weekdays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY))
        assertThat(RepeatMath.nextOccurrence(rule, LocalDate.of(2026, 3, 9))).isEqualTo(LocalDate.of(2026, 3, 11))
        assertThat(RepeatMath.nextOccurrence(rule, LocalDate.of(2026, 3, 13))).isEqualTo(LocalDate.of(2026, 3, 16))
    }

    @Test
    fun weeklyIntervalSkipsWeeksAfterLastChosenDay() {
        val rule = RepeatRule(RepeatKind.WEEKLY, interval = 2, weekdays = setOf(DayOfWeek.TUESDAY))
        assertThat(RepeatMath.nextOccurrence(rule, LocalDate.of(2026, 3, 10))).isEqualTo(LocalDate.of(2026, 3, 24))
    }

    @Test
    fun monthlyClampsToEndOfMonth() {
        val rule = RepeatRule(RepeatKind.MONTHLY, monthDay = 31)
        assertThat(RepeatMath.nextOccurrence(rule, LocalDate.of(2026, 1, 31))).isEqualTo(LocalDate.of(2026, 2, 28))
    }

    @Test
    fun yearlyKeepsMonthAndDay() {
        val next = RepeatMath.nextOccurrence(RepeatRule(RepeatKind.YEARLY), LocalDate.of(2026, 7, 4))
        assertThat(next).isEqualTo(LocalDate.of(2027, 7, 4))
    }

    @Test
    fun afterCompletionCountsFromCompletionDate() {
        val rule = RepeatRule(RepeatKind.AFTER_COMPLETION, interval = 2)
        val next = RepeatMath.nextDueAfterCompletion(
            rule,
            currentDue = LocalDate.of(2026, 3, 1),
            completedOn = LocalDate.of(2026, 3, 10),
            today = LocalDate.of(2026, 3, 10),
        )
        assertThat(next).isEqualTo(LocalDate.of(2026, 3, 12))
    }

    @Test
    fun overdueDailyRollsForwardToTodayOrLater() {
        val next = RepeatMath.nextDueAfterCompletion(
            RepeatRule(RepeatKind.DAILY),
            currentDue = LocalDate.of(2026, 3, 1),
            completedOn = LocalDate.of(2026, 3, 10),
            today = LocalDate.of(2026, 3, 10),
        )
        assertThat(next).isEqualTo(LocalDate.of(2026, 3, 10))
    }

    @Test
    fun parsesTickTickWeeklyRule() {
        val rule = RepeatMath.parseTickTickRepeat("FREQ=WEEKLY;INTERVAL=1;WKST=SU;BYDAY=MO,WE,FR")
        assertThat(rule.kind).isEqualTo(RepeatKind.WEEKLY)
        assertThat(rule.weekdays).containsExactly(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
    }

    @Test
    fun parsesEveryNDaysFromDailyInterval() {
        val rule = RepeatMath.parseTickTickRepeat("RRULE:FREQ=DAILY;INTERVAL=4")
        assertThat(rule.kind).isEqualTo(RepeatKind.EVERY_N_DAYS)
        assertThat(rule.interval).isEqualTo(4)
    }
}
