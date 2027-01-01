package app.tasks.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class TickTickRow(
    val folderName: String,
    val listName: String,
    val title: String,
    val kind: String,
    val tags: List<String>,
    val content: String,
    val isChecklist: Boolean,
    val startDate: String,
    val dueDate: String,
    val reminder: String,
    val repeat: String,
    val priority: Int,
    val status: Int,
    val createdTime: String,
    val completedTime: String,
    val order: String,
    val timezone: String,
    val isAllDay: Boolean,
    val taskId: String,
    val parentId: String,
)

data class MappedChecklistItem(
    val title: String,
    val done: Boolean,
)

data class MappedTask(
    val sourceId: String,
    val parentSourceId: String?,
    val folderName: String,
    val listName: String,
    val title: String,
    val notes: String,
    val tags: List<String>,
    val dueDate: LocalDate?,
    val dueTime: LocalTime?,
    val allDay: Boolean,
    val reminders: List<ParsedReminder>,
    val repeat: RepeatRule,
    val priority: Priority,
    val completed: Boolean,
    val completedAtEpochMs: Long?,
    val createdAtEpochMs: Long?,
    val checklist: List<MappedChecklistItem>,
    val sortOrder: Double,
)

data class TickTickImportPlan(
    val categories: List<String>,
    val lists: List<Pair<String, String>>,
    val tasks: List<MappedTask>,
    val warnings: List<String>,
)

object TickTickCsv {
    fun parse(text: String): List<TickTickRow> {
        val normalized = text.removePrefix("\uFEFF")
        val records = parseCsv(normalized)
        val headerIndex = records.indexOfFirst { row ->
            row.any { it.trim() == "Folder Name" } && row.any { it.trim() == "List Name" } && row.any { it.trim() == "Title" }
        }
        require(headerIndex >= 0) { "Not a TickTick backup CSV: missing Folder Name / List Name / Title header" }
        val header = records[headerIndex].map { it.trim() }
        fun idx(name: String) = header.indexOf(name)
        val folderI = idx("Folder Name")
        val listI = idx("List Name")
        val titleI = idx("Title")
        val kindI = idx("Kind")
        val tagsI = idx("Tags")
        val contentI = idx("Content")
        val checklistI = idx("Is Check list")
        val startI = idx("Start Date")
        val dueI = idx("Due Date")
        val reminderI = idx("Reminder")
        val repeatI = idx("Repeat")
        val priorityI = idx("Priority")
        val statusI = idx("Status")
        val createdI = idx("Created Time")
        val completedI = idx("Completed Time")
        val orderI = idx("Order")
        val tzI = idx("Timezone")
        val allDayI = idx("Is All Day")
        val taskIdI = idx("taskId")
        val parentI = idx("parentId")

        fun cell(row: List<String>, i: Int) = if (i >= 0 && i < row.size) row[i] else ""

        return records.drop(headerIndex + 1).mapNotNull { row ->
            val title = cell(row, titleI).trim()
            if (title.isEmpty() && cell(row, taskIdI).isBlank()) return@mapNotNull null
            TickTickRow(
                folderName = cell(row, folderI).trim(),
                listName = cell(row, listI).trim().ifBlank { "Inbox" },
                title = title.ifBlank { "(untitled)" },
                kind = cell(row, kindI).trim(),
                tags = cell(row, tagsI).split(",").map { it.trim() }.filter { it.isNotEmpty() },
                content = cell(row, contentI),
                isChecklist = cell(row, checklistI).equals("Y", true) ||
                    cell(row, kindI).equals("CHECKLIST", true),
                startDate = cell(row, startI).trim(),
                dueDate = cell(row, dueI).trim(),
                reminder = cell(row, reminderI).trim(),
                repeat = cell(row, repeatI).trim(),
                priority = cell(row, priorityI).trim().removePrefix("p").removePrefix("P").toIntOrNull() ?: 0,
                status = cell(row, statusI).trim().toIntOrNull() ?: 0,
                createdTime = cell(row, createdI).trim(),
                completedTime = cell(row, completedI).trim(),
                order = cell(row, orderI).trim(),
                timezone = cell(row, tzI).trim(),
                isAllDay = cell(row, allDayI).equals("true", true),
                taskId = cell(row, taskIdI).trim(),
                parentId = cell(row, parentI).trim(),
            )
        }
    }

    fun map(rows: List<TickTickRow>, zone: ZoneId = ZoneId.systemDefault()): TickTickImportPlan {
        val warnings = mutableListOf<String>()
        val categories = rows.map { it.folderName }.filter { it.isNotBlank() }.distinct()
        val lists = rows.map { (it.folderName.ifBlank { "" }) to it.listName }.distinct()
        val tasks = rows.map { row ->
            val checklist = mutableListOf<MappedChecklistItem>()
            val notes = StringBuilder()
            if (row.isChecklist) {
                row.content.lineSequence().forEach { line ->
                    when {
                        line.startsWith("▫") -> checklist += MappedChecklistItem(line.removePrefix("▫").trim(), false)
                        line.startsWith("▪") -> checklist += MappedChecklistItem(line.removePrefix("▪").trim(), true)
                        else -> {
                            if (notes.isNotEmpty()) notes.append('\n')
                            notes.append(line)
                        }
                    }
                }
            } else {
                notes.append(row.content)
            }
            val zoneId = row.timezone.takeIf { it.isNotBlank() }?.let {
                runCatching { ZoneId.of(it) }.getOrNull()
            } ?: zone
            val due = parseDateTime(row.dueDate.ifBlank { row.startDate }, zoneId)
            val completed = row.status == 1 || row.status == 2 || row.status == -1
            if (row.repeat.startsWith("ERULE", true)) {
                warnings += "Skipped custom TickTick ERULE on '${row.title}'"
            }
            MappedTask(
                sourceId = row.taskId.ifBlank { row.title + row.createdTime },
                parentSourceId = row.parentId.ifBlank { null },
                folderName = row.folderName,
                listName = row.listName,
                title = row.title,
                notes = notes.toString().trim(),
                tags = row.tags,
                dueDate = due?.toLocalDate(),
                dueTime = if (row.isAllDay) null else due?.toLocalTime(),
                allDay = row.isAllDay || due?.toLocalTime() == LocalTime.MIDNIGHT,
                reminders = ReminderMath.parseTickTickReminderField(row.reminder),
                repeat = RepeatMath.parseTickTickRepeat(row.repeat),
                priority = Priority.fromTickTick(row.priority),
                completed = completed,
                completedAtEpochMs = parseDateTime(row.completedTime, zoneId)?.toInstant()?.toEpochMilli(),
                createdAtEpochMs = parseDateTime(row.createdTime, zoneId)?.toInstant()?.toEpochMilli(),
                checklist = checklist,
                sortOrder = row.order.toDoubleOrNull() ?: 0.0,
            )
        }
        return TickTickImportPlan(categories, lists, tasks, warnings)
    }

    fun parseDateTime(raw: String, zone: ZoneId): java.time.ZonedDateTime? {
        if (raw.isBlank()) return null
        val text = raw.trim()
        val patterns = listOf(
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssZ"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXX"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX"),
            DateTimeFormatter.ISO_OFFSET_DATE_TIME,
        )
        for (fmt in patterns) {
            val parsed = runCatching { OffsetDateTime.parse(text, fmt) }.getOrNull()
            if (parsed != null) return parsed.atZoneSameInstant(zone)
        }
        runCatching { OffsetDateTime.parse(text) }.getOrNull()?.let { return it.atZoneSameInstant(zone) }
        runCatching { LocalDateTime.parse(text, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) }
            .getOrNull()?.let { return it.atZone(zone) }
        runCatching { LocalDate.parse(text) }.getOrNull()?.let { return it.atStartOfDay(zone) }
        return null
    }

    internal fun parseCsv(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val row = mutableListOf<String>()
        val cell = StringBuilder()
        var i = 0
        var inQuotes = false
        while (i < text.length) {
            val c = text[i]
            when {
                inQuotes && c == '"' -> {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        cell.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                }
                !inQuotes && c == '"' -> inQuotes = true
                !inQuotes && c == ',' -> {
                    row += cell.toString()
                    cell.clear()
                }
                !inQuotes && (c == '\n' || c == '\r') -> {
                    if (c == '\r' && i + 1 < text.length && text[i + 1] == '\n') i++
                    row += cell.toString()
                    cell.clear()
                    if (row.any { it.isNotEmpty() } || row.size > 1) rows += row.toList()
                    row.clear()
                }
                else -> cell.append(c)
            }
            i++
        }
        if (cell.isNotEmpty() || row.isNotEmpty()) {
            row += cell.toString()
            rows += row.toList()
        }
        return rows
    }
}
