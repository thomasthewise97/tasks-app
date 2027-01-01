package app.tasks.backup

import app.tasks.data.CategoryEntity
import app.tasks.data.ChecklistItemEntity
import app.tasks.data.CompletionEntity
import app.tasks.data.HabitCheckInEntity
import app.tasks.data.HabitEntity
import app.tasks.data.ListEntity
import app.tasks.data.ReminderEntity
import app.tasks.data.Snapshot
import app.tasks.data.TagEntity
import app.tasks.data.TaskEntity
import app.tasks.data.TaskTagEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupFile(
    val format: String = "tasks-backup",
    val version: Int = 1,
    val exportedAt: String,
    val categories: List<CategoryDto> = emptyList(),
    val lists: List<ListDto> = emptyList(),
    val tasks: List<TaskDto> = emptyList(),
    val reminders: List<ReminderDto> = emptyList(),
    val checklistItems: List<ChecklistDto> = emptyList(),
    val tags: List<TagDto> = emptyList(),
    val taskTags: List<TaskTagDto> = emptyList(),
    val habits: List<HabitDto> = emptyList(),
    val habitCheckIns: List<CheckInDto> = emptyList(),
    val completions: List<CompletionDto> = emptyList(),
)

@Serializable data class CategoryDto(val id: String, val name: String, val sortOrder: Int, val archived: Boolean = false)
@Serializable data class ListDto(val id: String, val categoryId: String? = null, val name: String, val sortOrder: Int, val archived: Boolean = false, val isInbox: Boolean = false)
@Serializable data class TaskDto(
    val id: String, val listId: String, val parentId: String? = null, val title: String, val notes: String = "",
    val dueEpochDay: Long? = null, val dueMinuteOfDay: Int? = null, val allDay: Boolean = true, val priority: Int = 0,
    val repeatRule: String = "", val completed: Boolean = false, val completedAt: Long? = null, val createdAt: Long,
    val sortOrder: Double = 0.0, val sourceId: String? = null,
)
@Serializable data class ReminderDto(val id: String, val taskId: String, val minutesBefore: Int, val snoozedUntil: Long? = null)
@Serializable data class ChecklistDto(val id: String, val taskId: String, val title: String, val done: Boolean, val sortOrder: Int)
@Serializable data class TagDto(val id: String, val name: String)
@Serializable data class TaskTagDto(val taskId: String, val tagId: String)
@Serializable data class HabitDto(val id: String, val name: String, val schedule: String, val reminderMinuteOfDay: Int? = null, val archived: Boolean = false, val isJournal: Boolean = false, val sortOrder: Int = 0)
@Serializable data class CheckInDto(val id: String, val habitId: String, val epochDay: Long, val completed: Boolean, val logText: String = "", val checkedAt: Long)
@Serializable data class CompletionDto(val id: String, val taskId: String, val listId: String, val title: String, val completedAt: Long, val dueEpochDay: Long? = null)

object BackupJson {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }

    fun encode(snapshot: Snapshot, exportedAt: String): String {
        val file = BackupFile(
            exportedAt = exportedAt,
            categories = snapshot.categories.map { CategoryDto(it.id, it.name, it.sortOrder, it.archived) },
            lists = snapshot.lists.map { ListDto(it.id, it.categoryId, it.name, it.sortOrder, it.archived, it.isInbox) },
            tasks = snapshot.tasks.map {
                TaskDto(it.id, it.listId, it.parentId, it.title, it.notes, it.dueEpochDay, it.dueMinuteOfDay, it.allDay, it.priority, it.repeatRule, it.completed, it.completedAt, it.createdAt, it.sortOrder, it.sourceId)
            },
            reminders = snapshot.reminders.map { ReminderDto(it.id, it.taskId, it.minutesBefore, it.snoozedUntil) },
            checklistItems = snapshot.checklist.map { ChecklistDto(it.id, it.taskId, it.title, it.done, it.sortOrder) },
            tags = snapshot.tags.map { TagDto(it.id, it.name) },
            taskTags = snapshot.taskTags.map { TaskTagDto(it.taskId, it.tagId) },
            habits = snapshot.habits.map { HabitDto(it.id, it.name, it.schedule, it.reminderMinuteOfDay, it.archived, it.isJournal, it.sortOrder) },
            habitCheckIns = snapshot.checkIns.map { CheckInDto(it.id, it.habitId, it.epochDay, it.completed, it.logText, it.checkedAt) },
            completions = snapshot.completions.map { CompletionDto(it.id, it.taskId, it.listId, it.title, it.completedAt, it.dueEpochDay) },
        )
        return json.encodeToString(file)
    }

    fun decode(text: String): Snapshot {
        val file = json.decodeFromString<BackupFile>(text)
        require(file.format == "tasks-backup") { "Not a Tasks backup file" }
        require(file.version == 1) { "Unsupported backup version ${file.version}" }
        return Snapshot(
            categories = file.categories.map { CategoryEntity(it.id, it.name, it.sortOrder, it.archived) },
            lists = file.lists.map { ListEntity(it.id, it.categoryId, it.name, it.sortOrder, it.archived, it.isInbox) },
            tasks = file.tasks.map {
                TaskEntity(it.id, it.listId, it.parentId, it.title, it.notes, it.dueEpochDay, it.dueMinuteOfDay, it.allDay, it.priority, it.repeatRule, it.completed, it.completedAt, it.createdAt, it.sortOrder, it.sourceId)
            },
            reminders = file.reminders.map { ReminderEntity(it.id, it.taskId, it.minutesBefore, it.snoozedUntil) },
            checklist = file.checklistItems.map { ChecklistItemEntity(it.id, it.taskId, it.title, it.done, it.sortOrder) },
            tags = file.tags.map { TagEntity(it.id, it.name) },
            taskTags = file.taskTags.map { TaskTagEntity(it.taskId, it.tagId) },
            habits = file.habits.map { HabitEntity(it.id, it.name, it.schedule, it.reminderMinuteOfDay, it.archived, it.isJournal, it.sortOrder) },
            checkIns = file.habitCheckIns.map { HabitCheckInEntity(it.id, it.habitId, it.epochDay, it.completed, it.logText, it.checkedAt) },
            completions = file.completions.map { CompletionEntity(it.id, it.taskId, it.listId, it.title, it.completedAt, it.dueEpochDay) },
        )
    }
}

interface DriveBackupStore {
    val configured: Boolean
    suspend fun upload(json: String): Result<Unit>
    suspend fun download(): Result<String>
}

class UnconfiguredDriveBackupStore : DriveBackupStore {
    override val configured: Boolean = false
    override suspend fun upload(json: String): Result<Unit> =
        Result.failure(IllegalStateException("Google Drive app-data backup needs an OAuth client. Use manual backup until that is set up."))
    override suspend fun download(): Result<String> =
        Result.failure(IllegalStateException("Google Drive restore needs an OAuth client. Use manual restore until that is set up."))
}
