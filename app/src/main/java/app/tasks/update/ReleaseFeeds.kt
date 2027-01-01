package app.tasks.update

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@Serializable
data class ReleaseFeed(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val sha256: String? = null,
    val notes: String? = null,
)

sealed class ParsedFeed {
    data class Ready(val feed: ReleaseFeed) : ParsedFeed()
    data class Follow(val url: String) : ParsedFeed()
    data object None : ParsedFeed()
}

object ReleaseFeeds {
    const val REPO = "thomasthewise97/tasks-app"
    const val DEFAULT_FEED_URL = "https://api.github.com/repos/thomasthewise97/tasks-app/releases/latest"
    const val V1_JSON_FEED_URL = "https://github.com/thomasthewise97/tasks-app/releases/latest/download/tasks-release.json"
    const val JSON_ASSET = "tasks-release.json"

    private val json = Json { ignoreUnknownKeys = true }

    fun parse(body: String): ParsedFeed {
        val root = json.parseToJsonElement(body).jsonObject
        if (root.containsKey("tag_name") && root.containsKey("assets")) {
            return parseGitHubRelease(root)
        }
        val feed = json.decodeFromString<ReleaseFeed>(body)
        return if (feed.apkUrl.isBlank() || feed.versionCode <= 0) ParsedFeed.None else ParsedFeed.Ready(feed)
    }

    fun isNewer(feed: ReleaseFeed, currentVersionCode: Int, currentVersionName: String): Boolean {
        if (feed.versionCode > 0) return feed.versionCode > currentVersionCode
        return compareVersions(feed.versionName, currentVersionName) > 0
    }

    fun compareVersions(left: String, right: String): Int {
        val a = parts(left)
        val b = parts(right)
        val n = maxOf(a.size, b.size)
        for (i in 0 until n) {
            val av = a.getOrElse(i) { 0 }
            val bv = b.getOrElse(i) { 0 }
            if (av != bv) return av.compareTo(bv)
        }
        return 0
    }

    private fun parseGitHubRelease(root: JsonObject): ParsedFeed {
        val assets = root["assets"]?.jsonArray.orEmpty()
        val named = assets.mapNotNull { element ->
            val obj = element.jsonObject
            val name = obj["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val url = obj["browser_download_url"]?.jsonPrimitive?.contentOrNull.orEmpty()
            if (name.isBlank() || url.isBlank()) null else name to url
        }
        named.firstOrNull { it.first.equals(JSON_ASSET, ignoreCase = true) }?.let {
            return ParsedFeed.Follow(it.second)
        }
        val apk = named.firstOrNull { it.first.endsWith(".apk", ignoreCase = true) && it.first.contains("tasks", ignoreCase = true) }
            ?: named.firstOrNull { it.first.endsWith(".apk", ignoreCase = true) }
            ?: return ParsedFeed.None
        val tag = root["tag_name"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val versionName = normalizeTag(tag)
        if (versionName.isBlank()) return ParsedFeed.None
        return ParsedFeed.Ready(
            ReleaseFeed(
                versionCode = 0,
                versionName = versionName,
                apkUrl = apk.second,
                notes = root["body"]?.jsonPrimitive?.contentOrNull,
            ),
        )
    }

    fun normalizeTag(raw: String): String {
        var value = raw.trim()
        if (value.startsWith("v", ignoreCase = true)) value = value.substring(1)
        return value.trim()
    }

    private fun parts(raw: String): List<Int> {
        val normalized = normalizeTag(raw)
        if (normalized.isBlank()) return listOf(0)
        return normalized.split('.', '-', '_')
            .mapNotNull { part -> part.takeWhile { it.isDigit() }.toIntOrNull() }
            .ifEmpty { listOf(0) }
    }
}
