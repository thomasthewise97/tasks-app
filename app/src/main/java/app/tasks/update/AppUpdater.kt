package app.tasks.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

@Serializable
data class ReleaseFeed(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val sha256: String? = null,
    val notes: String? = null,
)

class AppUpdater(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun check(feedUrl: String): Result<ReleaseFeed?> = withContext(Dispatchers.IO) {
        if (feedUrl.isBlank()) return@withContext Result.success(null)
        runCatching {
            val body = readUrl(feedUrl)
            val feed = json.decodeFromString<ReleaseFeed>(body)
            val current = context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode.toInt()
            if (feed.versionCode > current) feed else null
        }
    }

    suspend fun downloadAndInstall(feed: ReleaseFeed): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val apk = File(context.cacheDir, "update.apk")
            download(feed.apkUrl, apk)
            feed.sha256?.let { expected ->
                val actual = sha256(apk)
                require(actual.equals(expected, ignoreCase = true)) { "APK checksum did not match the release feed" }
            }
            require(sameSigner(apk)) { "Downloaded APK is not signed with this app's key" }
            install(apk)
        }
    }

    private fun readUrl(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15000
        conn.readTimeout = 15000
        conn.inputStream.bufferedReader().use { return it.readText() }
    }

    private fun download(url: String, dest: File) {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 20000
        conn.readTimeout = 60000
        conn.inputStream.use { input -> dest.outputStream().use { input.copyTo(it) } }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                digest.update(buf, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun sameSigner(apk: File): Boolean {
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        val installed = pm.getPackageInfo(context.packageName, flags)
        val downloaded = pm.getPackageArchiveInfo(apk.absolutePath, flags) ?: return false
        val installedSigs = signatures(installed)
        val downloadedSigs = signatures(downloaded)
        return installedSigs.isNotEmpty() && installedSigs == downloadedSigs
    }

    private fun signatures(info: android.content.pm.PackageInfo): Set<String> {
        val bytes = if (Build.VERSION.SDK_INT >= 28) {
            info.signingInfo?.apkContentsSigners?.map { it.toByteArray() }.orEmpty()
        } else {
            @Suppress("DEPRECATION")
            info.signatures?.map { it.toByteArray() }.orEmpty()
        }
        return bytes.map { it.joinToString("") { b -> "%02x".format(b) } }.toSet()
    }

    private fun install(apk: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        val sessionId = installer.createSession(params)
        installer.openSession(sessionId).use { session ->
            apk.inputStream().use { input ->
                session.openWrite("update", 0, apk.length()).use { output ->
                    input.copyTo(output)
                    session.fsync(output)
                }
            }
            val intent = Intent(context, UpdateInstallReceiver::class.java).setAction(UpdateInstallReceiver.ACTION)
            val pending = PendingIntent.getBroadcast(
                context,
                sessionId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            session.commit(pending.intentSender)
        }
    }

    fun canRequestInstalls(): Boolean =
        if (Build.VERSION.SDK_INT >= 26) context.packageManager.canRequestPackageInstalls() else true

    fun installPermissionIntent(): Intent =
        Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
}

class UpdateInstallReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            val confirm = if (Build.VERSION.SDK_INT >= 33) {
                intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_INTENT)
            } ?: return
            confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(confirm)
        }
    }

    companion object {
        const val ACTION = "app.tasks.UPDATE_INSTALL"
    }
}
