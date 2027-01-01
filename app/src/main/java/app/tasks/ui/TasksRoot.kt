package app.tasks.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.ViewWeek
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import app.tasks.TasksApplication
import app.tasks.backup.BackupJson
import app.tasks.data.ChecklistItemEntity
import app.tasks.data.HabitEntity
import app.tasks.data.Snapshot
import app.tasks.data.TaskEntity
import app.tasks.data.TasksRepository
import app.tasks.domain.AppLayout
import app.tasks.domain.HabitOrder
import app.tasks.domain.HabitSchedule
import app.tasks.domain.HabitStreaks
import app.tasks.domain.HabitXlsx
import app.tasks.domain.Priority
import app.tasks.domain.RepeatKind
import app.tasks.domain.RepeatRule
import app.tasks.domain.SmartView
import app.tasks.domain.ThemeMode
import app.tasks.BuildConfig
import app.tasks.update.AppUpdater
import app.tasks.update.ReleaseFeeds
import kotlinx.coroutines.launch
import java.io.File
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

internal sealed class Dest {
    data class Smart(val view: SmartView) : Dest()
    data class ListDest(val id: String) : Dest()
    data object Habits : Dest()
    data class HabitDest(val id: String) : Dest()
    data object Settings : Dest()
    data object History : Dest()
    data object Archive : Dest()
    data object ImportBackup : Dest()
}

internal fun Dest.encode(): String = when (this) {
    is Dest.Smart -> "smart:${view.name}"
    is Dest.ListDest -> "list:$id"
    Dest.Habits -> "habits"
    is Dest.HabitDest -> "habit:$id"
    Dest.Settings -> "settings"
    Dest.History -> "history"
    Dest.Archive -> "archive"
    Dest.ImportBackup -> "import"
}

internal fun decodeDest(raw: String?): Dest {
    if (raw.isNullOrBlank()) return Dest.Smart(SmartView.TODAY)
    return when {
        raw.startsWith("smart:") -> Dest.Smart(runCatching { SmartView.valueOf(raw.substringAfter(":")) }.getOrDefault(SmartView.TODAY))
        raw.startsWith("list:") -> Dest.ListDest(raw.substringAfter(":"))
        raw.startsWith("habit:") -> Dest.HabitDest(raw.substringAfter(":"))
        raw == "habits" -> Dest.Habits
        raw == "settings" -> Dest.Settings
        raw == "history" -> Dest.History
        raw == "archive" -> Dest.Archive
        raw == "import" -> Dest.ImportBackup
        else -> Dest.Smart(SmartView.TODAY)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksRoot(
    snapshot: Snapshot?,
    themeMode: ThemeMode,
    onTheme: (ThemeMode) -> Unit,
    openTaskId: String?,
) {
    val context = LocalContext.current
    val app = context.applicationContext as TasksApplication
    val scope = rememberCoroutineScope()
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val snackbar = remember { SnackbarHostState() }
    val wide = AppLayout.usesWideLayout(LocalConfiguration.current.screenWidthDp.toFloat())
    var tabName by rememberSaveable { mutableStateOf(AppTab.TASKS.name) }
    var destKey by rememberSaveable { mutableStateOf(Dest.Smart(SmartView.TODAY).encode()) }
    var lastTasksKey by rememberSaveable { mutableStateOf(Dest.Smart(SmartView.TODAY).encode()) }
    var editingId by rememberSaveable { mutableStateOf(openTaskId) }
    var overlayKey by rememberSaveable { mutableStateOf<String?>(null) }
    var moreOpen by rememberSaveable { mutableStateOf(false) }
    var quickAddOpen by rememberSaveable { mutableStateOf(false) }
    var quickAdd by rememberSaveable { mutableStateOf("") }
    var search by rememberSaveable { mutableStateOf("") }
    var calendarMonth by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    var calendarDay by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var selectedHabitId by rememberSaveable { mutableStateOf<String?>(null) }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    val today = LocalDate.now()
    val tab = runCatching { AppTab.valueOf(tabName) }.getOrDefault(AppTab.TASKS)
    val dest = decodeDest(destKey)
    val overlay = overlayKey?.let { decodeDest(it) }

    LaunchedEffect(openTaskId) { if (openTaskId != null) editingId = openTaskId }
    LaunchedEffect(message) {
        val text = message ?: return@LaunchedEffect
        snackbar.showSnackbar(text)
        message = null
    }

    if (snapshot == null) {
        Box(Modifier.fillMaxSize().statusBarsPadding(), contentAlignment = Alignment.Center) { Text("Loading") }
        return
    }

    fun selectTasksDest(next: Dest) {
        destKey = next.encode()
        if (next is Dest.Smart || next is Dest.ListDest) lastTasksKey = next.encode()
        tabName = AppTab.TASKS.name
        overlayKey = null
    }

    val title = when {
        overlay != null -> overlayTitle(overlay, snapshot)
        tab == AppTab.CALENDAR -> "Calendar"
        tab == AppTab.HABITS -> snapshot.habits.firstOrNull { it.id == selectedHabitId }?.name ?: "Habits"
        tab == AppTab.SEARCH -> "Search"
        else -> overlayTitle(dest, snapshot)
    }

    val taskDest = if (dest is Dest.Smart || dest is Dest.ListDest) dest else decodeDest(lastTasksKey)
    val visibleTasks = remember(snapshot, taskDest, today) { filterTasks(snapshot, taskDest, today) }
    val currentListId = when (taskDest) {
        is Dest.ListDest -> taskDest.id
        else -> snapshot.lists.firstOrNull { it.isInbox }?.id
    }
    val showFab = overlay == null && tab != AppTab.HABITS && !(wide && editingId != null && tab == AppTab.TASKS)
    val selectedTab = if (moreOpen) AppTab.MORE else tab

    val drawerCallbacks = DrawerCallbacks(
        onSelect = {
            selectTasksDest(it)
            scope.launch { drawer.close() }
        },
        onAddList = { name, categoryId -> scope.launch { app.repository.addList(name, categoryId) } },
        onAddCategory = { name -> scope.launch { app.repository.addCategory(name) } },
        onRenameList = { id, name -> scope.launch { app.repository.renameList(id, name) } },
        onArchiveList = { id -> scope.launch { app.repository.archiveList(id, true) } },
        onMoveList = { id, delta -> scope.launch { app.repository.moveList(id, delta) } },
        onRenameCategory = { id, name -> scope.launch { app.repository.renameCategory(id, name) } },
        onArchiveCategory = { id -> scope.launch { app.repository.archiveCategory(id, true) } },
        onMoveCategory = { id, delta -> scope.launch { app.repository.moveCategory(id, delta) } },
    )

    val onToggle: (TaskEntity) -> Unit = { task ->
        scope.launch {
            if (task.completed) app.repository.uncompleteTask(task.id) else app.repository.completeTask(task.id)
            app.scheduler.rescheduleAll()
        }
    }

    @Composable
    fun MainScaffold() {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                TopAppBar(
                    title = { Text(title, fontWeight = FontWeight.SemiBold) },
                    navigationIcon = {
                        when {
                            overlay != null || (!wide && tab == AppTab.HABITS && selectedHabitId != null) -> {
                                IconButton(onClick = {
                                    overlayKey = null
                                    if (tab == AppTab.HABITS) selectedHabitId = null
                                }) {
                                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                                }
                            }
                            !wide && tab == AppTab.TASKS -> {
                                IconButton(onClick = { scope.launch { drawer.open() } }) {
                                    Icon(Icons.Outlined.Menu, contentDescription = "Lists")
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                )
            },
            bottomBar = {
                if (!wide) {
                    TasksBottomBar(selectedTab) { next ->
                        if (next == AppTab.MORE) {
                            moreOpen = true
                        } else {
                            moreOpen = false
                            overlayKey = null
                            tabName = next.name
                            if (next == AppTab.TASKS) destKey = lastTasksKey
                            if (next != AppTab.HABITS) selectedHabitId = null
                        }
                    }
                }
            },
            snackbarHost = {
                SnackbarHost(snackbar, Modifier.padding(bottom = if (wide) bottomSafePadding() else 8.dp))
            },
            floatingActionButton = {
                if (showFab) {
                    QuickAddFab(
                        onClick = { quickAddOpen = true },
                        modifier = Modifier.padding(bottom = if (wide) bottomSafePadding() else 4.dp),
                    )
                }
            },
        ) { padding ->
            Box(Modifier.padding(padding).fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                AppBody(
                    snapshot = snapshot,
                    wide = wide,
                    tab = tab,
                    dest = taskDest,
                    overlay = overlay,
                    visibleTasks = visibleTasks,
                    editingId = editingId,
                    search = search,
                    calendarMonth = YearMonth.parse(calendarMonth),
                    calendarDay = LocalDate.parse(calendarDay),
                    selectedHabitId = selectedHabitId,
                    today = today,
                    themeMode = themeMode,
                    message = message,
                    drawerCallbacks = drawerCallbacks,
                    onTheme = onTheme,
                    onToggle = onToggle,
                    onOpenTask = { editingId = it.id },
                    onSearch = { search = it },
                    onMonth = { calendarMonth = it.toString() },
                    onDay = { calendarDay = it.toString() },
                    onOpenHabit = { selectedHabitId = it },
                    onMessage = { message = it },
                    onCloseEditor = { editingId = null },
                )
            }
        }
    }

    if (!wide && tab == AppTab.TASKS && overlay == null) {
        ModalNavigationDrawer(
            drawerState = drawer,
            drawerContent = {
                ModalDrawerSheet(Modifier.width(300.dp).statusBarsPadding().padding(bottom = bottomSafePadding())) {
                    DrawerPane(snapshot, taskDest, drawerCallbacks)
                }
            },
        ) { MainScaffold() }
    } else {
        Row(Modifier.fillMaxSize()) {
            if (wide) {
                TasksNavigationRail(selectedTab) { next ->
                    if (next == AppTab.MORE) {
                        moreOpen = true
                    } else {
                        moreOpen = false
                        overlayKey = null
                        tabName = next.name
                        if (next == AppTab.TASKS) destKey = lastTasksKey
                        if (next != AppTab.HABITS) selectedHabitId = null
                    }
                }
            }
            Box(Modifier.weight(1f).fillMaxSize()) { MainScaffold() }
        }
    }

    if (moreOpen) {
        MoreSheet(
            onDismiss = { moreOpen = false },
            onSettings = { moreOpen = false; overlayKey = Dest.Settings.encode() },
            onImportBackup = { moreOpen = false; overlayKey = Dest.ImportBackup.encode() },
            onCompleted = { moreOpen = false; overlayKey = Dest.History.encode() },
            onArchive = { moreOpen = false; overlayKey = Dest.Archive.encode() },
        )
    }

    if (quickAddOpen) {
        QuickAddSheet(
            value = quickAdd,
            onValue = { quickAdd = it },
            onDismiss = { quickAddOpen = false },
            onAdd = {
                val listId = currentListId ?: return@QuickAddSheet
                val due = when {
                    tab == AppTab.CALENDAR -> LocalDate.parse(calendarDay)
                    taskDest == Dest.Smart(SmartView.TODAY) -> today
                    else -> null
                }
                scope.launch {
                    app.repository.addTask(quickAdd, listId, due)
                    app.scheduler.rescheduleAll()
                    quickAdd = ""
                    quickAddOpen = false
                }
            },
        )
    }

    if (!wide) {
        editingId?.let { id ->
            val detailTask = snapshot.tasks.firstOrNull { it.id == id }
            if (detailTask != null) {
                TaskEditor(
                    task = detailTask,
                    snapshot = snapshot,
                    embedded = false,
                    onDismiss = { editingId = null },
                    onSave = { updated, reminders, checklist, tags ->
                        scope.launch {
                            app.repository.saveTask(updated, reminders, checklist, tags)
                            app.scheduler.rescheduleAll()
                            editingId = null
                        }
                    },
                    onDelete = {
                        scope.launch {
                            app.repository.deleteTask(id)
                            app.scheduler.rescheduleAll()
                            editingId = null
                        }
                    },
                )
            }
        }
    }
}

private fun overlayTitle(dest: Dest, snapshot: Snapshot): String = when (dest) {
    is Dest.Smart -> when (dest.view) {
        SmartView.TODAY -> "Today"
        SmartView.NEXT_7 -> "Next 7 Days"
        SmartView.ALL -> "All"
        SmartView.INBOX -> "Inbox"
        SmartView.COMPLETED -> "Completed"
    }
    is Dest.ListDest -> snapshot.lists.firstOrNull { it.id == dest.id }?.name ?: "List"
    Dest.Habits -> "Habits"
    is Dest.HabitDest -> snapshot.habits.firstOrNull { it.id == dest.id }?.name ?: "Habit"
    Dest.Settings -> "Settings"
    Dest.History -> "Completed"
    Dest.Archive -> "Archive"
    Dest.ImportBackup -> "Import/Backup"
}

private data class DrawerCallbacks(
    val onSelect: (Dest) -> Unit,
    val onAddList: (String, String?) -> Unit,
    val onAddCategory: (String) -> Unit,
    val onRenameList: (String, String) -> Unit,
    val onArchiveList: (String) -> Unit,
    val onMoveList: (String, Int) -> Unit,
    val onRenameCategory: (String, String) -> Unit,
    val onArchiveCategory: (String) -> Unit,
    val onMoveCategory: (String, Int) -> Unit,
)

@Composable
private fun DrawerPane(snapshot: Snapshot, dest: Dest, callbacks: DrawerCallbacks) {
    DrawerContent(
        snapshot, dest, callbacks.onSelect, callbacks.onAddList, callbacks.onAddCategory,
        callbacks.onRenameList, callbacks.onArchiveList, callbacks.onMoveList,
        callbacks.onRenameCategory, callbacks.onArchiveCategory, callbacks.onMoveCategory,
    )
}

@Composable
private fun AppBody(
    snapshot: Snapshot,
    wide: Boolean,
    tab: AppTab,
    dest: Dest,
    overlay: Dest?,
    visibleTasks: List<TaskEntity>,
    editingId: String?,
    search: String,
    calendarMonth: YearMonth,
    calendarDay: LocalDate,
    selectedHabitId: String?,
    today: LocalDate,
    themeMode: ThemeMode,
    message: String?,
    drawerCallbacks: DrawerCallbacks,
    onTheme: (ThemeMode) -> Unit,
    onToggle: (TaskEntity) -> Unit,
    onOpenTask: (TaskEntity) -> Unit,
    onSearch: (String) -> Unit,
    onMonth: (YearMonth) -> Unit,
    onDay: (LocalDate) -> Unit,
    onOpenHabit: (String) -> Unit,
    onMessage: (String?) -> Unit,
    onCloseEditor: () -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as TasksApplication
    val scope = rememberCoroutineScope()

    if (overlay != null) {
        OverlayBody(overlay, snapshot, themeMode, message, today, onTheme, onMessage, onToggle, onOpenTask)
        return
    }

    when (tab) {
        AppTab.TASKS, AppTab.MORE -> {
            if (wide) {
                Row(Modifier.fillMaxSize()) {
                    Column(
                        Modifier.width(280.dp).fillMaxHeight().background(MaterialTheme.colorScheme.surface)
                            .padding(bottom = bottomSafePadding()),
                    ) {
                        DrawerPane(snapshot, dest, drawerCallbacks)
                    }
                    Box(Modifier.width(1.dp).fillMaxHeight().background(MaterialTheme.colorScheme.outline))
                    Box(Modifier.weight(1f).fillMaxSize()) {
                        TaskListPane(visibleTasks, snapshot, true, onToggle, onOpenTask)
                    }
                    val detailTask = editingId?.let { id -> snapshot.tasks.firstOrNull { it.id == id } }
                    if (detailTask != null) {
                        Box(Modifier.width(1.dp).fillMaxHeight().background(MaterialTheme.colorScheme.outline))
                        Box(Modifier.weight(1f).fillMaxSize()) {
                            TaskEditor(
                                task = detailTask,
                                snapshot = snapshot,
                                embedded = true,
                                onDismiss = onCloseEditor,
                                onSave = { updated, reminders, checklist, tags ->
                                    scope.launch {
                                        app.repository.saveTask(updated, reminders, checklist, tags)
                                        app.scheduler.rescheduleAll()
                                    }
                                },
                                onDelete = {
                                    scope.launch {
                                        app.repository.deleteTask(detailTask.id)
                                        app.scheduler.rescheduleAll()
                                        onCloseEditor()
                                    }
                                },
                            )
                        }
                    }
                }
            } else {
                TaskListPane(visibleTasks, snapshot, true, onToggle, onOpenTask)
            }
        }
        AppTab.CALENDAR -> CalendarPane(
            snapshot, calendarMonth, calendarDay, onMonth, onDay, onToggle, onOpenTask,
        )
        AppTab.SEARCH -> SearchPane(snapshot, search, onSearch, onToggle, onOpenTask)
        AppTab.HABITS -> {
            val journal = snapshot.habits.firstOrNull { it.isJournal }
            val openId = selectedHabitId ?: if (wide) journal?.id else null
            val habit = snapshot.habits.firstOrNull { it.id == openId }
            if (wide) {
                Row(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(0.9f).fillMaxSize()) {
                        HabitsPane(snapshot, today, onOpen = { onOpenHabit(it.id) }, onCheck = { item ->
                            scope.launch {
                                app.repository.checkInHabit(item.id, today, "")
                                app.scheduler.rescheduleAll()
                            }
                        }, onAdd = { name, schedule, reminder ->
                            scope.launch {
                                app.repository.addHabit(name, schedule, reminder)
                                app.scheduler.rescheduleAll()
                            }
                        })
                    }
                    Box(Modifier.width(1.dp).fillMaxHeight().background(MaterialTheme.colorScheme.outline))
                    Box(Modifier.weight(1.1f).fillMaxSize()) {
                        if (habit != null) {
                            HabitDetailPane(
                                habit, snapshot, today,
                                splitJournal = habit.isJournal,
                                onSave = { date, log ->
                                    scope.launch {
                                        app.repository.checkInHabit(habit.id, date, log)
                                        app.scheduler.rescheduleAll()
                                    }
                                },
                                onExport = { start, end, markdown -> shareJournal(context, snapshot, habit, start, end, markdown) },
                                onUpdate = { updated ->
                                    scope.launch {
                                        app.repository.updateHabit(updated)
                                        app.scheduler.rescheduleAll()
                                    }
                                },
                            )
                        } else {
                            Text("Select a habit", Modifier.padding(24.dp), color = Color.Gray)
                        }
                    }
                }
            } else if (habit != null) {
                HabitDetailPane(
                    habit, snapshot, today, splitJournal = false,
                    onSave = { date, log ->
                        scope.launch {
                            app.repository.checkInHabit(habit.id, date, log)
                            app.scheduler.rescheduleAll()
                        }
                    },
                    onExport = { start, end, markdown -> shareJournal(context, snapshot, habit, start, end, markdown) },
                    onUpdate = { updated ->
                        scope.launch {
                            app.repository.updateHabit(updated)
                            app.scheduler.rescheduleAll()
                        }
                    },
                )
            } else {
                HabitsPane(snapshot, today, onOpen = { onOpenHabit(it.id) }, onCheck = { item ->
                    scope.launch {
                        app.repository.checkInHabit(item.id, today, "")
                        app.scheduler.rescheduleAll()
                    }
                }, onAdd = { name, schedule, reminder ->
                    scope.launch {
                        app.repository.addHabit(name, schedule, reminder)
                        app.scheduler.rescheduleAll()
                    }
                })
            }
        }
    }
}

@Composable
private fun OverlayBody(
    overlay: Dest,
    snapshot: Snapshot,
    themeMode: ThemeMode,
    message: String?,
    today: LocalDate,
    onTheme: (ThemeMode) -> Unit,
    onMessage: (String?) -> Unit,
    onToggle: (TaskEntity) -> Unit,
    onOpenTask: (TaskEntity) -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as TasksApplication
    val scope = rememberCoroutineScope()
    when (overlay) {
        Dest.Settings -> SettingsPane(
            themeMode, onTheme, message,
            onImportCsv = { text ->
                scope.launch {
                    onMessage(runCatching { app.repository.importTickTick(text) }.getOrElse { it.message })
                    app.scheduler.rescheduleAll()
                }
            },
            onImportHabits = { bytes ->
                scope.launch { onMessage(runCatching { app.repository.importHabits(HabitXlsx.parse(bytes)) }.getOrElse { it.message }) }
            },
            onBackup = { uri ->
                scope.launch {
                    val json = BackupJson.encode(app.repository.currentSnapshot(), Instant.now().toString())
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                    onMessage("Backup saved")
                }
            },
            onRestore = { text ->
                scope.launch {
                    onMessage(
                        runCatching {
                            app.repository.replaceAll(BackupJson.decode(text))
                            app.scheduler.rescheduleAll()
                            "Backup restored"
                        }.getOrElse { it.message },
                    )
                }
            },
            onDriveBackup = {
                scope.launch {
                    val json = BackupJson.encode(app.repository.currentSnapshot(), Instant.now().toString())
                    onMessage(app.drive.upload(json).exceptionOrNull()?.message ?: "Drive backup finished")
                }
            },
            onDriveRestore = {
                scope.launch {
                    onMessage(
                        app.drive.download().fold(
                            onSuccess = { text ->
                                runCatching {
                                    app.repository.replaceAll(BackupJson.decode(text))
                                    app.scheduler.rescheduleAll()
                                    "Drive backup restored"
                                }.getOrElse { it.message }
                            },
                            onFailure = { it.message },
                        ),
                    )
                }
            },
        )
        Dest.ImportBackup -> SettingsPane(
            themeMode, onTheme, message,
            onImportCsv = { text ->
                scope.launch {
                    onMessage(runCatching { app.repository.importTickTick(text) }.getOrElse { it.message })
                    app.scheduler.rescheduleAll()
                }
            },
            onImportHabits = { bytes ->
                scope.launch { onMessage(runCatching { app.repository.importHabits(HabitXlsx.parse(bytes)) }.getOrElse { it.message }) }
            },
            onBackup = { uri ->
                scope.launch {
                    val json = BackupJson.encode(app.repository.currentSnapshot(), Instant.now().toString())
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                    onMessage("Backup saved")
                }
            },
            onRestore = { text ->
                scope.launch {
                    onMessage(
                        runCatching {
                            app.repository.replaceAll(BackupJson.decode(text))
                            app.scheduler.rescheduleAll()
                            "Backup restored"
                        }.getOrElse { it.message },
                    )
                }
            },
            onDriveBackup = {
                scope.launch {
                    val json = BackupJson.encode(app.repository.currentSnapshot(), Instant.now().toString())
                    onMessage(app.drive.upload(json).exceptionOrNull()?.message ?: "Drive backup finished")
                }
            },
            onDriveRestore = {
                scope.launch {
                    onMessage(
                        app.drive.download().fold(
                            onSuccess = { text ->
                                runCatching {
                                    app.repository.replaceAll(BackupJson.decode(text))
                                    app.scheduler.rescheduleAll()
                                    "Drive backup restored"
                                }.getOrElse { it.message }
                            },
                            onFailure = { it.message },
                        ),
                    )
                }
            },
        )
        Dest.History -> HistoryPane(snapshot)
        Dest.Archive -> ArchivePane(
            snapshot,
            onRestoreList = { id -> scope.launch { app.repository.archiveList(id, false) } },
            onRestoreCategory = { id -> scope.launch { app.repository.archiveCategory(id, false) } },
        )
        is Dest.HabitDest -> {
            val habit = snapshot.habits.firstOrNull { it.id == overlay.id }
            if (habit != null) {
                HabitDetailPane(
                    habit, snapshot, today, splitJournal = false,
                    onSave = { date, log ->
                        scope.launch {
                            app.repository.checkInHabit(habit.id, date, log)
                            app.scheduler.rescheduleAll()
                        }
                    },
                    onExport = { start, end, markdown -> shareJournal(context, snapshot, habit, start, end, markdown) },
                    onUpdate = { updated ->
                        scope.launch {
                            app.repository.updateHabit(updated)
                            app.scheduler.rescheduleAll()
                        }
                    },
                )
            }
        }
        else -> TaskListPane(filterTasks(snapshot, overlay, today), snapshot, true, onToggle, onOpenTask)
    }
}

internal fun filterTasks(snapshot: Snapshot, dest: Dest, today: LocalDate): List<TaskEntity> {
    val tasks = snapshot.tasks
    return when (dest) {
        is Dest.ListDest -> tasks.filter { it.listId == dest.id }
        is Dest.Smart -> when (dest.view) {
            SmartView.TODAY -> tasks.filter { !it.completed && it.dueEpochDay != null && it.dueEpochDay <= today.toEpochDay() }
            SmartView.NEXT_7 -> {
                val end = today.plusDays(7).toEpochDay()
                tasks.filter { !it.completed && it.dueEpochDay != null && it.dueEpochDay in today.toEpochDay()..end }
            }
            SmartView.ALL -> tasks.filter { !it.completed }
            SmartView.INBOX -> tasks.filter { task -> snapshot.lists.firstOrNull { it.id == task.listId }?.isInbox == true }
            SmartView.COMPLETED -> tasks.filter { it.completed }
        }
        else -> emptyList()
    }.sortedWith(compareBy<TaskEntity> { it.completed }.thenBy { it.parentId != null }.thenBy { it.dueEpochDay ?: Long.MAX_VALUE }.thenByDescending { it.priority })
}

@Composable
internal fun DrawerContent(
    snapshot: Snapshot,
    dest: Dest,
    onSelect: (Dest) -> Unit,
    onAddList: (String, String?) -> Unit,
    onAddCategory: (String) -> Unit,
    onRenameList: (String, String) -> Unit,
    onArchiveList: (String) -> Unit,
    onMoveList: (String, Int) -> Unit,
    onRenameCategory: (String, String) -> Unit,
    onArchiveCategory: (String) -> Unit,
    onMoveCategory: (String, Int) -> Unit,
) {
    var prompt by remember { mutableStateOf<String?>(null) }
    var promptValue by remember { mutableStateOf("") }
    var promptCategory by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxHeight().verticalScroll(rememberScrollState()).padding(vertical = 12.dp)) {
        Text("Tasks", Modifier.padding(horizontal = 20.dp, vertical = 12.dp), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Accent)
        DrawerRow("Today", Icons.Outlined.Today, dest == Dest.Smart(SmartView.TODAY)) { onSelect(Dest.Smart(SmartView.TODAY)) }
        DrawerRow("Next 7 Days", Icons.Outlined.ViewWeek, dest == Dest.Smart(SmartView.NEXT_7)) { onSelect(Dest.Smart(SmartView.NEXT_7)) }
        DrawerRow("All", Icons.Outlined.CalendarMonth, dest == Dest.Smart(SmartView.ALL)) { onSelect(Dest.Smart(SmartView.ALL)) }
        DrawerRow("Inbox", Icons.Outlined.Inbox, dest == Dest.Smart(SmartView.INBOX) || dest == Dest.ListDest(snapshot.lists.firstOrNull { it.isInbox }?.id ?: "")) {
            onSelect(Dest.Smart(SmartView.INBOX))
        }
        DrawerRow("Habits", Icons.Outlined.Check, dest == Dest.Habits) { onSelect(Dest.Habits) }
        snapshot.habits.firstOrNull { it.isJournal }?.let { journal ->
            DrawerRow("Journal", Icons.Outlined.CalendarMonth, dest == Dest.HabitDest(journal.id)) {
                onSelect(Dest.HabitDest(journal.id))
            }
        }
        DrawerRow("Completed", Icons.Outlined.Check, dest == Dest.History) { onSelect(Dest.History) }
        DrawerRow("Settings", Icons.Outlined.Settings, dest == Dest.Settings) { onSelect(Dest.Settings) }
        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        snapshot.lists.filter { it.isInbox }.forEach { list ->
            // Inbox already shown above.
        }
        snapshot.categories.filter { !it.archived }.sortedBy { it.sortOrder }.forEach { category ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(category.name.uppercase(), Modifier.weight(1f), fontSize = 12.sp, color = Color.Gray, fontWeight = FontWeight.SemiBold)
                Text("↑", Modifier.clickable { onMoveCategory(category.id, -1) }.padding(4.dp), color = Color.Gray)
                Text("↓", Modifier.clickable { onMoveCategory(category.id, 1) }.padding(4.dp), color = Color.Gray)
                Text("✎", Modifier.clickable { prompt = "rename-cat:${category.id}"; promptValue = category.name }.padding(4.dp), color = Color.Gray)
                Text("⌫", Modifier.clickable { onArchiveCategory(category.id) }.padding(4.dp), color = Color.Gray)
            }
            snapshot.lists.filter { it.categoryId == category.id && !it.archived && !it.isInbox }.sortedBy { it.sortOrder }.forEach { list ->
                ListDrawerRow(list.name, dest == Dest.ListDest(list.id), { onSelect(Dest.ListDest(list.id)) }, {
                    onMoveList(list.id, -1)
                }, { onMoveList(list.id, 1) }, {
                    prompt = "rename-list:${list.id}"; promptValue = list.name
                }, { onArchiveList(list.id) })
            }
            Text("+ List", Modifier.padding(start = 28.dp, bottom = 6.dp).clickable {
                prompt = "list"; promptCategory = category.id; promptValue = ""
            }, color = Accent, fontSize = 13.sp)
        }
        snapshot.lists.filter { it.categoryId == null && !it.isInbox && !it.archived }.forEach { list ->
            ListDrawerRow(list.name, dest == Dest.ListDest(list.id), { onSelect(Dest.ListDest(list.id)) }, {
                onMoveList(list.id, -1)
            }, { onMoveList(list.id, 1) }, {
                prompt = "rename-list:${list.id}"; promptValue = list.name
            }, { onArchiveList(list.id) })
        }
        Text("+ Category", Modifier.padding(horizontal = 20.dp, vertical = 8.dp).clickable { prompt = "category"; promptValue = "" }, color = Accent)
        Text("+ List", Modifier.padding(horizontal = 20.dp, vertical = 4.dp).clickable { prompt = "list"; promptCategory = null; promptValue = "" }, color = Accent)
    }
    if (prompt != null) {
        AlertDialog(
            onDismissRequest = { prompt = null },
            title = { Text("Name") },
            text = { OutlinedTextField(promptValue, { promptValue = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    when {
                        prompt == "category" -> onAddCategory(promptValue)
                        prompt == "list" -> onAddList(promptValue, promptCategory)
                        prompt?.startsWith("rename-list:") == true -> onRenameList(prompt!!.substringAfter(":"), promptValue)
                        prompt?.startsWith("rename-cat:") == true -> onRenameCategory(prompt!!.substringAfter(":"), promptValue)
                    }
                    prompt = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { prompt = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun DrawerRow(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).background(if (selected) Accent.copy(alpha = 0.08f) else Color.Transparent)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) Accent else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, color = if (selected) Accent else MaterialTheme.colorScheme.onSurface, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
private fun ListDrawerRow(name: String, selected: Boolean, onClick: () -> Unit, up: () -> Unit, down: () -> Unit, rename: () -> Unit, archive: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).background(if (selected) Accent.copy(alpha = 0.08f) else Color.Transparent)
            .padding(start = 28.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, Modifier.weight(1f), color = if (selected) Accent else MaterialTheme.colorScheme.onSurface)
        Text("↑", Modifier.clickable(onClick = up).padding(4.dp), color = Color.Gray, fontSize = 12.sp)
        Text("↓", Modifier.clickable(onClick = down).padding(4.dp), color = Color.Gray, fontSize = 12.sp)
        Text("✎", Modifier.clickable(onClick = rename).padding(4.dp), color = Color.Gray, fontSize = 12.sp)
        Text("⌫", Modifier.clickable(onClick = archive).padding(4.dp), color = Color.Gray, fontSize = 12.sp)
    }
}

@Composable
internal fun TaskListPane(
    tasks: List<TaskEntity>,
    snapshot: Snapshot,
    showCompleted: Boolean,
    onToggle: (TaskEntity) -> Unit,
    onOpen: (TaskEntity) -> Unit,
) {
    val visibleIds = tasks.map { it.id }.toSet()
    val roots = tasks.filter { it.parentId == null || it.parentId !in visibleIds }
    val children = tasks.filter { it.parentId != null }.groupBy { it.parentId }
    val open = roots.filter { !it.completed }
    val done = roots.filter { it.completed }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 88.dp)) {
        items(open, key = { it.id }) { task ->
            Column {
                TaskRow(task, snapshot, onToggle, onOpen)
                children[task.id].orEmpty().forEach { child ->
                    TaskRow(child, snapshot, onToggle, onOpen, indent = true)
                }
            }
        }
        if (showCompleted && done.isNotEmpty()) {
            item { Text("Completed", Modifier.padding(horizontal = 20.dp, vertical = 12.dp), color = Color.Gray, fontSize = 13.sp) }
            items(done, key = { it.id }) { task ->
                Column {
                    TaskRow(task, snapshot, onToggle, onOpen)
                    children[task.id].orEmpty().forEach { child ->
                        TaskRow(child, snapshot, onToggle, onOpen, indent = true)
                    }
                }
            }
        }
        if (open.isEmpty() && done.isEmpty()) {
            item { Text("No tasks", Modifier.padding(24.dp), color = Color.Gray) }
        }
    }
}

@Composable
private fun TaskRow(
    task: TaskEntity,
    snapshot: Snapshot,
    onToggle: (TaskEntity) -> Unit,
    onOpen: (TaskEntity) -> Unit,
    indent: Boolean = false,
) {
    val priority = Priority.fromStorage(task.priority)
    val due = task.dueEpochDay?.let { LocalDate.ofEpochDay(it) }
    val listName = snapshot.lists.firstOrNull { it.id == task.listId }?.name
    val subtaskCount = snapshot.tasks.count { it.parentId == task.id && !it.completed }
    Row(
        Modifier.fillMaxWidth().clickable { onOpen(task) }.padding(start = if (indent) 44.dp else 16.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(22.dp).clip(CircleShape).border(1.6.dp, priorityColor(priority), CircleShape)
                .background(if (task.completed) priorityColor(priority) else Color.Transparent)
                .clickable { onToggle(task) },
            contentAlignment = Alignment.Center,
        ) {
            if (task.completed) Icon(Icons.Outlined.Check, contentDescription = "Completed", tint = Color.White, modifier = Modifier.size(14.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                task.title,
                textDecoration = if (task.completed) TextDecoration.LineThrough else null,
                color = if (task.completed) Color.Gray else MaterialTheme.colorScheme.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (due != null) Chip(dueLabel(due, task.dueMinuteOfDay), Accent)
                if (priority != Priority.NONE) Chip(priority.label, priorityColor(priority))
                if (RepeatRule.decode(task.repeatRule).isRepeating) Chip("Repeat", Color.Gray)
                if (subtaskCount > 0) Chip("$subtaskCount subtasks", Color.Gray)
                if (listName != null) Text(listName, fontSize = 12.sp, color = Color.Gray)
            }
        }
        if (priority != Priority.NONE) Icon(Icons.Outlined.Flag, contentDescription = null, tint = priorityColor(priority), modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun Chip(text: String, color: Color) {
    Text(
        text,
        color = color,
        fontSize = 12.sp,
        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(color.copy(alpha = 0.12f)).padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

private fun dueLabel(date: LocalDate, minute: Int?): String {
    val today = LocalDate.now()
    val day = when (date) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        today.minusDays(1) -> "Yesterday"
        else -> date.format(DateTimeFormatter.ofPattern("MMM d"))
    }
    val time = minute?.let { " %02d:%02d".format(it / 60, it % 60) }.orEmpty()
    return day + time
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickAddSheet(value: String, onValue: (String) -> Unit, onDismiss: () -> Unit, onAdd: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = bottomSafePadding()).imePadding(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value,
                onValue,
                Modifier.weight(1f),
                placeholder = { Text("Add a task") },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
            )
            IconButton(onClick = { if (value.isNotBlank()) onAdd() }) {
                Icon(Icons.Outlined.Add, contentDescription = "Add", tint = Accent)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TaskEditor(
    task: TaskEntity,
    snapshot: Snapshot,
    embedded: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (TaskEntity, List<Int>, List<ChecklistItemEntity>, List<String>) -> Unit,
    onDelete: () -> Unit,
) {
    var title by remember(task.id) { mutableStateOf(task.title) }
    var notes by remember(task.id) { mutableStateOf(task.notes) }
    var due by remember(task.id) { mutableStateOf(task.dueEpochDay?.let { LocalDate.ofEpochDay(it) }) }
    var time by remember(task.id) { mutableStateOf(task.dueMinuteOfDay?.let { LocalTime.of(it / 60, it % 60) }) }
    var priority by remember(task.id) { mutableStateOf(Priority.fromStorage(task.priority)) }
    var repeat by remember(task.id) { mutableStateOf(RepeatRule.decode(task.repeatRule)) }
    var reminders by remember(task.id) {
        mutableStateOf(snapshot.reminders.filter { it.taskId == task.id }.map { it.minutesBefore }.ifEmpty { emptyList() })
    }
    var checklist by remember(task.id) { mutableStateOf(snapshot.checklist.filter { it.taskId == task.id }) }
    var tags by remember(task.id) {
        val tagMap = snapshot.tags.associateBy { it.id }
        mutableStateOf(snapshot.taskTags.filter { it.taskId == task.id }.mapNotNull { tagMap[it.tagId]?.name }.joinToString(", "))
    }
    var newItem by remember { mutableStateOf("") }
    val weekdays = listOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var newSubtask by remember { mutableStateOf("") }
    var intervalText by remember(repeat.kind, repeat.interval) { mutableStateOf(repeat.interval.toString()) }
    val context = LocalContext.current
    val app = context.applicationContext as TasksApplication
    val scope = rememberCoroutineScope()
    val subtasks = snapshot.tasks.filter { it.parentId == task.id }

    val editorBody: @Composable () -> Unit = {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                Modifier.fillMaxSize()
                    .then(if (embedded) Modifier else Modifier.statusBarsPadding())
                    .padding(bottom = if (embedded) 8.dp else bottomSafePadding())
                    .imePadding(),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Text("Task", Modifier.weight(1f), fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                    TextButton(onClick = onDelete) { Text("Delete") }
                    TextButton(onClick = {
                        onSave(
                            task.copy(
                                title = title.trim().ifBlank { task.title },
                                notes = notes,
                                dueEpochDay = due?.toEpochDay(),
                                dueMinuteOfDay = time?.let { it.hour * 60 + it.minute },
                                allDay = time == null,
                                priority = priority.tickTickValue,
                                repeatRule = repeat.encode(),
                            ),
                            reminders,
                            checklist,
                            tags.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                        )
                    }) { Text("Save") }
                }
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(title, { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth().height(140.dp))
                    Text("Date", fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(due == LocalDate.now(), { due = LocalDate.now() }, { Text("Today") })
                        FilterChip(due == LocalDate.now().plusDays(1), { due = LocalDate.now().plusDays(1) }, { Text("Tomorrow") })
                        FilterChip(due != null && due != LocalDate.now() && due != LocalDate.now().plusDays(1), { showDatePicker = true }, {
                            Text(due?.format(DateTimeFormatter.ofPattern("MMM d")) ?: "Pick date")
                        })
                        FilterChip(due == null, { due = null; time = null }, { Text("No date") })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(time == null, { time = null }, { Text("All day") })
                        FilterChip(time != null, { showTimePicker = true }, {
                            Text(time?.let { "%02d:%02d".format(it.hour, it.minute) } ?: "Pick time")
                        })
                    }
                    Text("Priority", fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Priority.entries.forEach { p ->
                            FilterChip(priority == p, { priority = p }, { Text(p.label) })
                        }
                    }
                    Text("Reminders", fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "On time", 15 to "15 min", 60 to "1 hr", 1440 to "1 day").forEach { (mins, label) ->
                            FilterChip(mins in reminders, {
                                reminders = if (mins in reminders) reminders - mins else reminders + mins
                            }, { Text(label) })
                        }
                    }
                    Text("Repeat", fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(repeat.kind == RepeatKind.NONE, { repeat = RepeatRule() }, { Text("None") })
                        FilterChip(repeat.kind == RepeatKind.DAILY, { repeat = RepeatRule(RepeatKind.DAILY) }, { Text("Daily") })
                        FilterChip(repeat.kind == RepeatKind.WEEKLY, { repeat = RepeatRule(RepeatKind.WEEKLY, weekdays = setOf(due?.dayOfWeek ?: LocalDate.now().dayOfWeek)) }, { Text("Weekly") })
                        FilterChip(repeat.kind == RepeatKind.MONTHLY, { repeat = RepeatRule(RepeatKind.MONTHLY, monthDay = due?.dayOfMonth) }, { Text("Monthly") })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(repeat.kind == RepeatKind.YEARLY, { repeat = RepeatRule(RepeatKind.YEARLY) }, { Text("Yearly") })
                        FilterChip(repeat.kind == RepeatKind.EVERY_N_DAYS, { repeat = RepeatRule(RepeatKind.EVERY_N_DAYS, interval = repeat.interval.coerceAtLeast(2)) }, { Text("Every N days") })
                        FilterChip(repeat.kind == RepeatKind.AFTER_COMPLETION, { repeat = RepeatRule(RepeatKind.AFTER_COMPLETION, interval = repeat.interval.coerceAtLeast(1)) }, { Text("After done") })
                    }
                    if (repeat.kind == RepeatKind.WEEKLY) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            weekdays.forEach { day ->
                                FilterChip(day in repeat.weekdays, {
                                    val next = if (day in repeat.weekdays) repeat.weekdays - day else repeat.weekdays + day
                                    repeat = repeat.copy(weekdays = next)
                                }, { Text(day.name.take(2)) })
                            }
                        }
                    }
                    if (repeat.kind == RepeatKind.EVERY_N_DAYS || repeat.kind == RepeatKind.AFTER_COMPLETION || repeat.kind == RepeatKind.WEEKLY) {
                        OutlinedTextField(
                            intervalText,
                            {
                                intervalText = it.filter { ch -> ch.isDigit() }.take(3)
                                val n = intervalText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                                repeat = repeat.copy(interval = n)
                            },
                            label = { Text(if (repeat.kind == RepeatKind.WEEKLY) "Every N weeks" else "Interval (days)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                    }
                    OutlinedTextField(tags, { tags = it }, label = { Text("Tags") }, modifier = Modifier.fillMaxWidth())
                    Text("Subtasks", fontWeight = FontWeight.SemiBold)
                    subtasks.forEach { child ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (child.completed) "☑" else "☐", Modifier.clickable {
                                scope.launch {
                                    if (child.completed) app.repository.uncompleteTask(child.id) else app.repository.completeTask(child.id)
                                }
                            }.padding(end = 8.dp))
                            Text(child.title, Modifier.weight(1f), textDecoration = if (child.completed) TextDecoration.LineThrough else null)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(newSubtask, { newSubtask = it }, Modifier.weight(1f), placeholder = { Text("Subtask") }, singleLine = true)
                        TextButton(onClick = {
                            if (newSubtask.isNotBlank()) {
                                val titleToAdd = newSubtask.trim()
                                newSubtask = ""
                                scope.launch { app.repository.addSubtask(task.id, titleToAdd) }
                            }
                        }) { Text("Add") }
                    }
                    Text("Checklist", fontWeight = FontWeight.SemiBold)
                    checklist.forEach { item ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (item.done) "☑" else "☐", Modifier.clickable {
                                checklist = checklist.map { if (it.id == item.id) it.copy(done = !it.done) else it }
                            }.padding(end = 8.dp))
                            Text(item.title, Modifier.weight(1f))
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(newItem, { newItem = it }, Modifier.weight(1f), placeholder = { Text("Checklist item") }, singleLine = true)
                        TextButton(onClick = {
                            if (newItem.isNotBlank()) {
                                checklist = checklist + ChecklistItemEntity(TasksRepository.newId(), task.id, newItem.trim(), false, checklist.size)
                                newItem = ""
                            }
                        }) { Text("Add") }
                    }
                }
            }
        }
    }

    if (embedded) {
        editorBody()
    } else {
        Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            editorBody()
        }
    }

    if (showDatePicker) {
        val initial = (due ?: LocalDate.now()).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val picker = rememberDatePickerState(initialSelectedDateMillis = initial)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    picker.selectedDateMillis?.let { millis ->
                        due = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
        ) { DatePicker(state = picker) }
    }
    if (showTimePicker) {
        val picker = rememberTimePickerState(initialHour = time?.hour ?: 9, initialMinute = time?.minute ?: 0, is24Hour = true)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    time = LocalTime.of(picker.hour, picker.minute)
                    showTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("Cancel") } },
            text = { TimePicker(state = picker) },
        )
    }
}

@Composable
internal fun HabitsPane(
    snapshot: Snapshot,
    today: LocalDate,
    onOpen: (HabitEntity) -> Unit,
    onCheck: (HabitEntity) -> Unit,
    onAdd: (String, HabitSchedule, Int?) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var daily by remember { mutableStateOf(true) }
    var days by remember { mutableStateOf(setOf<DayOfWeek>()) }
    val weekdays = listOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
    Column(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f)) {
            items(HabitOrder.visible(snapshot.habits), key = { it.id }) { habit ->
                val done = snapshot.checkIns.any { it.habitId == habit.id && it.epochDay == today.toEpochDay() && it.completed }
                val dates = snapshot.checkIns.filter { it.habitId == habit.id && it.completed }.map { LocalDate.ofEpochDay(it.epochDay) }.toSet()
                val streak = HabitStreaks.currentStreak(HabitSchedule.decode(habit.schedule), dates, today)
                Row(
                    Modifier.fillMaxWidth().clickable { onOpen(habit) }.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(22.dp).clip(CircleShape).border(1.6.dp, Accent, CircleShape)
                            .background(if (done) Accent else Color.Transparent).clickable { onCheck(habit) },
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(habit.name, fontWeight = FontWeight.Medium)
                        Text("$streak day streak", color = Color.Gray, fontSize = 12.sp)
                    }
                }
            }
        }
        Column(Modifier.padding(12.dp).padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(name, { name = it }, Modifier.weight(1f), placeholder = { Text("New habit") }, singleLine = true)
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        val schedule = if (daily || days.isEmpty()) HabitSchedule(daily = true) else HabitSchedule(daily = false, weekdays = days)
                        onAdd(name, schedule, 9 * 60)
                        name = ""
                        daily = true
                        days = emptySet()
                    }
                }) { Text("Add") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(daily, { daily = true; days = emptySet() }, { Text("Daily") })
                FilterChip(!daily, { daily = false }, { Text("Chosen days") })
            }
            if (!daily) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    weekdays.forEach { day ->
                        FilterChip(day in days, {
                            days = if (day in days) days - day else days + day
                        }, { Text(day.name.take(2)) })
                    }
                }
            }
        }
    }
}

@Composable
internal fun HabitDetailPane(
    habit: HabitEntity,
    snapshot: Snapshot,
    today: LocalDate,
    splitJournal: Boolean = false,
    onSave: (LocalDate, String) -> Unit,
    onExport: (LocalDate, LocalDate, Boolean) -> Unit,
    onUpdate: (HabitEntity) -> Unit,
) {
    val existing = snapshot.checkIns.firstOrNull { it.habitId == habit.id && it.epochDay == today.toEpochDay() }
    var log by remember(habit.id, existing?.logText) { mutableStateOf(existing?.logText.orEmpty()) }
    var exportStart by remember { mutableStateOf(LocalDate.of(today.year, 1, 1).toString()) }
    var exportEnd by remember { mutableStateOf(LocalDate.of(today.year, 12, 31).toString()) }
    val schedule = HabitSchedule.decode(habit.schedule)
    var daily by remember(habit.id, habit.schedule) { mutableStateOf(schedule.daily) }
    var days by remember(habit.id, habit.schedule) { mutableStateOf(schedule.weekdays) }
    val weekdays = listOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
    val history = snapshot.checkIns.filter { it.habitId == habit.id }.sortedByDescending { it.epochDay }
    val historyList: @Composable () -> Unit = {
        LazyColumn(Modifier.fillMaxSize().padding(16.dp)) {
            item { Text("History", Modifier.padding(bottom = 6.dp), fontWeight = FontWeight.SemiBold) }
            items(history, key = { it.id }) { entry ->
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Text(LocalDate.ofEpochDay(entry.epochDay).toString(), fontWeight = FontWeight.Medium)
                    if (entry.logText.isNotBlank()) Text(entry.logText, color = MaterialTheme.colorScheme.onSurface)
                    else Text(if (entry.completed) "Checked in" else "Missed", color = Color.Gray)
                }
                HorizontalDivider()
            }
        }
    }
    val journalEditor: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState())) {
            Text("Today", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
            OutlinedTextField(
                log,
                { log = it },
                Modifier.fillMaxWidth().height(180.dp),
                placeholder = { Text("Write today's journal") },
            )
            Button(onClick = { onSave(today, log) }, Modifier.padding(vertical = 8.dp)) { Text("Save entry") }
            Text("Export range", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(exportStart, { exportStart = it }, Modifier.weight(1f), label = { Text("From") }, singleLine = true)
                OutlinedTextField(exportEnd, { exportEnd = it }, Modifier.weight(1f), label = { Text("To") }, singleLine = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = {
                    val start = runCatching { LocalDate.parse(exportStart) }.getOrDefault(LocalDate.of(today.year, 1, 1))
                    val end = runCatching { LocalDate.parse(exportEnd) }.getOrDefault(LocalDate.of(today.year, 12, 31))
                    onExport(start, end, true)
                }) { Text("Export Markdown") }
                TextButton(onClick = {
                    val start = runCatching { LocalDate.parse(exportStart) }.getOrDefault(LocalDate.of(today.year, 1, 1))
                    val end = runCatching { LocalDate.parse(exportEnd) }.getOrDefault(LocalDate.of(today.year, 12, 31))
                    onExport(start, end, false)
                }) { Text("Export JSON") }
            }
        }
    }
    if (habit.isJournal && splitJournal) {
        JournalSplitPane(history = historyList, editor = journalEditor)
        return
    }
    Column(Modifier.fillMaxSize().padding(if (habit.isJournal) 0.dp else 16.dp)) {
        if (habit.isJournal) {
            journalEditor()
        } else {
            Button(onClick = { onSave(today, log) }) { Text(if (existing?.completed == true) "Checked in today" else "Check in") }
            Text("Schedule", Modifier.padding(top = 12.dp), fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(daily, {
                    daily = true
                    onUpdate(habit.copy(schedule = HabitSchedule(daily = true).encode()))
                }, { Text("Daily") })
                FilterChip(!daily, { daily = false }, { Text("Chosen days") })
            }
            if (!daily) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    weekdays.forEach { day ->
                        FilterChip(day in days, {
                            days = if (day in days) days - day else days + day
                            onUpdate(habit.copy(schedule = HabitSchedule(daily = false, weekdays = days).encode()))
                        }, { Text(day.name.take(2)) })
                    }
                }
            }
        }
        Box(Modifier.weight(1f)) { historyList() }
    }
}

@Composable
internal fun HistoryPane(snapshot: Snapshot) {
    LazyColumn(Modifier.fillMaxSize()) {
        items(snapshot.completions, key = { it.id }) { item ->
            Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text(item.title)
                Text(Instant.ofEpochMilli(item.completedAt).atZone(ZoneId.systemDefault()).toLocalDate().toString(), color = Color.Gray, fontSize = 12.sp)
            }
        }
    }
}

@Composable
internal fun SettingsPane(
    themeMode: ThemeMode,
    onTheme: (ThemeMode) -> Unit,
    message: String?,
    onImportCsv: (String) -> Unit,
    onImportHabits: (ByteArray) -> Unit,
    onBackup: (Uri) -> Unit,
    onRestore: (String) -> Unit,
    onDriveBackup: () -> Unit,
    onDriveRestore: () -> Unit,
) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("tasks", android.content.Context.MODE_PRIVATE)
    var feed by remember {
        mutableStateOf(
            prefs.getString("updateFeed", null)?.takeIf { it.isNotBlank() }
                ?: BuildConfig.UPDATE_FEED_URL.ifBlank { ReleaseFeeds.DEFAULT_FEED_URL },
        )
    }
    var updateStatus by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val csvPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { onImportCsv(it.readText()) }
    }
    val habitPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        context.contentResolver.openInputStream(uri)?.use { onImportHabits(it.readBytes()) }
    }
    val backupCreate = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(onBackup)
    }
    val restorePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { onRestore(it.readText()) }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Appearance", fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(themeMode == mode, { onTheme(mode) }, { Text(mode.name.lowercase().replaceFirstChar { it.titlecase() }) })
            }
        }
        Text("Import", fontWeight = FontWeight.SemiBold)
        Button(onClick = { csvPicker.launch(arrayOf("text/*", "text/csv", "application/csv")) }) { Text("Import TickTick backup CSV") }
        Button(onClick = { habitPicker.launch(arrayOf("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "application/octet-stream")) }) {
            Text("Import TickTick habits Excel")
        }
        Text("Backup", fontWeight = FontWeight.SemiBold)
        Button(onClick = { backupCreate.launch("tasks-backup.json") }) { Text("Save backup file") }
        Button(onClick = { restorePicker.launch(arrayOf("application/json", "text/*")) }) { Text("Restore backup file") }
        Button(onClick = onDriveBackup) { Text("Back up to Google Drive") }
        Button(onClick = onDriveRestore) { Text("Restore from Google Drive") }
        Text("Drive app-data backup stays off until an OAuth client is added. Manual backup can still be saved into Google Drive with the file picker.", color = Color.Gray, fontSize = 13.sp)
        Text("Updates", fontWeight = FontWeight.SemiBold)
        OutlinedTextField(feed, {
            feed = it
            prefs.edit().putString("updateFeed", it).apply()
        }, label = { Text("Releases feed URL") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            scope.launch {
                val updater = AppUpdater(context)
                if (!updater.canRequestInstalls()) {
                    context.startActivity(updater.installPermissionIntent())
                    updateStatus = "Allow Tasks to install updates, then check again"
                    return@launch
                }
                prefs.edit().putString("updateFeed", feed).apply()
                updateStatus = updater.check(feed).fold(
                    onSuccess = { release ->
                        if (release == null) "Up to date"
                        else updater.downloadAndInstall(release).fold({ "Installing ${release.versionName}" }, { it.message ?: "Update failed" })
                    },
                    onFailure = { it.message ?: "Update check failed" },
                )
            }
        }) { Text("Check for updates") }
        if (updateStatus.isNotBlank()) Text(updateStatus)
        if (!message.isNullOrBlank()) Text(message, color = Accent)
    }
}

private fun shareJournal(
    context: android.content.Context,
    snapshot: Snapshot,
    habit: HabitEntity,
    start: LocalDate,
    end: LocalDate,
    markdown: Boolean,
) {
    val entries = snapshot.checkIns.filter {
        it.habitId == habit.id && it.epochDay in start.toEpochDay()..end.toEpochDay()
    }.sortedBy { it.epochDay }
    val body = if (markdown) {
        buildString {
            append("# Journal ${start.year}\n\n")
            entries.forEach {
                append("## ${LocalDate.ofEpochDay(it.epochDay)}\n\n")
                append(it.logText.ifBlank { "(no text)" })
                append("\n\n")
            }
        }
    } else {
        entries.joinToString(prefix = "[\n", postfix = "\n]", separator = ",\n") {
            """  {"date":"${LocalDate.ofEpochDay(it.epochDay)}","log":${jsonString(it.logText)}}"""
        }
    }
    val file = File(context.cacheDir, if (markdown) "journal-${start.year}.md" else "journal-${start.year}.json")
    file.writeText(body)
    val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = if (markdown) "text/markdown" else "application/json"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Export journal"))
}

private fun jsonString(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\""
