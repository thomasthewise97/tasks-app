package app.tasks.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val sortOrder: Int,
    val archived: Boolean = false,
)

@Entity(tableName = "lists", indices = [Index("categoryId")])
data class ListEntity(
    @PrimaryKey val id: String,
    val categoryId: String?,
    val name: String,
    val sortOrder: Int,
    val archived: Boolean = false,
    val isInbox: Boolean = false,
)

@Entity(tableName = "tasks", indices = [Index("listId"), Index("parentId"), Index("dueEpochDay")])
data class TaskEntity(
    @PrimaryKey val id: String,
    val listId: String,
    val parentId: String?,
    val title: String,
    val notes: String,
    val dueEpochDay: Long?,
    val dueMinuteOfDay: Int?,
    val allDay: Boolean,
    val priority: Int,
    val repeatRule: String,
    val completed: Boolean,
    val completedAt: Long?,
    val createdAt: Long,
    val sortOrder: Double,
    val sourceId: String? = null,
)

@Entity(tableName = "reminders", indices = [Index("taskId")])
data class ReminderEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val minutesBefore: Int,
    val snoozedUntil: Long? = null,
)

@Entity(tableName = "checklist_items", indices = [Index("taskId")])
data class ChecklistItemEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val title: String,
    val done: Boolean,
    val sortOrder: Int,
)

@Entity(tableName = "tags")
data class TagEntity(
    @PrimaryKey val id: String,
    val name: String,
)

@Entity(tableName = "task_tags", primaryKeys = ["taskId", "tagId"])
data class TaskTagEntity(
    val taskId: String,
    val tagId: String,
)

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey val id: String,
    val name: String,
    val schedule: String,
    val reminderMinuteOfDay: Int?,
    val archived: Boolean = false,
    val isJournal: Boolean = false,
    val sortOrder: Int = 0,
)

@Entity(tableName = "habit_checkins", indices = [Index(value = ["habitId", "epochDay"], unique = true)])
data class HabitCheckInEntity(
    @PrimaryKey val id: String,
    val habitId: String,
    val epochDay: Long,
    val completed: Boolean,
    val logText: String,
    val checkedAt: Long,
)

@Entity(tableName = "completions", indices = [Index("taskId"), Index("completedAt")])
data class CompletionEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val listId: String,
    val title: String,
    val completedAt: Long,
    val dueEpochDay: Long?,
)
