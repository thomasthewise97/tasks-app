package app.tasks

import app.tasks.domain.DueSpec
import app.tasks.domain.ReminderMath
import app.tasks.domain.SnoozeChoice
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderMathTest {
    private val zone = ZoneId.of("America/Chicago")

    @Test
    fun timedTaskFiresFifteenMinutesBefore() {
        val due = DueSpec(LocalDate.of(2026, 5, 2), LocalTime.of(14, 30), allDay = false)
        val fire = ReminderMath.fireAt(due, minutesBefore = 15, zone = zone)
        assertThat(fire).isEqualTo(ZonedDateTime.of(2026, 5, 2, 14, 15, 0, 0, zone))
    }

    @Test
    fun allDayTaskDefaultsToNineAm() {
        val due = DueSpec(LocalDate.of(2026, 5, 2), time = null, allDay = true)
        val fire = ReminderMath.fireAt(due, minutesBefore = 0, zone = zone)
        assertThat(fire).isEqualTo(ZonedDateTime.of(2026, 5, 2, 9, 0, 0, 0, zone))
    }

    @Test
    fun parsesTickTickDurationsAndTriggers() {
        val parsed = ReminderMath.parseTickTickReminderField("TRIGGER:-PT15M;-PT1H;PT0S")
        assertThat(parsed.map { it.minutesBefore }).containsExactly(15, 60, 0).inOrder()
    }

    @Test
    fun snoozeChoicesMoveFromNow() {
        val now = ZonedDateTime.of(2026, 5, 2, 10, 0, 0, 0, zone)
        assertThat(ReminderMath.snoozeUntil(now, SnoozeChoice.MINUTES_15)).isEqualTo(now.plusMinutes(15))
        assertThat(ReminderMath.snoozeUntil(now, SnoozeChoice.HOUR_1)).isEqualTo(now.plusHours(1))
        assertThat(ReminderMath.snoozeUntil(now, SnoozeChoice.TOMORROW))
            .isEqualTo(ZonedDateTime.of(2026, 5, 3, 9, 0, 0, 0, zone))
    }
}
