package app.tasks.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class AppTab { TASKS, CALENDAR, HABITS, SEARCH, MORE }

private data class TabSpec(
    val tab: AppTab,
    val label: String,
    val outlined: ImageVector,
    val filled: ImageVector,
)

private val tabs = listOf(
    TabSpec(AppTab.TASKS, "Tasks", Icons.Outlined.CheckCircle, Icons.Filled.CheckCircle),
    TabSpec(AppTab.CALENDAR, "Calendar", Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth),
    TabSpec(AppTab.HABITS, "Habits", Icons.Outlined.Spa, Icons.Filled.Spa),
    TabSpec(AppTab.SEARCH, "Search", Icons.Outlined.Search, Icons.Filled.Search),
    TabSpec(AppTab.MORE, "More", Icons.Outlined.MoreHoriz, Icons.Filled.MoreHoriz),
)

@Composable
fun TasksBottomBar(selected: AppTab, onSelect: (AppTab) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = bottomSafePadding()),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEach { spec ->
                val active = selected == spec.tab
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (active) Accent.copy(alpha = 0.12f) else Color.Transparent)
                        .clickable { onSelect(spec.tab) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (active) spec.filled else spec.outlined,
                        contentDescription = spec.label,
                        tint = if (active) Accent else Color(0xFF8B909A),
                    )
                }
            }
        }
    }
}

@Composable
fun TasksNavigationRail(selected: AppTab, onSelect: (AppTab) -> Unit) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.statusBarsPadding().padding(bottom = bottomSafePadding()),
    ) {
        Spacer(Modifier.height(12.dp))
        tabs.forEach { spec ->
            val active = selected == spec.tab
            NavigationRailItem(
                selected = active,
                onClick = { onSelect(spec.tab) },
                icon = {
                    Icon(
                        if (active) spec.filled else spec.outlined,
                        contentDescription = spec.label,
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = Accent,
                    indicatorColor = Accent.copy(alpha = 0.12f),
                    unselectedIconColor = Color(0xFF8B909A),
                ),
            )
        }
    }
}

@Composable
fun QuickAddFab(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(Accent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text("+", color = Color.White, fontSize = 30.sp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreSheet(
    onDismiss: () -> Unit,
    onSettings: () -> Unit,
    onImportBackup: () -> Unit,
    onCompleted: () -> Unit,
    onArchive: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = bottomSafePadding())) {
            Text("More", Modifier.padding(horizontal = 20.dp, vertical = 4.dp), fontSize = 20.sp)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                MoreShortcut("Settings", Icons.Outlined.Settings, onSettings)
                MoreShortcut("Import/Backup", Icons.Outlined.CloudUpload, onImportBackup)
                MoreShortcut("Completed", Icons.Outlined.CheckCircle, onCompleted)
                MoreShortcut("Archive", Icons.Outlined.Archive, onArchive)
            }
        }
    }
}

@Composable
private fun MoreShortcut(label: String, icon: ImageVector, onClick: () -> Unit) {
    Column(
        Modifier.width(80.dp).clickable(onClick = onClick).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.onSurface)
        }
        Spacer(Modifier.height(6.dp))
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
    }
}
