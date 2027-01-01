package app.tasks.data

import app.tasks.domain.DueSpec
import app.tasks.domain.HabitSchedule
import app.tasks.domain.Priority
import app.tasks.domain.RepeatMath
import app.tasks.domain.RepeatRule
import app.tasks.domain.TickTickCsv
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

data class TaskDetail(
    val task: TaskEntity,
    val reminders: List<ReminderEntity>,
    val checklist: List<ChecklistItemEntity>,
    val tags: List<String>,
    val listName: String,
)

data class Snapshot(
    val categories: List<CategoryEntity>,
    val lists: List<ListEntity>,
    val tasks: List<TaskEntity>,
    val reminders: List<ReminderEntity>,
    val checklist: List<ChecklistItemEntity>,
    val tags: List<TagEntity>,
    val taskTags: List<TaskTagEntity>,
    val habits: List<HabitEntity>,
    val checkIns: List<HabitCheckInEntity>,
    val completions: List<CompletionEntity>,
)

class TasksRepository(private val db: TasksDatabase) {
    private val dao = db.dao()

    val snapshot: Flow<Snapshot> = combine(
        combine(dao.observeCategories(), dao.observeLists(), dao.observeTasks(), dao.observeReminders()) { c, l, t, r ->
            Quad(c, l, t, r)
        },
        combine(dao.observeChecklist(), dao.observeTags(), dao.observeTaskTags()) { ck, tags, tt ->
            Triple(ck, tags, tt)
        },
        combine(dao.observeHabits(), dao.observeCheckIns(), dao.observeCompletions()) { h, ci, co ->
            Triple(h, ci, co)
        },
    ) { a, b, c ->
        Snapshot(a.a, a.b, a.c, a.d, b.first, b.second, b.third, c.first, c.second, c.third)
    }

    suspend fun ensureDefaults() {
        if (dao.inbox() == null) {
            dao.upsertList(
                ListEntity(
                    id = INBOX_ID,
                    categoryId = null,
                    name = "Inbox",
                    sortOrder = 0,
                    isInbox = true,
                ),
            )
        }
        if (dao.journalHabit() == null) {
            dao.upsertHabit(
                HabitEntity(
                    id = JOURNAL_ID,
                    name = "Journal",
                    schedule = HabitSchedule(daily = true).encode(),
                    reminderMinuteOfDay = 21 * 60,
                    isJournal = true,
                    sortOrder = 0,
                ),
            )
        }
    }

    suspend fun seedDemoData() {
        ensureDefaults()
        if (dao.tasks().isNotEmpty()) return
        val personal = addCategory("Personal")
        val work = addCategory("Work")
        addCategory("AW3D")
        val home = addList("Home", personal)
        val studio = addList("Studio", work)
        val today = LocalDate.now()
        val milk = addTask("Buy oat milk", home, today, LocalTime.of(18, 0), Priority.HIGH)
        val review = addTask("Review studio notes", studio, today, LocalTime.of(10, 0), Priority.MEDIUM)
        val call = addTask("Call the printer", home, today.plusDays(2), null, Priority.LOW)
        val journalPrep = addTask("Write weekly plan", INBOX_ID, today, null, Priority.NONE)
        saveTask(
            dao.task(milk)!!.copy(notes = "Corner store, if they still have the barista carton.", repeatRule = RepeatRule(app.tasks.domain.RepeatKind.WEEKLY, weekdays = setOf(today.dayOfWeek)).encode()),
            listOf(15),
            emptyList(),
            listOf("errand"),
        )
        saveTask(dao.task(review)!!, listOf(0), emptyList(), listOf("work"))
        saveTask(
            dao.task(call)!!,
            listOf(60),
            listOf(
                ChecklistItemEntity(newId(), call, "Confirm pickup window", false, 0),
                ChecklistItemEntity(newId(), call, "Ask about paper stock", false, 1),
            ),
            emptyList(),
        )
        saveTask(dao.task(journalPrep)!!, emptyList(), emptyList(), emptyList())
        checkInHabit(JOURNAL_ID, today.minusDays(1), "A quiet evening and a short walk.")
        checkInHabit(JOURNAL_ID, today.minusDays(2), "Finished the list cleanup.")
    }

    suspend fun currentSnapshot(): Snapshot = Snapshot(
        dao.categories(), dao.lists(), dao.tasks(), dao.reminders(), dao.checklist(),
        dao.tags(), dao.taskTags(), dao.habits(), dao.checkIns(), dao.completions(),
    )

    suspend fun addCategory(name: String): String {
        val id = newId()
        val order = (dao.categories().maxOfOrNull { it.sortOrder } ?: 0) + 1
        dao.upsertCategory(CategoryEntity(id, name.trim(), order))
        return id
    }

    suspend fun renameCategory(id: String, name: String) {
        dao.categories().firstOrNull { it.id == id }?.let { dao.upsertCategory(it.copy(name = name.trim())) }
    }

    suspend fun archiveCategory(id: String, archived: Boolean) {
        dao.categories().firstOrNull { it.id == id }?.let { dao.upsertCategory(it.copy(archived = archived)) }
    }

    suspend fun moveCategory(id: String, delta: Int) {
        val items = dao.categories().filter { !it.archived }.sortedBy { it.sortOrder }.toMutableList()
        val index = items.indexOfFirst { it.id == id }
        val target = (index + delta).coerceIn(0, items.lastIndex)
        if (index < 0 || index == target) return
        val item = items.removeAt(index)
        items.add(target, item)
        items.forEachIndexed { i, cat -> dao.upsertCategory(cat.copy(sortOrder = i)) }
    }

    suspend fun addList(name: String, categoryId: String?): String {
        val id = newId()
        val order = (dao.lists().maxOfOrNull { it.sortOrder } ?: 0) + 1
        dao.upsertList(ListEntity(id, categoryId, name.trim(), order))
        return id
    }

    suspend fun renameList(id: String, name: String) {
        dao.lists().firstOrNull { it.id == id && !it.isInbox }?.let { dao.upsertList(it.copy(name = name.trim())) }
    }

    suspend fun archiveList(id: String, archived: Boolean) {
        dao.lists().firstOrNull { it.id == id && !it.isInbox }?.let { dao.upsertList(it.copy(archived = archived)) }
    }

    suspend fun moveList(id: String, delta: Int) {
        val list = dao.lists().firstOrNull { it.id == id } ?: return
        val items = dao.lists().filter { !it.archived && it.categoryId == list.categoryId && !it.isInbox }
            .sortedBy { it.sortOrder }.toMutableList()
        val index = items.indexOfFirst { it.id == id }
        val target = (index + delta).coerceIn(0, items.lastIndex)
        if (index < 0 || index == target) return
        val item = items.removeAt(index)
        items.add(target, item)
        items.forEachIndexed { i, entity -> dao.upsertList(entity.copy(sortOrder = i)) }
    }

    suspend fun addSubtask(parentId: String, title: String): String? {
        val parent = dao.task(parentId) ?: return null
        val id = addTask(title, parent.listId, parent.dueEpochDay?.let { LocalDate.ofEpochDay(it) })
        dao.task(id)?.let { dao.upsertTask(it.copy(parentId = parentId, dueEpochDay = null, dueMinuteOfDay = null, allDay = true)) }
        return id
    }

    suspend fun updateHabit(habit: HabitEntity) {
        dao.upsertHabit(habit)
    }

    suspend fun addTask(
        title: String,
        listId: String,
        due: LocalDate? = null,
        time: LocalTime? = null,
        priority: Priority = Priority.NONE,
    ): String {
        val id = newId()
        dao.upsertTask(
            TaskEntity(
                id = id,
                listId = listId,
                parentId = null,
                title = title.trim(),
                notes = "",
                dueEpochDay = due?.toEpochDay(),
                dueMinuteOfDay = time?.let { it.hour * 60 + it.minute },
                allDay = time == null,
                priority = priority.tickTickValue,
                repeatRule = "",
                completed = false,
                completedAt = null,
                createdAt = System.currentTimeMillis(),
                sortOrder = System.currentTimeMillis().toDouble(),
            ),
        )
        return id
    }

    suspend fun saveTask(
        task: TaskEntity,
        reminderMinutes: List<Int>,
        checklist: List<ChecklistItemEntity>,
        tagNames: List<String>,
    ) {
        dao.upsertTask(task)
        dao.deleteRemindersForTask(task.id)
        reminderMinutes.distinct().forEach { minutes ->
            dao.upsertReminder(ReminderEntity(newId(), task.id, minutes))
        }
        dao.deleteChecklistForTask(task.id)
        checklist.forEachIndexed { index, item ->
            dao.upsertChecklist(item.copy(taskId = task.id, sortOrder = index))
        }
        dao.deleteTagsForTask(task.id)
        val existing = dao.tags().associateBy { it.name.lowercase() }
        tagNames.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }.forEach { name ->
            val tag = existing[name.lowercase()] ?: TagEntity(newId(), name).also { dao.upsertTag(it) }
            dao.upsertTaskTag(TaskTagEntity(task.id, tag.id))
        }
    }

    suspend fun completeTask(id: String, today: LocalDate = LocalDate.now()): TaskEntity? {
        val task = dao.task(id) ?: return null
        val now = System.currentTimeMillis()
        dao.upsertCompletion(
            CompletionEntity(newId(), task.id, task.listId, task.title, now, task.dueEpochDay),
        )
        val rule = RepeatRule.decode(task.repeatRule)
        return if (rule.isRepeating) {
            val currentDue = task.dueEpochDay?.let { LocalDate.ofEpochDay(it) }
            val next = RepeatMath.nextDueAfterCompletion(rule, currentDue, today, today)
            val rolled = task.copy(
                dueEpochDay = next?.toEpochDay(),
                completed = false,
                completedAt = null,
            )
            dao.upsertTask(rolled)
            dao.remindersForTask(task.id).forEach { dao.upsertReminder(it.copy(snoozedUntil = null)) }
            rolled
        } else {
            val done = task.copy(completed = true, completedAt = now)
            dao.upsertTask(done)
            done
        }
    }

    suspend fun uncompleteTask(id: String) {
        dao.task(id)?.let { dao.upsertTask(it.copy(completed = false, completedAt = null)) }
    }

    suspend fun deleteTask(id: String) {
        dao.deleteRemindersForTask(id)
        dao.deleteChecklistForTask(id)
        dao.deleteTagsForTask(id)
        dao.deleteTask(id)
    }

    suspend fun snoozeReminder(taskId: String, untilEpochMs: Long) {
        val existing = dao.remindersForTask(taskId)
        if (existing.isEmpty()) {
            dao.upsertReminder(ReminderEntity(newId(), taskId, 0, untilEpochMs))
        } else {
            existing.forEach { dao.upsertReminder(it.copy(snoozedUntil = untilEpochMs)) }
        }
    }

    suspend fun addHabit(name: String, schedule: HabitSchedule, reminderMinute: Int?): String {
        val id = newId()
        dao.upsertHabit(
            HabitEntity(id, name.trim(), schedule.encode(), reminderMinute, sortOrder = dao.habits().size),
        )
        return id
    }

    suspend fun checkInHabit(habitId: String, date: LocalDate, log: String, completed: Boolean = true) {
        val existing = dao.checkIns().firstOrNull { it.habitId == habitId && it.epochDay == date.toEpochDay() }
        dao.upsertCheckIn(
            HabitCheckInEntity(
                id = existing?.id ?: newId(),
                habitId = habitId,
                epochDay = date.toEpochDay(),
                completed = completed,
                logText = log,
                checkedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun importTickTick(csv: String): String {
        val plan = TickTickCsv.map(TickTickCsv.parse(csv))
        ensureDefaults()
        val categoryIds = mutableMapOf<String, String>()
        plan.categories.forEach { name ->
            val existing = dao.categories().firstOrNull { it.name.equals(name, true) }
            categoryIds[name] = existing?.id ?: addCategory(name)
        }
        val listIds = mutableMapOf<String, String>()
        plan.lists.forEach { (folder, listName) ->
            val key = "$folder|$listName"
            if (listName.equals("Inbox", true)) {
                listIds[key] = dao.inbox()?.id ?: INBOX_ID
            } else {
                val categoryId = folder.takeIf { it.isNotBlank() }?.let { categoryIds[it] }
                val existing = dao.lists().firstOrNull {
                    it.name.equals(listName, true) && it.categoryId == categoryId
                }
                listIds[key] = existing?.id ?: addList(listName, categoryId)
            }
        }
        val sourceToLocal = mutableMapOf<String, String>()
        val ordered = plan.tasks.sortedBy { if (it.parentSourceId == null) 0 else 1 }
        ordered.forEach { mapped ->
            val listId = listIds["${mapped.folderName}|${mapped.listName}"] ?: (dao.inbox()?.id ?: INBOX_ID)
            val id = newId()
            sourceToLocal[mapped.sourceId] = id
            val parentId = mapped.parentSourceId?.let { sourceToLocal[it] }
            dao.upsertTask(
                TaskEntity(
                    id = id,
                    listId = listId,
                    parentId = parentId,
                    title = mapped.title,
                    notes = mapped.notes,
                    dueEpochDay = mapped.dueDate?.toEpochDay(),
                    dueMinuteOfDay = mapped.dueTime?.let { it.hour * 60 + it.minute },
                    allDay = mapped.allDay,
                    priority = mapped.priority.tickTickValue,
                    repeatRule = mapped.repeat.encode(),
                    completed = mapped.completed,
                    completedAt = mapped.completedAtEpochMs,
                    createdAt = mapped.createdAtEpochMs ?: System.currentTimeMillis(),
                    sortOrder = mapped.sortOrder,
                    sourceId = mapped.sourceId,
                ),
            )
            mapped.reminders.forEach { reminder ->
                dao.upsertReminder(ReminderEntity(newId(), id, reminder.minutesBefore))
            }
            mapped.checklist.forEachIndexed { index, item ->
                dao.upsertChecklist(ChecklistItemEntity(newId(), id, item.title, item.done, index))
            }
            mapped.tags.forEach { tagName ->
                val tag = dao.tags().firstOrNull { it.name.equals(tagName, true) }
                    ?: TagEntity(newId(), tagName).also { dao.upsertTag(it) }
                dao.upsertTaskTag(TaskTagEntity(id, tag.id))
            }
            if (mapped.completed) {
                dao.upsertCompletion(
                    CompletionEntity(
                        newId(), id, listId, mapped.title,
                        mapped.completedAtEpochMs ?: System.currentTimeMillis(),
                        mapped.dueDate?.toEpochDay(),
                    ),
                )
            }
        }
        return "Imported ${plan.tasks.size} tasks into ${plan.lists.size} lists"
    }

    suspend fun importHabits(habits: List<app.tasks.domain.ImportedHabit>): String {
        habits.forEach { imported ->
            val existing = dao.habits().firstOrNull { it.name.equals(imported.name, true) }
            val habitId = existing?.id ?: addHabit(
                imported.name,
                scheduleFromFrequency(imported.frequency),
                imported.reminder?.let { parseMinute(it) },
            )
            if (imported.name.equals("Journal", true)) {
                dao.habits().firstOrNull { it.id == habitId }?.let {
                    dao.upsertHabit(it.copy(isJournal = true))
                }
            }
            imported.logs.forEach { log ->
                checkInHabit(habitId, log.date, log.log, log.completed)
            }
            if (imported.archived) {
                dao.habits().firstOrNull { it.id == habitId }?.let { dao.upsertHabit(it.copy(archived = true)) }
            }
        }
        return "Imported ${habits.size} habits"
    }

    suspend fun replaceAll(snapshot: Snapshot) {
        dao.clearTaskTags(); dao.clearTags(); dao.clearChecklist(); dao.clearReminders()
        dao.clearCompletions(); dao.clearTasks(); dao.clearLists(); dao.clearCategories()
        dao.clearCheckIns(); dao.clearHabits()
        snapshot.categories.forEach { dao.upsertCategory(it) }
        snapshot.lists.forEach { dao.upsertList(it) }
        snapshot.tasks.forEach { dao.upsertTask(it) }
        snapshot.reminders.forEach { dao.upsertReminder(it) }
        snapshot.checklist.forEach { dao.upsertChecklist(it) }
        snapshot.tags.forEach { dao.upsertTag(it) }
        snapshot.taskTags.forEach { dao.upsertTaskTag(it) }
        snapshot.habits.forEach { dao.upsertHabit(it) }
        snapshot.checkIns.forEach { dao.upsertCheckIn(it) }
        snapshot.completions.forEach { dao.upsertCompletion(it) }
        ensureDefaults()
    }

    suspend fun taskDetail(id: String): TaskDetail? {
        val task = dao.task(id) ?: return null
        val tags = dao.tags().associateBy { it.id }
        val tagNames = dao.taskTags().filter { it.taskId == id }.mapNotNull { tags[it.tagId]?.name }
        val listName = dao.lists().firstOrNull { it.id == task.listId }?.name ?: "Inbox"
        return TaskDetail(
            task,
            dao.remindersForTask(id),
            dao.checklist().filter { it.taskId == id }.sortedBy { it.sortOrder },
            tagNames,
            listName,
        )
    }

    companion object {
        const val INBOX_ID = "inbox"
        const val JOURNAL_ID = "journal"
        fun newId(): String = UUID.randomUUID().toString()
        fun parseMinute(hhmm: String): Int? {
            val parts = hhmm.split(":")
            val h = parts.getOrNull(0)?.toIntOrNull() ?: return null
            val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
            return h * 60 + m
        }

        fun scheduleFromFrequency(frequency: String): HabitSchedule {
            if (frequency.isBlank() || frequency.contains("every day", true) || frequency.contains("daily", true)) {
                return HabitSchedule(daily = true)
            }
            val days = java.time.DayOfWeek.entries.filter { day ->
                frequency.contains(day.name, true) || frequency.contains(day.name.take(3), true)
            }.toSet()
            return if (days.isEmpty()) HabitSchedule(daily = true) else HabitSchedule(daily = false, weekdays = days)
        }
        fun dueSpec(task: TaskEntity): DueSpec = DueSpec(
            date = task.dueEpochDay?.let { LocalDate.ofEpochDay(it) },
            time = task.dueMinuteOfDay?.let { LocalTime.of(it / 60, it % 60) },
            allDay = task.allDay,
        )
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
