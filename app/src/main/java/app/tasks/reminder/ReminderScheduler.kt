package app.tasks.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import app.tasks.data.TasksRepository
import app.tasks.domain.HabitSchedule
import app.tasks.domain.ReminderMath
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class ReminderScheduler(
    private val context: Context,
    private val repository: TasksRepository,
) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun canScheduleExact(): Boolean {
        return if (Build.VERSION.SDK_INT >= 31) alarmManager.canScheduleExactAlarms() else true
    }

    suspend fun rescheduleAll() {
        val snapshot = repository.currentSnapshot()
        val zone = ZoneId.systemDefault()
        val now = System.currentTimeMillis()
        snapshot.tasks.filter { !it.completed }.forEach { task ->
            val due = TasksRepository.dueSpec(task)
            snapshot.reminders.filter { it.taskId == task.id }.forEach { reminder ->
                val fire = reminder.snoozedUntil
                    ?: ReminderMath.fireAt(due, reminder.minutesBefore, zone)?.toInstant()?.toEpochMilli()
                if (fire != null && fire > now - 60_000) {
                    schedule(requestCode(reminder.id), fire, task.id, reminder.id, task.title, habit = false)
                } else {
                    cancel(requestCode(reminder.id))
                }
            }
        }
        snapshot.habits.filter { !it.archived && it.reminderMinuteOfDay != null }.forEach { habit ->
            val minute = habit.reminderMinuteOfDay ?: return@forEach
            val time = LocalTime.of(minute / 60, minute % 60)
            val schedule = HabitSchedule.decode(habit.schedule)
            var day = LocalDate.now()
            val already = snapshot.checkIns.any { it.habitId == habit.id && it.epochDay == day.toEpochDay() && it.completed }
            if (already || !schedule.isScheduled(day) || day.atTime(time).atZone(zone).toInstant().toEpochMilli() <= now) {
                day = day.plusDays(1)
                var guard = 0
                while (!schedule.isScheduled(day) && guard < 14) {
                    day = day.plusDays(1)
                    guard++
                }
            }
            val fire = ReminderMath.habitFireAt(day, time, zone).toInstant().toEpochMilli()
            schedule(requestCode("habit-${habit.id}"), fire, habit.id, "habit-${habit.id}", habit.name, habit = true)
        }
    }

    fun schedule(
        requestCode: Int,
        triggerAt: Long,
        ownerId: String,
        reminderId: String,
        title: String,
        habit: Boolean,
    ) {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_FIRE
            putExtra(EXTRA_OWNER_ID, ownerId)
            putExtra(EXTRA_REMINDER_ID, reminderId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_HABIT, habit)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val show = PendingIntent.getActivity(
            context,
            requestCode + 1,
            Intent(context, app.tasks.MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        try {
            if (canScheduleExact()) {
                alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, show), pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        }
    }

    fun cancel(requestCode: Int) {
        val intent = Intent(context, ReminderReceiver::class.java).setAction(ACTION_FIRE)
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.cancel(pending)
    }

    companion object {
        const val ACTION_FIRE = "app.tasks.REMINDER_FIRE"
        const val EXTRA_OWNER_ID = "ownerId"
        const val EXTRA_REMINDER_ID = "reminderId"
        const val EXTRA_TITLE = "title"
        const val EXTRA_HABIT = "habit"
        fun requestCode(id: String): Int = id.hashCode()
    }
}
