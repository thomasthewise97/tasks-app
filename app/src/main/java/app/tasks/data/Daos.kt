package app.tasks.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TasksDao {
    @Query("SELECT * FROM categories ORDER BY sortOrder, name")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM lists ORDER BY sortOrder, name")
    fun observeLists(): Flow<List<ListEntity>>

    @Query("SELECT * FROM tasks")
    fun observeTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM reminders")
    fun observeReminders(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM checklist_items ORDER BY sortOrder")
    fun observeChecklist(): Flow<List<ChecklistItemEntity>>

    @Query("SELECT * FROM tags ORDER BY name")
    fun observeTags(): Flow<List<TagEntity>>

    @Query("SELECT * FROM task_tags")
    fun observeTaskTags(): Flow<List<TaskTagEntity>>

    @Query("SELECT * FROM habits ORDER BY sortOrder, name")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habit_checkins")
    fun observeCheckIns(): Flow<List<HabitCheckInEntity>>

    @Query("SELECT * FROM completions ORDER BY completedAt DESC")
    fun observeCompletions(): Flow<List<CompletionEntity>>

    @Query("SELECT * FROM categories")
    suspend fun categories(): List<CategoryEntity>

    @Query("SELECT * FROM lists")
    suspend fun lists(): List<ListEntity>

    @Query("SELECT * FROM tasks")
    suspend fun tasks(): List<TaskEntity>

    @Query("SELECT * FROM reminders")
    suspend fun reminders(): List<ReminderEntity>

    @Query("SELECT * FROM checklist_items")
    suspend fun checklist(): List<ChecklistItemEntity>

    @Query("SELECT * FROM tags")
    suspend fun tags(): List<TagEntity>

    @Query("SELECT * FROM task_tags")
    suspend fun taskTags(): List<TaskTagEntity>

    @Query("SELECT * FROM habits")
    suspend fun habits(): List<HabitEntity>

    @Query("SELECT * FROM habit_checkins")
    suspend fun checkIns(): List<HabitCheckInEntity>

    @Query("SELECT * FROM completions")
    suspend fun completions(): List<CompletionEntity>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun task(id: String): TaskEntity?

    @Query("SELECT * FROM lists WHERE isInbox = 1 LIMIT 1")
    suspend fun inbox(): ListEntity?

    @Query("SELECT * FROM habits WHERE isJournal = 1 LIMIT 1")
    suspend fun journalHabit(): HabitEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(entity: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertList(entity: ListEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(entity: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReminder(entity: ReminderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChecklist(entity: ChecklistItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTag(entity: TagEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTaskTag(entity: TaskTagEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabit(entity: HabitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCheckIn(entity: HabitCheckInEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompletion(entity: CompletionEntity)

    @Update
    suspend fun updateTask(entity: TaskEntity)

    @Query("DELETE FROM reminders WHERE taskId = :taskId")
    suspend fun deleteRemindersForTask(taskId: String)

    @Query("DELETE FROM checklist_items WHERE taskId = :taskId")
    suspend fun deleteChecklistForTask(taskId: String)

    @Query("DELETE FROM task_tags WHERE taskId = :taskId")
    suspend fun deleteTagsForTask(taskId: String)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTask(id: String)

    @Query("DELETE FROM lists WHERE id = :id")
    suspend fun deleteList(id: String)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategory(id: String)

    @Query("DELETE FROM checklist_items WHERE id = :id")
    suspend fun deleteChecklistItem(id: String)

    @Query("SELECT * FROM reminders WHERE taskId = :taskId")
    suspend fun remindersForTask(taskId: String): List<ReminderEntity>

    @Query("SELECT * FROM tasks WHERE completed = 0")
    suspend fun openTasks(): List<TaskEntity>

    @Query("DELETE FROM categories")
    suspend fun clearCategories()

    @Query("DELETE FROM lists")
    suspend fun clearLists()

    @Query("DELETE FROM tasks")
    suspend fun clearTasks()

    @Query("DELETE FROM reminders")
    suspend fun clearReminders()

    @Query("DELETE FROM checklist_items")
    suspend fun clearChecklist()

    @Query("DELETE FROM tags")
    suspend fun clearTags()

    @Query("DELETE FROM task_tags")
    suspend fun clearTaskTags()

    @Query("DELETE FROM habits")
    suspend fun clearHabits()

    @Query("DELETE FROM habit_checkins")
    suspend fun clearCheckIns()

    @Query("DELETE FROM completions")
    suspend fun clearCompletions()
}
