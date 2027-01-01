# In-app updater

Tasks can check a releases feed, download a newer APK, confirm it is signed with the same key as the installed app, and hand it to the Android package installer.

## Feed

Settings → Releases feed URL. The feed is JSON:

```json
{
  "versionCode": 2,
  "versionName": "1.0.1",
  "apkUrl": "https://example.com/tasks-1.0.1.apk",
  "sha256": "optional lowercase hex digest of the APK",
  "notes": "optional"
}
```

The app installs only when `versionCode` is higher than the installed build and the APK signer matches the installed app.

## What is still needed

No releases host was available for this first build. After the first sideload:

1. Host `tasks-release.json` and the signed APK on HTTPS (GitHub Releases, a static bucket, or any host the phone can reach).
2. Put that JSON URL in Settings, or rebuild with `-Ptasks.updateFeedUrl=https://...`.
3. Allow Tasks to install unknown apps when Android asks.
4. Sign every later APK with the same release keystore.

The first APK still has to be installed by hand. Later updates can use the in-app checker once the feed URL is set.
