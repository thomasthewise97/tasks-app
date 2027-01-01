package app.tasks.domain

import app.tasks.data.TaskEntity
import java.time.LocalDate
import java.time.YearMonth

object CalendarMath {
    fun monthCells(month: YearMonth): List<LocalDate?> {
        val first = month.atDay(1)
        val lead = first.dayOfWeek.value % 7
        val days = (1..month.lengthOfMonth()).map { month.atDay(it) }
        val cells = MutableList<LocalDate?>(lead) { null }
        cells.addAll(days)
        while (cells.size < 42) cells.add(null)
        return cells
    }

    fun tasksOn(tasks: List<TaskEntity>, date: LocalDate): List<TaskEntity> =
        tasks.filter { !it.completed && it.dueEpochDay == date.toEpochDay() }
            .sortedWith(compareBy<TaskEntity> { it.dueMinuteOfDay ?: Int.MAX_VALUE }.thenByDescending { it.priority })

    fun datesWithTasks(tasks: List<TaskEntity>): Set<LocalDate> =
        tasks.filter { !it.completed && it.dueEpochDay != null }
            .map { LocalDate.ofEpochDay(it.dueEpochDay!!) }
            .toSet()
}
