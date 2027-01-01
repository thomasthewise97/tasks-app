package app.tasks.domain

import app.tasks.data.HabitEntity

object HabitOrder {
    fun visible(habits: List<HabitEntity>): List<HabitEntity> =
        habits.filter { !it.archived }
            .sortedWith(compareByDescending<HabitEntity> { it.isJournal }.thenBy { it.sortOrder }.thenBy { it.name })
}
