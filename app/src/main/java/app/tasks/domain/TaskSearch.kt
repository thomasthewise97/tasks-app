package app.tasks.domain

import app.tasks.data.TaskEntity

object TaskSearch {
    fun filter(tasks: List<TaskEntity>, query: String): List<TaskEntity> {
        val needle = query.trim()
        if (needle.isEmpty()) return emptyList()
        return tasks.filter { task ->
            task.title.contains(needle, ignoreCase = true) ||
                task.notes.contains(needle, ignoreCase = true)
        }
    }
}
