# Google Drive backup setup

Automatic backup writes one JSON file to the signed-in user's hidden Drive **app data** folder (`appDataFolder`). That folder is not visible in the normal Drive file list. The same file is the planned bridge for a laptop web view.

This build ships the backup behind `DriveBackupStore`. The current implementation is `UnconfiguredDriveBackupStore`, so the in-app Drive button explains that OAuth is not set up yet. Manual backup still works: Settings → Save backup file, then pick Google Drive in the system file picker.

## What remains

An OAuth client cannot be created from this build environment. On a machine signed into the Google account that owns the Cloud project:

1. Create or pick a Google Cloud project.
2. Enable the Google Drive API.
3. Configure the OAuth consent screen. The app is personal, so keep it in testing and add the Google account that will use Tasks.
4. Create an **Android** OAuth client:
   - Package name: `app.tasks`
   - SHA-1 of the release signing certificate (see `docs/signing.md`)
5. Create a second Android OAuth client for the debug package `app.tasks.debug` if debug builds should sync.
6. Add the Drive scope `https://www.googleapis.com/auth/drive.appdata`.
7. Put the client id in the app (not a client secret; Android clients use the package name and SHA-1).
8. Replace `UnconfiguredDriveBackupStore` with a Drive implementation that:
   - signs in with Google Identity / Credential Manager
   - finds or creates `tasks-backup.json` in `appDataFolder`
   - uploads the version 1 backup JSON
   - downloads that file for restore
9. Keep daily WorkManager backup and the Settings backup/restore buttons pointed at `DriveBackupStore`.

Until those steps are done, use the manual backup file. The Storage Access Framework can save and open that file in Google Drive.
