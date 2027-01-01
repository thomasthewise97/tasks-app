package app.tasks

import app.tasks.domain.Priority
import app.tasks.domain.RepeatKind
import app.tasks.domain.TickTickCsv
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class TickTickCsvTest {
    private val csv = checkNotNull(javaClass.classLoader!!.getResource("ticktick-backup-sample.csv")).readText()

    @Test
    fun mapsFoldersListsTasksRemindersRepeatsAndCompletion() {
        val plan = TickTickCsv.map(TickTickCsv.parse(csv), ZoneId.of("America/Chicago"))
        assertThat(plan.categories).contains("Personal")
        assertThat(plan.lists).contains("Personal" to "Home")
        assertThat(plan.lists.map { it.second }).contains("Inbox")

        val milk = plan.tasks.first { it.title == "Buy oat milk" }
        assertThat(milk.listName).isEqualTo("Home")
        assertThat(milk.folderName).isEqualTo("Personal")
        assertThat(milk.priority).isEqualTo(Priority.HIGH)
        assertThat(milk.dueDate).isEqualTo(LocalDate.of(2026, 4, 2))
        assertThat(milk.reminders.map { it.minutesBefore }).contains(15)
        assertThat(milk.tags).containsExactly("errand")
        assertThat(milk.repeat.kind).isEqualTo(RepeatKind.WEEKLY)

        val checklist = plan.tasks.first { it.title == "Pack bag" }
        assertThat(checklist.checklist.map { it.title }).containsExactly("Passport", "Charger").inOrder()
        assertThat(checklist.checklist.first { it.title == "Passport" }.done).isTrue()

        val done = plan.tasks.first { it.title == "File taxes" }
        assertThat(done.completed).isTrue()
        assertThat(done.completedAtEpochMs).isNotNull()

        val child = plan.tasks.first { it.title == "Print boarding pass" }
        assertThat(child.parentSourceId).isEqualTo("t-parent")
    }
}
