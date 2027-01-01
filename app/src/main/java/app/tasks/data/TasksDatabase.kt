package app.tasks.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CategoryEntity::class,
        ListEntity::class,
        TaskEntity::class,
        ReminderEntity::class,
        ChecklistItemEntity::class,
        TagEntity::class,
        TaskTagEntity::class,
        HabitEntity::class,
        HabitCheckInEntity::class,
        CompletionEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class TasksDatabase : RoomDatabase() {
    abstract fun dao(): TasksDao

    companion object {
        fun create(context: Context): TasksDatabase =
            Room.databaseBuilder(context, TasksDatabase::class.java, "tasks.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
