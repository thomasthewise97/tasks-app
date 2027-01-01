package app.tasks

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.tasks.backup.BackupJson
import java.time.Instant
import java.util.concurrent.TimeUnit

class BackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as TasksApplication
        if (!app.drive.configured) return Result.success()
        val json = BackupJson.encode(
            app.repository.currentSnapshot(),
            Instant.now().toString(),
        )
        return app.drive.upload(json).fold(onSuccess = { Result.success() }, onFailure = { Result.retry() })
    }

    companion object {
        fun enqueue(context: Context) {
            val request = PeriodicWorkRequestBuilder<BackupWorker>(1, TimeUnit.DAYS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "daily-drive-backup",
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
