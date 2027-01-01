package app.tasks

import android.app.Application
import app.tasks.backup.UnconfiguredDriveBackupStore
import app.tasks.data.TasksDatabase
import app.tasks.data.TasksRepository
import app.tasks.reminder.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TasksApplication : Application() {
    lateinit var repository: TasksRepository
        private set
    lateinit var scheduler: ReminderScheduler
        private set
    val drive = UnconfiguredDriveBackupStore()
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        val db = TasksDatabase.create(this)
        repository = TasksRepository(db)
        scheduler = ReminderScheduler(this, repository)
        scope.launch {
            repository.ensureDefaults()
            scheduler.rescheduleAll()
        }
        BackupWorker.enqueue(this)
    }
}
