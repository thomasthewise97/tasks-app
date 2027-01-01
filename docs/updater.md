# In-app updater

Tasks checks the latest GitHub Release on the public repo `thomasthewise97/tasks-app`, the same pattern Selah Bug uses: read `https://api.github.com/repos/thomasthewise97/tasks-app/releases/latest`, download the APK, confirm it is signed with the installed app's key, then hand it to the Android package installer.

## Default feed

v1.0.2 bakes in:

```
https://api.github.com/repos/thomasthewise97/tasks-app/releases/latest
```

Each release should publish:

- `tasks-1.0.2.apk` (or another `.apk` whose name contains `tasks`)
- `tasks-release.json`

`tasks-release.json` is the feed v1.0.0 already understands:

```json
{
  "versionCode": 3,
  "versionName": "1.0.2",
  "apkUrl": "https://github.com/thomasthewise97/tasks-app/releases/download/v1.0.2/tasks-1.0.2.apk",
  "sha256": "lowercase hex digest of the APK",
  "notes": "optional"
}
```

If that JSON asset is present, the updater follows it so `versionCode` stays authoritative. If it is missing, the updater uses the release tag and the APK asset.

The app installs only when the remote version is newer and the APK signer matches the installed app.

## v1.0.0 on the phone

v1.0.0 does not know the GitHub API. Its Settings feed starts empty and expects `tasks-release.json`. After the first GitHub Release is published, paste this URL into Settings → Releases feed URL, then tap Check for updates:

```
https://github.com/thomasthewise97/tasks-app/releases/latest/download/tasks-release.json
```

That path does not need a GitHub login. Allow Tasks to install unknown apps when Android asks.

## Publishing a later release

1. Bump `versionCode` and `versionName`.
2. Build a release APK signed with the same keystore described in `docs/signing.md`.
3. Create a GitHub Release tagged `vX.Y.Z`.
4. Upload the APK and a matching `tasks-release.json`.
5. Keep the repository public and free of personal data, keystores, and secrets.
