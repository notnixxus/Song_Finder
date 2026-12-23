package com.songfinder.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** Downloads the new APK named in Download/version.json, checks it and hands it to the Android installer. */
object Updater {
    private val ALLOWED = listOf(
        "https://github.com/notnixxus/Song_Finder/",
        "https://raw.githubusercontent.com/notnixxus/Song_Finder/",
    )

    class Fail(val code: String) : Exception(code)

    fun download(act: Activity, url: String, sha256: String, size: Long, progress: (Int) -> Unit): File {
        if (ALLOWED.none { url.startsWith(it) } || sha256.length != 64) throw Fail("bad_manifest")
        val dir = File(act.cacheDir, "updates").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val out = File(dir, "SongFinder-update.apk")
        var link = URL(url)
        var conn: HttpURLConnection
        var hops = 0
        while (true) {   // follow redirects (github.com -> raw.githubusercontent.com)
            conn = link.openConnection() as HttpURLConnection
            conn.instanceFollowRedirects = false
            conn.connectTimeout = 20_000
            conn.readTimeout = 60_000
            conn.setRequestProperty("User-Agent", "SongFinder-Updater")
            val code = conn.responseCode
            if (code in 300..399 && hops < 5) {
                val next = conn.getHeaderField("Location") ?: throw Fail("download_failed")
                conn.disconnect()
                link = URL(link, next)
                if (link.protocol != "https") throw Fail("download_failed")
                hops++
                continue
            }
            if (code != 200) throw Fail("download_failed: HTTP $code")
            break
        }
        val total = conn.contentLengthLong.takeIf { it > 0 } ?: size
        val md = MessageDigest.getInstance("SHA-256")
        var got = 0L
        conn.inputStream.use { input ->
            out.outputStream().use { o ->
                val buf = ByteArray(1 shl 16)
                var last = -1
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    o.write(buf, 0, n)
                    md.update(buf, 0, n)
                    got += n
                    if (total > 0) {
                        val pct = (got * 100 / total).toInt().coerceAtMost(99)
                        if (pct != last) { last = pct; progress(pct) }
                    }
                }
            }
        }
        conn.disconnect()
        val digest = md.digest().joinToString("") { "%02x".format(it) }
        if (!digest.equals(sha256, ignoreCase = true) || (size > 0 && got != size)) {
            out.delete()
            throw Fail("checksum")
        }
        return out
    }

    /** True if the installer was opened; false if the user first has to allow installs from SongFinder. */
    fun install(act: Activity, apk: File): Boolean {
        if (Build.VERSION.SDK_INT >= 26 && !act.packageManager.canRequestPackageInstalls()) {
            act.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + act.packageName)))
            return false
        }
        val uri = FileProvider.getUriForFile(act, act.packageName + ".updates", apk)
        act.startActivity(Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
        return true
    }
}
