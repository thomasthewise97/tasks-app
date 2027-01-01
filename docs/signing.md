# Release signing

The release keystore is **not** in this repository.

It was generated for this project and stored outside the repo, in the owner's personal store under `tasks-android-signing/` (`tasks-release.jks` and `keystore.properties`). Future updates must use the same key, or Android will refuse to install them over the existing app.

Release certificate SHA-1: `57:16:E8:A8:40:4F:45:87:F7:DA:09:65:85:9A:14:02:15:78:FC:CB`

## Local release build

Create `keystore.properties` in the repo root (gitignored):

```
storeFile=/absolute/path/to/tasks-release.jks
storePassword=...
keyAlias=tasks
keyPassword=...
```

Then:

```
./gradlew assembleRelease
```

The signed APK is `app/build/outputs/apk/release/app-release.apk`.

Environment variables `TASKS_KEYSTORE_FILE`, `TASKS_KEYSTORE_PASSWORD`, `TASKS_KEY_ALIAS`, and `TASKS_KEY_PASSWORD` work instead of `keystore.properties`.

## SHA-1 for Google OAuth

```
keytool -list -v -keystore /absolute/path/to/tasks-release.jks -alias tasks
```

Use the SHA-1 when creating the Android OAuth client described in `docs/drive-oauth.md`.
