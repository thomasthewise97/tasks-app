package app.tasks

import app.tasks.domain.AppLayout
import app.tasks.domain.CalendarMath
import app.tasks.domain.HabitOrder
import app.tasks.domain.TaskSearch
import app.tasks.data.HabitEntity
import app.tasks.data.TaskEntity
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class AppLayoutTest {
    @Test
    fun compactWidthKeepsBottomTabs() {
        assertThat(AppLayout.usesWideLayout(411f)).isFalse()
        assertThat(AppLayout.usesNavigationRail(411f)).isFalse()
        assertThat(AppLayout.usesListDetail(411f)).isFalse()
    }

    @Test
    fun unfoldedTabletWidthUsesRailAndListDetail() {
        assertThat(AppLayout.usesWideLayout(840f)).isTrue()
        assertThat(AppLayout.usesNavigationRail(840f)).isTrue()
        assertThat(AppLayout.usesListDetail(840f)).isTrue()
        assertThat(AppLayout.usesWideLayout(701f)).isTrue()
    }

    @Test
    fun extraBottomPaddingClearsRoundedCorners() {
        assertThat(AppLayout.extraBottomPaddingDp(gestureInsetDp = 16f, cornerSafeDp = 20f)).isEqualTo(36f)
        assertThat(AppLayout.extraBottomPaddingDp(gestureInsetDp = 0f, cornerSafeDp = 20f)).isEqualTo(20f)
    }
}

class TaskSearchTest {
    @Test
    fun findsTitleNotesAndIgnoresBlankQuery() {
        val milk = task("1", "Buy oat milk", "Corner store")
        val plan = task("2", "Write weekly plan", "")
        assertThat(TaskSearch.filter(listOf(milk, plan), "oat").map { it.id }).containsExactly("1")
        assertThat(TaskSearch.filter(listOf(milk, plan), "corner").map { it.id }).containsExactly("1")
        assertThat(TaskSearch.filter(listOf(milk, plan), "  ")).isEmpty()
    }
}

class CalendarMathTest {
    @Test
    fun january2027StartsOnFridayAndMarksDatedTasks() {
        val cells = CalendarMath.monthCells(YearMonth.of(2027, 1))
        assertThat(cells).hasSize(42)
        assertThat(cells.take(5).all { it == null }).isTrue()
        assertThat(cells[5]).isEqualTo(LocalDate.of(2027, 1, 1))
        val tasks = listOf(
            task("a", "Milk", due = LocalDate.of(2027, 1, 1)),
            task("b", "Later", due = LocalDate.of(2027, 1, 3)),
            task("c", "No date", due = null),
        )
        assertThat(CalendarMath.tasksOn(tasks, LocalDate.of(2027, 1, 1)).map { it.id }).containsExactly("a")
        assertThat(CalendarMath.datesWithTasks(tasks)).containsExactly(
            LocalDate.of(2027, 1, 1),
            LocalDate.of(2027, 1, 3),
        )
    }
}

class HabitOrderTest {
    @Test
    fun journalComesFirst() {
        val water = HabitEntity("w", "Water", "DAILY", null, sortOrder = 1)
        val journal = HabitEntity("j", "Journal", "DAILY", null, isJournal = true, sortOrder = 0)
        val walk = HabitEntity("k", "Walk", "DAILY", null, sortOrder = 2)
        assertThat(HabitOrder.visible(listOf(water, walk, journal)).map { it.name })
            .containsExactly("Journal", "Water", "Walk")
            .inOrder()
    }
}

private fun task(id: String, title: String, notes: String = "", due: LocalDate? = null) = TaskEntity(
    id = id,
    listId = "inbox",
    parentId = null,
    title = title,
    notes = notes,
    dueEpochDay = due?.toEpochDay(),
    dueMinuteOfDay = null,
    allDay = true,
    priority = 0,
    repeatRule = "",
    completed = false,
    completedAt = null,
    createdAt = 0,
    sortOrder = 0.0,
)
