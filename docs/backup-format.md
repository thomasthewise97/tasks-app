# Tasks backup format (version 1)

The backup file is UTF-8 JSON. The same document is used for:

- manual backup and restore through the Android Storage Access Framework
- the planned Google Drive app-data file
- a later laptop web view that reads the Drive file

## Envelope

```json
{
  "format": "tasks-backup",
  "version": 1,
  "exportedAt": "2026-04-01T12:00:00Z",
  "categories": [],
  "lists": [],
  "tasks": [],
  "reminders": [],
  "checklistItems": [],
  "tags": [],
  "taskTags": [],
  "habits": [],
  "habitCheckIns": [],
  "completions": []
}
```

`format` must be `tasks-backup`. Readers must reject an unknown `version`.

## Records

Dates that belong to a calendar day are stored as `dueEpochDay` / `epochDay` (days since 1970-01-01). Clock times on a task are `dueMinuteOfDay` (minutes after local midnight). Instants are epoch milliseconds.

### categories
`id`, `name`, `sortOrder`, `archived`

### lists
`id`, `categoryId` (nullable), `name`, `sortOrder`, `archived`, `isInbox`

### tasks
`id`, `listId`, `parentId`, `title`, `notes`, `dueEpochDay`, `dueMinuteOfDay`, `allDay`, `priority` (0 none, 1 low, 3 medium, 5 high), `repeatRule`, `completed`, `completedAt`, `createdAt`, `sortOrder`, `sourceId`

`repeatRule` encoding: `KIND|interval|weekdays|monthDay`

- `DAILY|1||`
- `WEEKLY|1|MO,WE,FR|`
- `MONTHLY|1||15`
- `YEARLY|1||`
- `EVERY_N_DAYS|3||`
- `AFTER_COMPLETION|2||`

### reminders
`id`, `taskId`, `minutesBefore` (0 means at the due time; all-day tasks fire at 09:00 local), `snoozedUntil`

### checklistItems
`id`, `taskId`, `title`, `done`, `sortOrder`

### tags / taskTags
`tags`: `id`, `name`
`taskTags`: `taskId`, `tagId`

### habits
`id`, `name`, `schedule` (`DAILY` or comma-separated weekday names), `reminderMinuteOfDay`, `archived`, `isJournal`, `sortOrder`

### habitCheckIns
`id`, `habitId`, `epochDay`, `completed`, `logText`, `checkedAt`

### completions
`id`, `taskId`, `listId`, `title`, `completedAt`, `dueEpochDay`

A restore replaces the local database with the file contents, then recreates Inbox and the Journal habit if they are missing.
