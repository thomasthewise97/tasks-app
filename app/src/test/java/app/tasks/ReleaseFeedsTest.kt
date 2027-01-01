package app.tasks

import app.tasks.update.ParsedFeed
import app.tasks.update.ReleaseFeed
import app.tasks.update.ReleaseFeeds
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ReleaseFeedsTest {
    @Test
    fun readsTasksReleaseJson() {
        val parsed = ReleaseFeeds.parse(
            """
            {
              "versionCode": 2,
              "versionName": "1.0.1",
              "apkUrl": "https://github.com/thomasthewise97/tasks-app/releases/download/v1.0.1/tasks-1.0.1.apk",
              "sha256": "abc",
              "notes": "Updater"
            }
            """.trimIndent(),
        )
        val feed = (parsed as ParsedFeed.Ready).feed
        assertThat(feed.versionCode).isEqualTo(2)
        assertThat(feed.versionName).isEqualTo("1.0.1")
        assertThat(ReleaseFeeds.isNewer(feed, currentVersionCode = 1, currentVersionName = "1.0.0")).isTrue()
        assertThat(ReleaseFeeds.isNewer(feed, currentVersionCode = 2, currentVersionName = "1.0.1")).isFalse()
    }

    @Test
    fun followsTasksReleaseJsonAssetOnGitHubLatest() {
        val parsed = ReleaseFeeds.parse(
            """
            {
              "tag_name": "v1.0.1",
              "body": "Updater",
              "assets": [
                {"name": "tasks-1.0.1.apk", "browser_download_url": "https://example.com/tasks-1.0.1.apk"},
                {"name": "tasks-release.json", "browser_download_url": "https://example.com/tasks-release.json"}
              ]
            }
            """.trimIndent(),
        )
        assertThat(parsed).isEqualTo(ParsedFeed.Follow("https://example.com/tasks-release.json"))
    }

    @Test
    fun fallsBackToGitHubApkAndTagWhenJsonAssetIsMissing() {
        val parsed = ReleaseFeeds.parse(
            """
            {
              "tag_name": "v1.0.1",
              "assets": [
                {"name": "tasks-1.0.1.apk", "browser_download_url": "https://example.com/tasks-1.0.1.apk"}
              ]
            }
            """.trimIndent(),
        )
        val feed = (parsed as ParsedFeed.Ready).feed
        assertThat(feed.versionName).isEqualTo("1.0.1")
        assertThat(feed.apkUrl).isEqualTo("https://example.com/tasks-1.0.1.apk")
        assertThat(ReleaseFeeds.isNewer(feed, currentVersionCode = 1, currentVersionName = "1.0.0")).isTrue()
    }

    @Test
    fun comparesDottedVersions() {
        assertThat(ReleaseFeeds.compareVersions("v1.0.1", "1.0.0")).isGreaterThan(0)
        assertThat(ReleaseFeeds.compareVersions("1.10.0", "1.9.0")).isGreaterThan(0)
        assertThat(ReleaseFeeds.isNewer(ReleaseFeed(0, "1.0.0", "https://example.com/a.apk"), 1, "1.0.0")).isFalse()
    }
}
