package app.tasks.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import app.tasks.MainActivity
import app.tasks.R
import app.tasks.TasksApplication
import kotlinx.coroutines.launch
import java.time.LocalDate

class TodayWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val app = context.applicationContext as? TasksApplication ?: return
        app.scope.launch {
            val today = LocalDate.now().toEpochDay()
            val tasks = app.repository.currentSnapshot().tasks
                .filter { !it.completed && it.parentId == null && it.dueEpochDay != null && it.dueEpochDay <= today }
                .sortedBy { it.dueEpochDay }
                .take(6)
            val text = if (tasks.isEmpty()) "Nothing due today" else tasks.joinToString("\n") { "○  ${it.title}" }
            ids.forEach { id ->
                val views = RemoteViews(context.packageName, R.layout.today_widget)
                views.setTextViewText(R.id.widget_title, "Today")
                views.setTextViewText(R.id.widget_body, text)
                val open = PendingIntent.getActivity(
                    context,
                    0,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                views.setOnClickPendingIntent(R.id.widget_root, open)
                manager.updateAppWidget(id, views)
            }
        }
    }
}
