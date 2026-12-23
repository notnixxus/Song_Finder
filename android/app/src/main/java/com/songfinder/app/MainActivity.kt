package com.songfinder.app

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.view.View
import android.view.WindowInsetsController
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewAssetLoader
import com.chaquo.python.PyObject
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class MainActivity : Activity() {
    private lateinit var web: WebView
    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    private var pageReady = false
    private var pendingIntent: Intent? = null

    companion object {
        private const val REQ_PICK = 7
        private val pyReady = CountDownLatch(1)
        @Volatile private var pyError: Throwable? = null
        @Volatile private var started = false

        /** Start Python in the background so the UI appears immediately (first start unpacks files). */
        fun startPython(ctx: Context) {
            if (started) return
            started = true
            Thread {
                try {
                    if (!Python.isStarted()) Python.start(AndroidPlatform(ctx.applicationContext))
                    Python.getInstance().getModule("bridge").callAttr("init", ctx.cacheDir.absolutePath)
                } catch (t: Throwable) {
                    pyError = t
                }
                pyReady.countDown()
            }.start()
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startPython(this)
        web = WebView(this)
        web.setBackgroundColor(Color.parseColor("#06060b"))
        setContentView(web)
        val loader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.allowFileAccess = false
        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                loader.shouldInterceptRequest(request.url)

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val u = request.url
                if (u.host == "appassets.androidplatform.net") return false
                openExternal(u.toString())
                return true
            }
        }
        web.addJavascriptInterface(Bridge(), "SongFinderAndroid")
        pendingIntent = intent
        web.loadUrl("https://appassets.androidplatform.net/assets/web/index.html")
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (pageReady) handleIntent(intent) else pendingIntent = intent
    }

    private fun handleIntent(intent: Intent?) {
        intent ?: return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                @Suppress("DEPRECATION")
                val stream = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                val type = intent.type ?: ""
                if (stream != null && (type.startsWith("audio/") || type.startsWith("video/") || type == "application/ogg")) {
                    useFile(stream)
                    return
                }
                val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
                js("setSharedLink(${JSONObject.quote(text)})")
            }
            Intent.ACTION_VIEW -> {
                val data = intent.data ?: return
                if (data.scheme == "songfinder") {
                    js("spotifyHandleRedirect(${JSONObject.quote("?" + (data.encodedQuery ?: ""))})")
                } else {
                    js("setSharedLink(${JSONObject.quote(data.toString())})")
                }
            }
        }
        intent.action = null
    }

    private val pickedNames = HashMap<String, String>()

    private fun displayName(uri: Uri): String {
        try {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst() && !c.isNull(0)) return c.getString(0)
            }
        } catch (_: Exception) { }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "Datei"
    }

    /** Hand a chosen/shared file to the page; it is decoded straight from its content:// URI. */
    private fun useFile(uri: Uri) {
        val token = "uri:$uri"
        val name = displayName(uri)
        pickedNames[token] = name
        js("onFilePicked(${JSONObject.quote(JSONObject().put("token", token).put("name", name).toString())})")
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_PICK && resultCode == RESULT_OK) data?.data?.let { useFile(it) }
    }

    private fun js(code: String) = main.post { web.evaluateJavascript(code, null) }

    private fun openExternal(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) { }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (web.canGoBack()) web.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        worker.shutdownNow()
        web.destroy()
        super.onDestroy()
    }

    // ------------------------------------------------------------------ recognition

    private fun event(job: String, stage: String? = null, result: JSONObject? = null, error: JSONObject? = null,
                      hit: JSONObject? = null) {
        val o = JSONObject().put("job", job)
        if (stage != null) o.put("stage", stage)
        if (hit != null) o.put("hit", hit)
        if (result != null || error != null) {
            o.put("done", true)
            if (result != null) o.put("result", result)
            if (error != null) o.put("error", error)
        }
        js("onBridgeEvent(${JSONObject.quote(o.toString())})")
    }

    private class Fail(val code: String, val detail: String = "") : Exception("$code: $detail")

    private fun pyJson(fn: String, vararg args: Any?): JSONObject {
        val r: PyObject = Python.getInstance().getModule("bridge").callAttr(fn, *args)
        val o = JSONObject(r.toString())
        o.optJSONObject("error")?.let { throw Fail(it.optString("code", "internal"), it.optString("detail")) }
        return o
    }

    private fun recognize(job: String, url: String, time: String, duration: String, lang: String) {
        try {
            event(job, "start")
            pyReady.await()
            pyError?.let { throw Fail("internal", "Python: ${it.message}") }
            val plan = pyJson("plan", time, duration)
            val start = plan.getDouble("start")
            val span = plan.getDouble("end") - start
            val work = File(cacheDir, "work").apply { mkdirs() }
            var pcm = ShortArray(0)
            val prep: JSONObject
            if (url.startsWith("uri:")) {
                // a file chosen on the phone (or shared to the app)
                prep = JSONObject().put("meta", JSONObject().put("title", pickedNames[url] ?: "Datei").put("file", true))
                event(job, "audio")
                try {
                    pcm = AudioDecoder.decode(url.substring(4), null, start, span, this)
                } catch (e: Exception) {
                    throw Fail(if (start == 0.0) "bad_file" else "no_audio", e.message ?: "")
                }
                if (pcm.size < 16000 * 3) throw Fail(if (start == 0.0) "bad_file" else "no_audio")
            } else {
            event(job, "info")
            prep = pyJson("prepare", url, start, span, work.absolutePath)
            event(job, "audio")
            try {
                pcm = if (prep.getString("kind") == "file") {
                    AudioDecoder.decode(prep.getString("path"), null, prep.getDouble("offset"), span)
                } else {
                    val h = prep.optJSONObject("headers")
                    val headers = HashMap<String, String>()
                    h?.keys()?.forEach { k -> headers[k] = h.getString(k) }
                    AudioDecoder.decode(prep.getString("url"), headers, prep.getDouble("offset"), span)
                }
            } catch (_: Exception) { }
            if (pcm.size < 16000 * 3) {
                // fallback: download the whole file with yt-dlp and decode locally
                val path = pyJson("download_full", prep.getString("page"), work.absolutePath).getString("path")
                pcm = AudioDecoder.decode(path, null, start, span)
            }
            if (pcm.size < 16000 * 3) throw Fail("no_audio")
            }
            val length = pcm.size / 16000.0
            val wins = pyJson("windows", length).getJSONArray("windows")
            val n = wins.length()
            event(job, "recognize:0/$n")
            val done = AtomicInteger(0)
            val failures = AtomicInteger(0)
            val pool = Executors.newFixedThreadPool(3)
            val futures = (0 until n).map { i ->
                val w = wins.getJSONArray(i)
                val off = w.getDouble(0); val dur = w.getDouble(1)
                pool.submit<JSONArray> {
                    val from = (off * 16000).toInt().coerceIn(0, pcm.size)
                    val to = ((off + dur) * 16000).toInt().coerceIn(from, pcm.size)
                    var song: Any = JSONObject.NULL
                    try {
                        lookup(normalize(pcm.copyOfRange(from, to)), lang)?.let { song = it }
                    } catch (_: Exception) {
                        failures.incrementAndGet()
                    }
                    event(job, "recognize:${done.incrementAndGet()}/$n")
                    JSONArray().put(off).put(dur).put(song)
                }
            }
            val results = JSONArray()
            futures.forEach { results.put(it.get()) }
            pool.shutdown()
            if (failures.get() == n) throw Fail("shazam_failed")
            val res = pyJson("aggregate", start, length, results.toString())
                .put("source", prep.optJSONObject("meta") ?: JSONObject())
                .put("time", start)
                .put("end", start + length)
            event(job, result = res)
        } catch (f: Fail) {
            event(job, error = JSONObject().put("code", f.code).put("detail", f.detail))
        } catch (t: Throwable) {
            event(job, error = JSONObject().put("code", "internal").put("detail", "${t.javaClass.simpleName}: ${t.message}"))
        } finally {
            File(cacheDir, "work").listFiles()?.forEach { it.deleteRecursively() }
        }
    }

    private val cancelled: MutableSet<String> = ConcurrentHashMap.newKeySet()

    // ------------------------------------------------------------------ in-app update
    @Volatile private var pendingApk: File? = null
    @Volatile private var updating = false

    private fun updateEvent(stage: String, pct: Int = 0, error: String? = null) {
        val o = JSONObject().put("stage", stage).put("pct", pct)
        if (error != null) o.put("error", error)
        js("onUpdateEvent(${JSONObject.quote(o.toString())})")
    }

    private fun startUpdate(url: String, sha256: String, size: Long) {
        if (updating) return
        updating = true
        Thread {
            try {
                updateEvent("download", 0)
                val apk = Updater.download(this, url, sha256, size) { updateEvent("download", it) }
                pendingApk = apk
                main.post { tryInstall() }
            } catch (f: Updater.Fail) {
                updateEvent("error", error = f.code)
            } catch (t: Throwable) {
                updateEvent("error", error = "download_failed: ${t.message}")
            } finally {
                updating = false
            }
        }.start()
    }

    private fun tryInstall() {
        val apk = pendingApk ?: return
        try {
            if (Updater.install(this, apk)) {
                pendingApk = null
                updateEvent("confirm", 100)
            } else {
                updateEvent("permission", 100)   // continues in onResume once allowed
            }
        } catch (t: Throwable) {
            pendingApk = null
            updateEvent("error", error = "install_failed: ${t.message}")
        }
    }

    override fun onResume() {
        super.onResume()
        if (pendingApk != null && (Build.VERSION.SDK_INT < 26 || packageManager.canRequestPackageInstalls())) tryInstall()
    }

    private fun headerMap(o: JSONObject?): HashMap<String, String> {
        val m = HashMap<String, String>()
        o?.keys()?.forEach { k -> m[k] = o.getString(k) }
        return m
    }

    /** "All songs": scan the whole link/file, one 12 s window every few seconds, and build a track list. */
    private fun recognizeAll(job: String, url: String, lang: String) {
        val isCancelled = { cancelled.contains(job) }
        try {
            event(job, "start")
            pyReady.await()
            pyError?.let { throw Fail("internal", "Python: ${it.message}") }
            val work = File(cacheDir, "work").apply { mkdirs() }
            val meta: JSONObject
            var plan: JSONObject
            var source: String
            var headers: Map<String, String>? = null
            var ctx: Context? = null
            var page: String? = null
            val isFile = url.startsWith("uri:")
            if (isFile) {
                meta = JSONObject().put("title", pickedNames[url] ?: "Datei").put("file", true)
                source = url.substring(4)
                ctx = this
                val total = try { AudioDecoder.durationSec(source, null, this) } catch (e: Exception) {
                    throw Fail("bad_file", e.message ?: "")
                }
                plan = pyJson("full_plan", total)
            } else {
                event(job, "info")
                val prep = pyJson("prepare_full", url, work.absolutePath)
                meta = prep.optJSONObject("meta") ?: JSONObject()
                plan = prep.getJSONObject("plan")
                page = prep.optString("page")
                if (prep.getString("kind") == "file") {
                    source = prep.getString("path")
                } else {
                    source = prep.getString("url")
                    headers = headerMap(prep.optJSONObject("headers"))
                }
            }

            val results = Collections.synchronizedList(ArrayList<JSONArray>())
            val done = AtomicInteger(0)
            val failures = AtomicInteger(0)
            val pool = Executors.newFixedThreadPool(4)
            val slots = Semaphore(8)
            fun scan(src: String, hdrs: Map<String, String>?, c: Context?): Int {
                val step = plan.getDouble("step"); val win = plan.getDouble("window")
                val expected = plan.optInt("expected", 0)
                event(job, "scan:0/$expected")
                val submit = { off: Double, pcm: ShortArray ->
                    slots.acquire()
                    pool.submit {
                        try {
                            if (!isCancelled()) {
                                var song: JSONObject? = null
                                try { song = lookup(normalize(pcm), lang) } catch (_: Exception) { failures.incrementAndGet() }
                                results.add(JSONArray().put(off).put(pcm.size / 16000.0).put(song ?: JSONObject.NULL))
                                val d = done.incrementAndGet()
                                val hit = song?.let {
                                    JSONObject().put("off", off).put("title", it.optString("title"))
                                        .put("artist", it.optString("artist")).put("cover", it.optString("cover"))
                                }
                                event(job, "scan:$d/${Math.max(expected, d)}", hit = hit)
                            }
                        } finally {
                            slots.release()
                        }
                    }
                    Unit
                }
                if (step >= win) {
                    return AudioDecoder.decodeWindows(src, hdrs, c, plan.getDouble("length"), step, win, isCancelled, submit)
                }
                // short clips (TikTok, Reels …): overlapping windows -> decode the whole clip once (max. ~20 MB)
                val all = AudioDecoder.decode(src, hdrs, 0.0, plan.getDouble("length"), c)
                var count = 0
                var off = 0.0
                while (!isCancelled()) {
                    val from = (off * 16000).toInt()
                    if (all.size - from < 16000 * Math.min(5.0, win)) break
                    val to = Math.min(all.size, from + (win * 16000).toInt())
                    submit(off, all.copyOfRange(from, to))
                    count++
                    if (to == all.size) break
                    off += step
                }
                return count
            }

            var n = try { scan(source, headers, ctx) } catch (e: Exception) {
                if (isFile) throw Fail("bad_file", e.message ?: "")
                0
            }
            if (n == 0 && !page.isNullOrEmpty() && !isCancelled()) {
                // stream not readable directly: download the audio with yt-dlp and scan the file
                event(job, "audio")
                val path = pyJson("download_full", page, work.absolutePath).getString("path")
                if (!plan.optBoolean("known")) plan = pyJson("full_plan", AudioDecoder.durationSec(path, null))
                n = scan(path, null, null)
            }
            pool.shutdown()
            pool.awaitTermination(30, TimeUnit.MINUTES)
            if (n == 0 && !isCancelled()) throw Fail(if (isFile) "bad_file" else "no_audio")
            if (results.isNotEmpty() && failures.get() == results.size) throw Fail("shazam_failed")
            val arr = JSONArray()
            var scanned = 0.0
            synchronized(results) {
                results.forEach { r -> arr.put(r); scanned = Math.max(scanned, r.getDouble(0) + r.getDouble(1)) }
            }
            val res = pyJson("tracklist", arr.toString(), plan.getDouble("step"), plan.getDouble("window"), scanned)
                .put("source", meta)
                .put("time", 0)
                .put("end", scanned)
                .put("truncated", plan.optBoolean("truncated") && !isCancelled())
                .put("cancelled", isCancelled())
            event(job, result = res)
        } catch (f: Fail) {
            event(job, error = JSONObject().put("code", f.code).put("detail", f.detail))
        } catch (t: Throwable) {
            event(job, error = JSONObject().put("code", "internal").put("detail", "${t.javaClass.simpleName}: ${t.message}"))
        } finally {
            cancelled.remove(job)
            File(cacheDir, "work").listFiles()?.forEach { it.deleteRecursively() }
        }
    }

    /** Same as songfinder.normalize(): bring quiet audio up to a normal level. */
    private fun normalize(pcm: ShortArray): ShortArray {
        if (pcm.isEmpty()) return pcm
        var sum = 0.0
        var peak = 0.0
        for (v in pcm) { val d = v.toDouble(); sum += d * d; if (Math.abs(d) > peak) peak = Math.abs(d) }
        val rms = Math.sqrt(sum / pcm.size)
        if (rms < 1) return pcm
        var gain = Math.min(5200.0 / rms, 20.0)
        if (gain > 0.8 && gain < 1.25) return pcm
        if (gain > 1) gain = Math.min(gain, 32000.0 / peak)
        return ShortArray(pcm.size) { (pcm[it] * gain).coerceIn(-32768.0, 32767.0).toInt().toShort() }
    }

    private fun lookup(pcm: ShortArray, lang: String): JSONObject? {
        val sig = Signature.fromPcm(pcm)
        val r: PyObject = Python.getInstance().getModule("bridge").callAttr("shazam", sig.uri(), sig.sampleMs(), lang)
        val o = JSONObject(r.toString())
        if (o.has("error")) throw Exception(o.getJSONObject("error").optString("detail"))
        return o.optJSONObject("song")
    }

    // ------------------------------------------------------------------ JS bridge

    inner class Bridge {
        @JavascriptInterface
        fun recognize(job: String, url: String, time: String, duration: String, lang: String) {
            worker.execute { this@MainActivity.recognize(job, url, time, duration, lang) }
        }

        @JavascriptInterface
        fun recognizeAll(job: String, url: String, lang: String) {
            worker.execute { this@MainActivity.recognizeAll(job, url, lang) }
        }

        @JavascriptInterface
        fun appVersion(): String = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "0"
        } catch (_: Exception) { "0" }

        @JavascriptInterface
        fun installUpdate(url: String, sha256: String, size: String) {
            startUpdate(url, sha256, size.toLongOrNull() ?: 0L)
        }

        @JavascriptInterface
        fun cancel(job: String) {
            cancelled.add(job)
        }

        @JavascriptInterface
        fun pickFile() {
            main.post {
                val i = Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("*/*")
                    .putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("audio/*", "video/*", "application/ogg"))
                try {
                    @Suppress("DEPRECATION")
                    startActivityForResult(i, REQ_PICK)
                } catch (_: Exception) { }
            }
        }

        @JavascriptInterface
        fun openUrl(url: String) {
            if (url.startsWith("https://") || url.startsWith("http://")) main.post { openExternal(url) }
        }

        @JavascriptInterface
        fun copy(text: String) {
            main.post {
                (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager)
                    .setPrimaryClip(ClipData.newPlainText("SongFinder", text))
            }
        }

        @JavascriptInterface
        fun paste(): String {
            val latch = CountDownLatch(1)
            var text = ""
            main.post {
                try {
                    val clip = (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).primaryClip
                    if (clip != null && clip.itemCount > 0) text = clip.getItemAt(0).coerceToText(this@MainActivity).toString()
                } catch (_: Exception) { }
                latch.countDown()
            }
            latch.await()
            return text
        }

        @JavascriptInterface
        fun setDark(dark: Boolean) {
            main.post {
                val bg = if (dark) Color.parseColor("#06060b") else Color.parseColor("#f3f3f8")
                web.setBackgroundColor(bg)
                @Suppress("DEPRECATION")
                window.statusBarColor = bg
                @Suppress("DEPRECATION")
                window.navigationBarColor = bg
                if (Build.VERSION.SDK_INT >= 30) {
                    val flags = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
                    window.insetsController?.setSystemBarsAppearance(if (dark) 0 else flags, flags)
                } else {
                    @Suppress("DEPRECATION")
                    window.decorView.systemUiVisibility = if (dark) 0 else
                        View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or (if (Build.VERSION.SDK_INT >= 26) View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR else 0)
                }
            }
        }

        @JavascriptInterface
        fun ready() {
            main.post {
                pageReady = true
                handleIntent(pendingIntent)
                pendingIntent = null
            }
        }
    }
}
