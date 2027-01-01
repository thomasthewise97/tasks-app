package app.tasks.domain

import java.io.ByteArrayInputStream
import java.time.LocalDate
import java.util.zip.ZipInputStream

data class ImportedHabitLog(
    val date: LocalDate,
    val time: String,
    val completed: Boolean,
    val log: String,
)

data class ImportedHabit(
    val name: String,
    val archived: Boolean,
    val frequency: String,
    val reminder: String?,
    val logs: List<ImportedHabitLog>,
)

/**
 * Minimal reader for TickTick's habit export workbook. Each sheet is one habit.
 * The first cell holds a "Basic Information" block; a later row is the table
 * header Date / Time / Status / Total check-ins / Mood / Habit Log.
 */
object HabitXlsx {
    fun parse(bytes: ByteArray): List<ImportedHabit> {
        val entries = unzip(bytes)
        val shared = parseSharedStrings(entries["xl/sharedStrings.xml"].orEmpty())
        val workbook = entries["xl/workbook.xml"].orEmpty()
        val sheets = Regex("""<sheet[^>]*name="([^"]+)"[^>]*r:id="([^"]+)"""")
            .findAll(workbook)
            .map { it.groupValues[1] to it.groupValues[2] }
            .toList()
        val rels = parseRels(entries["xl/_rels/workbook.xml.rels"].orEmpty())
        return sheets.mapNotNull { (name, rid) ->
            val target = rels[rid] ?: return@mapNotNull null
            val path = if (target.startsWith("/")) target.removePrefix("/") else "xl/$target"
            val xml = entries[path] ?: entries["xl/worksheets/${target.substringAfterLast("/")}"] ?: return@mapNotNull null
            parseSheet(name, xml, shared)
        }
    }

    private fun parseSheet(fallbackName: String, xml: String, shared: List<String>): ImportedHabit {
        val rows = parseRows(xml, shared)
        val info = rows.firstOrNull()?.firstOrNull().orEmpty()
        val name = Regex("""Habit Name:\s*(.+)""").find(info)?.groupValues?.get(1)?.trim() ?: fallbackName
        val archived = info.contains("ARCHIVED", ignoreCase = true)
        val frequency = Regex("""Frequency:\s*(.+)""").find(info)?.groupValues?.get(1)?.trim().orEmpty()
        val reminder = Regex("""Reminder:\s*([0-9]{1,2}:[0-9]{2})""").find(info)?.groupValues?.get(1)
        val headerIndex = rows.indexOfFirst { row ->
            row.any { it.equals("Date", true) } && row.any { it.contains("Status", true) }
        }
        val logs = if (headerIndex < 0) emptyList() else {
            val header = rows[headerIndex]
            val dateI = header.indexOfFirst { it.equals("Date", true) }
            val timeI = header.indexOfFirst { it.equals("Time", true) }
            val statusI = header.indexOfFirst { it.equals("Status", true) }
            val logI = header.indexOfFirst { it.contains("Habit Log", true) || it.equals("Log", true) }
            rows.drop(headerIndex + 1).mapNotNull { row ->
                val date = row.getOrNull(dateI)?.let { parseDate(it) } ?: return@mapNotNull null
                val status = row.getOrNull(statusI).orEmpty()
                ImportedHabitLog(
                    date = date,
                    time = row.getOrNull(timeI).orEmpty(),
                    completed = status.equals("Completed", true),
                    log = row.getOrNull(logI).orEmpty(),
                )
            }
        }
        return ImportedHabit(name, archived, frequency, reminder, logs)
    }

    private fun parseDate(raw: String): LocalDate? {
        val text = raw.trim()
        runCatching { LocalDate.parse(text.take(10)) }.getOrNull()?.let { return it }
        val serial = text.toDoubleOrNull() ?: return null
        // Excel serial date, Windows epoch.
        return LocalDate.of(1899, 12, 30).plusDays(serial.toLong())
    }

    private fun unzip(bytes: ByteArray): Map<String, String> {
        val out = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (!entry.isDirectory) {
                    out[entry.name] = zip.readBytes().toString(Charsets.UTF_8)
                }
            }
        }
        return out
    }

    private fun parseSharedStrings(xml: String): List<String> {
        if (xml.isBlank()) return emptyList()
        return Regex("""<si>(.*?)</si>""", RegexOption.DOT_MATCHES_ALL).findAll(xml).map { si ->
            Regex("""<t[^>]*>(.*?)</t>""", RegexOption.DOT_MATCHES_ALL)
                .findAll(si.groupValues[1])
                .joinToString("") { unescape(it.groupValues[1]) }
        }.toList()
    }

    private fun parseRels(xml: String): Map<String, String> =
        Regex("""Id="([^"]+)"[^>]*Target="([^"]+)"""").findAll(xml)
            .associate { it.groupValues[1] to it.groupValues[2] } +
            Regex("""Target="([^"]+)"[^>]*Id="([^"]+)"""").findAll(xml)
                .associate { it.groupValues[2] to it.groupValues[1] }

    private fun parseRows(xml: String, shared: List<String>): List<List<String>> {
        return Regex("""<row[^>]*>(.*?)</row>""", RegexOption.DOT_MATCHES_ALL).findAll(xml).map { row ->
            val cells = mutableMapOf<Int, String>()
            Regex("""<c([^>]*)>(.*?)</c>""", RegexOption.DOT_MATCHES_ALL).findAll(row.groupValues[1]).forEach { cell ->
                val attrs = cell.groupValues[1]
                val body = cell.groupValues[2]
                val ref = Regex("""r="([A-Z]+)[0-9]+"""").find(attrs)?.groupValues?.get(1) ?: "A"
                val col = columnIndex(ref)
                val type = Regex("""t="([^"]+)"""").find(attrs)?.groupValues?.get(1)
                val value = Regex("""<v>(.*?)</v>""").find(body)?.groupValues?.get(1).orEmpty()
                val inline = Regex("""<t[^>]*>(.*?)</t>""", RegexOption.DOT_MATCHES_ALL).find(body)?.groupValues?.get(1)
                val text = when (type) {
                    "s" -> shared.getOrNull(value.toIntOrNull() ?: -1).orEmpty()
                    "inlineStr" -> unescape(inline.orEmpty())
                    else -> inline?.let { unescape(it) } ?: value
                }
                cells[col] = text
            }
            val width = (cells.keys.maxOrNull() ?: -1) + 1
            List(width) { cells[it].orEmpty() }
        }.toList()
    }

    private fun columnIndex(letters: String): Int {
        var n = 0
        for (c in letters) n = n * 26 + (c - 'A' + 1)
        return n - 1
    }

    private fun unescape(text: String): String = text
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#10;", "\n")
}
