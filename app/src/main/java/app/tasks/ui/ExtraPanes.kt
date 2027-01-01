package app.tasks.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.tasks.data.Snapshot
import app.tasks.data.TaskEntity
import app.tasks.domain.CalendarMath
import app.tasks.domain.TaskSearch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun CalendarPane(
    snapshot: Snapshot,
    month: YearMonth,
    selected: LocalDate,
    onMonth: (YearMonth) -> Unit,
    onSelect: (LocalDate) -> Unit,
    onToggle: (TaskEntity) -> Unit,
    onOpen: (TaskEntity) -> Unit,
) {
    val marked = CalendarMath.datesWithTasks(snapshot.tasks)
    val cells = CalendarMath.monthCells(month)
    val dayTasks = CalendarMath.tasksOn(snapshot.tasks, selected)
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = { onMonth(month.minusMonths(1)) }) { Text("‹") }
            Text(
                month.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                Modifier.weight(1f),
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
            )
            TextButton(onClick = { onMonth(month.plusMonths(1)) }) { Text("›") }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa").forEach { label ->
                Text(label, Modifier.weight(1f), color = Color.Gray, fontSize = 12.sp)
            }
        }
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                week.forEach { date ->
                    Box(
                        Modifier.weight(1f).aspectRatio(1f).padding(2.dp).then(
                            if (date != null) Modifier.clickable { onSelect(date) } else Modifier,
                        ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (date != null) {
                            val isSelected = date == selected
                            val isToday = date == LocalDate.now()
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isSelected -> Accent
                                                isToday -> Accent.copy(alpha = 0.12f)
                                                else -> Color.Transparent
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        date.dayOfMonth.toString(),
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                        fontSize = 13.sp,
                                    )
                                }
                                Box(
                                    Modifier
                                        .padding(top = 2.dp)
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(if (date in marked) Accent else Color.Transparent),
                                )
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider(Modifier.padding(top = 4.dp))
        Text(
            selected.format(DateTimeFormatter.ofPattern("EEEE, MMM d")),
            Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            fontWeight = FontWeight.SemiBold,
        )
        Box(Modifier.weight(1f)) {
            TaskListPane(dayTasks, snapshot, showCompleted = false, onToggle = onToggle, onOpen = onOpen)
        }
    }
}

@Composable
fun SearchPane(
    snapshot: Snapshot,
    query: String,
    onQuery: (String) -> Unit,
    onToggle: (TaskEntity) -> Unit,
    onOpen: (TaskEntity) -> Unit,
) {
    val results = TaskSearch.filter(snapshot.tasks, query)
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            query,
            onQuery,
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            placeholder = { Text("Search tasks") },
            singleLine = true,
        )
        if (query.isBlank()) {
            Text("Search titles and notes", Modifier.padding(24.dp), color = Color.Gray)
        } else if (results.isEmpty()) {
            Text("No matches", Modifier.padding(24.dp), color = Color.Gray)
        } else {
            TaskListPane(results, snapshot, showCompleted = true, onToggle = onToggle, onOpen = onOpen)
        }
    }
}

@Composable
fun ArchivePane(
    snapshot: Snapshot,
    onRestoreList: (String) -> Unit,
    onRestoreCategory: (String) -> Unit,
) {
    val lists = snapshot.lists.filter { it.archived }
    val categories = snapshot.categories.filter { it.archived }
    LazyColumn(Modifier.fillMaxSize()) {
        if (lists.isEmpty() && categories.isEmpty()) {
            item { Text("Nothing archived", Modifier.padding(24.dp), color = Color.Gray) }
        }
        items(categories, key = { "c-${it.id}" }) { category ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(category.name)
                    Text("Category", color = Color.Gray, fontSize = 12.sp)
                }
                TextButton(onClick = { onRestoreCategory(category.id) }) { Text("Restore") }
            }
        }
        items(lists, key = { "l-${it.id}" }) { list ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(list.name)
                    Text("List", color = Color.Gray, fontSize = 12.sp)
                }
                TextButton(onClick = { onRestoreList(list.id) }) { Text("Restore") }
            }
        }
    }
}

@Composable
fun JournalSplitPane(
    history: @Composable () -> Unit,
    editor: @Composable () -> Unit,
) {
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxSize()) { history() }
        Box(Modifier.width(1.dp).fillMaxSize().background(MaterialTheme.colorScheme.outline))
        Box(Modifier.weight(1f).fillMaxSize()) { editor() }
    }
}
