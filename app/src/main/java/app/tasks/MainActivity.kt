package app.tasks

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import app.tasks.domain.ThemeMode
import app.tasks.reminder.NotificationHelper
import app.tasks.ui.TasksRoot
import app.tasks.ui.TasksTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as TasksApplication
        val prefs = getSharedPreferences("tasks", MODE_PRIVATE)
        setContent {
            var theme by remember {
                mutableStateOf(runCatching { ThemeMode.valueOf(prefs.getString("theme", "SYSTEM")!!) }.getOrDefault(ThemeMode.SYSTEM))
            }
            val snapshot by app.repository.snapshot.collectAsState(initial = null)
            val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
            LaunchedEffect(Unit) {
                if (intent.getBooleanExtra("seedDemo", false)) {
                    app.repository.seedDemoData()
                    app.scheduler.rescheduleAll()
                }
                if (intent.getBooleanExtra("previewReminder", false)) {
                    NotificationHelper.show(
                        this@MainActivity,
                        "preview",
                        "Buy oat milk",
                        habit = false,
                    )
                }
                if (Build.VERSION.SDK_INT >= 33) {
                    val granted = ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) ==
                        android.content.pm.PackageManager.PERMISSION_GRANTED
                    if (!granted) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                if (Build.VERSION.SDK_INT >= 31) {
                    val alarms = getSystemService(AlarmManager::class.java)
                    if (!alarms.canScheduleExactAlarms()) {
                        startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
                    }
                }
            }
            TasksTheme(theme) {
                TasksRoot(
                    snapshot = snapshot,
                    themeMode = theme,
                    onTheme = {
                        theme = it
                        prefs.edit().putString("theme", it.name).apply()
                    },
                    openTaskId = intent.getStringExtra("openTaskId"),
                )
            }
        }
    }
}
