package app.tasks

import app.tasks.backup.BackupJson
import app.tasks.data.Snapshot
import app.tasks.domain.HabitSchedule
import app.tasks.domain.HabitStreaks
import app.tasks.domain.HabitXlsx
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class HabitAndBackupTest {
    @Test
    fun streakCountsConsecutiveScheduledDays() {
        val today = LocalDate.of(2026, 4, 3)
        val dates = setOf(today, today.minusDays(1), today.minusDays(2))
        assertThat(HabitStreaks.currentStreak(HabitSchedule(), dates, today)).isEqualTo(3)
    }

    @Test
    fun parsesSyntheticHabitWorkbook() {
        val bytes = checkNotNull(javaClass.classLoader!!.getResource("habits-sample.xlsx")).readBytes()
        val habits = HabitXlsx.parse(bytes)
        assertThat(habits).hasSize(1)
        assertThat(habits[0].name).isEqualTo("Journal")
        assertThat(habits[0].logs.map { it.date }).contains(LocalDate.of(2026, 1, 2))
        assertThat(habits[0].logs.first { it.date == LocalDate.of(2026, 1, 2) }.log).contains("Quiet morning")
    }

    @Test
    fun backupRoundTripKeepsVersion() {
        val json = BackupJson.encode(
            Snapshot(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList()),
            "2026-04-01T00:00:00Z",
        )
        assertThat(json).contains("\"format\": \"tasks-backup\"")
        assertThat(json).contains("\"version\": 1")
        val decoded = BackupJson.decode(json)
        assertThat(decoded.tasks).isEmpty()
    }
}
