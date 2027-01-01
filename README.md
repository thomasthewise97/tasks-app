# Tasks

A personal Android task app for one user. Native Kotlin and Jetpack Compose. Local Room storage. No accounts and no Play Store listing.

The look is a clean light list app with an optional dark theme: a drawer of lists, round checkboxes, a quick-add bar, and date and priority chips.

## What it does

- Inbox, user lists, and categories, plus Today, Next 7 Days, and All
- Tasks with notes, due date and time, priority, reminders, repeat rules, checklist items, and tags
- Completing a repeating task rolls it to the next date and keeps completed history
- Exact alarms, reboot reschedule, and notification actions for Complete and Snooze
- Habits with streaks, a Journal habit with a written daily log, and journal export
- TickTick CSV import and TickTick habit Excel import
- Manual JSON backup and restore, with Google Drive app-data backup stubbed until OAuth is configured
- In-app update check against a releases feed
- Home-screen widget for Today's tasks

## Build

```
./gradlew testDebugUnitTest assembleDebug
```

Release signing is described in `docs/signing.md`. The keystore stays out of the repo.

The first install is a sideload of the signed release APK. Later updates can use Settings → Check for updates once a releases feed URL is set. See `docs/updater.md`.

## Docs

- `docs/backup-format.md` — versioned backup JSON
- `docs/ticktick-import.md` — TickTick CSV and habit workbook mapping
- `docs/drive-oauth.md` — remaining Google Drive OAuth setup
- `docs/updater.md` — releases feed
- `docs/signing.md` — release key
