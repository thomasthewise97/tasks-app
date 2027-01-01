package app.tasks.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import app.tasks.MainActivity
import app.tasks.R
import app.tasks.TasksApplication
import app.tasks.domain.ReminderMath
import app.tasks.domain.SnoozeChoice
import kotlinx.coroutines.launch
import java.time.ZonedDateTime

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "Reminder"
        val ownerId = intent.getStringExtra(ReminderScheduler.EXTRA_OWNER_ID) ?: return
        val habit = intent.getBooleanExtra(ReminderScheduler.EXTRA_HABIT, false)
        NotificationHelper.show(context, ownerId, title, habit)
        val app = context.applicationContext as TasksApplication
        val pending = goAsync()
        app.scope.launch {
            try {
                app.scheduler.rescheduleAll()
            } finally {
                pending.finish()
            }
        }
    }
}

class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val ownerId = intent.getStringExtra(ReminderScheduler.EXTRA_OWNER_ID) ?: return
        val habit = intent.getBooleanExtra(ReminderScheduler.EXTRA_HABIT, false)
        val app = context.applicationContext as TasksApplication
        val pending = goAsync()
        app.scope.launch {
            try {
                when (intent.action) {
                    ACTION_COMPLETE -> {
                        if (habit) {
                            app.repository.checkInHabit(ownerId, java.time.LocalDate.now(), "")
                        } else {
                            app.repository.completeTask(ownerId)
                        }
                    }
                    ACTION_SNOOZE_15, ACTION_SNOOZE_60, ACTION_SNOOZE_TOMORROW -> {
                        val choice = when (intent.action) {
                            ACTION_SNOOZE_15 -> SnoozeChoice.MINUTES_15
                            ACTION_SNOOZE_60 -> SnoozeChoice.HOUR_1
                            else -> SnoozeChoice.TOMORROW
                        }
                        val until = ReminderMath.snoozeUntil(ZonedDateTime.now(), choice).toInstant().toEpochMilli()
                        if (!habit) app.repository.snoozeReminder(ownerId, until)
                        else {
                            app.scheduler.schedule(
                                ReminderScheduler.requestCode("habit-$ownerId"),
                                until,
                                ownerId,
                                "habit-$ownerId",
                                intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "Habit",
                                habit = true,
                            )
                        }
                    }
                }
                NotificationHelper.cancel(context, ownerId)
                app.scheduler.rescheduleAll()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_COMPLETE = "app.tasks.COMPLETE"
        const val ACTION_SNOOZE_15 = "app.tasks.SNOOZE_15"
        const val ACTION_SNOOZE_60 = "app.tasks.SNOOZE_60"
        const val ACTION_SNOOZE_TOMORROW = "app.tasks.SNOOZE_TOMORROW"
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? TasksApplication ?: return
        val pending = goAsync()
        app.scope.launch {
            try {
                app.repository.ensureDefaults()
                app.scheduler.rescheduleAll()
            } finally {
                pending.finish()
            }
        }
    }
}

object NotificationHelper {
    const val CHANNEL_ID = "reminders"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(CHANNEL_ID, "Reminders", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Task and habit reminders"
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun show(context: Context, ownerId: String, title: String, habit: Boolean) {
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context,
            ownerId.hashCode(),
            Intent(context, MainActivity::class.java).putExtra("openTaskId", ownerId).putExtra("habit", habit),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        fun actionIntent(action: String, code: Int) = PendingIntent.getBroadcast(
            context,
            ownerId.hashCode() + code,
            Intent(context, ReminderActionReceiver::class.java)
                .setAction(action)
                .putExtra(ReminderScheduler.EXTRA_OWNER_ID, ownerId)
                .putExtra(ReminderScheduler.EXTRA_HABIT, habit)
                .putExtra(ReminderScheduler.EXTRA_TITLE, title),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val heading = if (habit) "Habit reminder" else "Task reminder"
        val views = RemoteViews(context.packageName, R.layout.notification_reminder).apply {
            setTextViewText(R.id.notification_title, heading)
            setTextViewText(R.id.notification_text, title)
            setOnClickPendingIntent(R.id.action_complete, actionIntent(ReminderActionReceiver.ACTION_COMPLETE, 11))
            setOnClickPendingIntent(R.id.action_snooze_15, actionIntent(ReminderActionReceiver.ACTION_SNOOZE_15, 12))
            setOnClickPendingIntent(R.id.action_snooze_60, actionIntent(ReminderActionReceiver.ACTION_SNOOZE_60, 13))
            setOnClickPendingIntent(R.id.action_snooze_tomorrow, actionIntent(ReminderActionReceiver.ACTION_SNOOZE_TOMORROW, 14))
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_tasks)
            .setContentTitle(heading)
            .setContentText(title)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(views)
            .setCustomBigContentView(views)
            .setCustomHeadsUpContentView(views)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(ownerId.hashCode(), notification)
    }

    fun cancel(context: Context, ownerId: String) {
        context.getSystemService(NotificationManager::class.java).cancel(ownerId.hashCode())
    }
}
