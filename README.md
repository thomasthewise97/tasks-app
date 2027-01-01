# Tasks

A personal Android task app for one user. Native Kotlin and Jetpack Compose. Local Room storage. No accounts and no Play Store listing.

Public source and signed releases: [thomasthewise97/tasks-app](https://github.com/thomasthewise97/tasks-app).

The look is a clean light list app with an optional dark theme: a drawer of lists, round checkboxes, a floating add button, bottom tabs, and date and priority chips. On a wide unfolded screen the tabs become a rail and the task editor opens beside the list.

## What it does

- Inbox, user lists, and categories, plus Today, Next 7 Days, and All
- Tasks with notes, due date and time, priority, reminders, repeat rules, checklist items, and tags
- Completing a repeating task rolls it to the next date and keeps completed history
- Exact alarms, reboot reschedule, and notification actions for Complete and Snooze
- Habits with streaks, a Journal habit with a written daily log, and journal export
- TickTick CSV import and TickTick habit Excel import
- Manual JSON backup and restore, with Google Drive app-data backup stubbed until OAuth is configured
- In-app update check against the latest GitHub Release
- Home-screen widget for Today's tasks
- Bottom tabs for Tasks, Calendar, Habits, Search, and More
- Compact phone layout and a wide list-detail layout for the unfolded foldable screen

## Build

```
./gradlew testDebugUnitTest assembleDebug
```

Release signing is described in `docs/signing.md`. The keystore stays out of the repo.

The first install is a sideload of the signed release APK. Later updates check the latest GitHub Release on `thomasthewise97/tasks-app`. See `docs/updater.md`.

## Docs

- `docs/backup-format.md` — versioned backup JSON
- `docs/ticktick-import.md` — TickTick CSV and habit workbook mapping
- `docs/drive-oauth.md` — remaining Google Drive OAuth setup
- `docs/updater.md` — releases feed
- `docs/signing.md` — release key
