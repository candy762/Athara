package soc.athara.app.modules.partner.assets

import android.content.Context
import android.util.Log
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import soc.athara.app.core.network.Core

/**
 * Heavy client files (map JS/WASM libraries, glTF models, the Inter font, offline terrain data) are not packed in the
 * APK. The backend lists them at `GET /v1/assets/manifest` and serves them at `GET /v1/assets/files/<path>`; this
 * object keeps a verified copy under `<filesDir>/remote-assets/<path>` and re-downloads only what changed.
 */
object RemoteAssets {
    private const val TAG = "RemoteAssets"
    private const val DIR = "remote-assets"
    private const val STATE_FILE = ".state.json"

    /** Present once the map libraries are on the device. */
    const val MAP_MARKER = "map/lib/three/build/three.module.js"

    private val mutex = Mutex()

    private val http by lazy {
        Core.http.newBuilder()
            .callTimeout(0, TimeUnit.MILLISECONDS) // big files: no overall limit
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    fun root(ctx: Context): File = File(ctx.filesDir, DIR)

    /** The downloaded file for a server path such as `fonts/inter_variable.ttf`, or null if absent/unsafe. */
    fun file(ctx: Context, path: String): File? {
        if (path.isEmpty() || path.split('/').any { it.isEmpty() || it.startsWith(".") }) return null
        return File(root(ctx), path).takeIf { it.isFile }
    }

    fun isMapReady(ctx: Context): Boolean = file(ctx, MAP_MARKER) != null

    /**
     * Downloads what is missing or changed and removes what the server no longer lists.
     * [onProgress] is called with (files done, files total). Safe to call concurrently; callers queue up.
     */
    suspend fun sync(ctx: Context, onProgress: (Int, Int) -> Unit = { _, _ -> }): Result<Unit> =
        mutex.withLock {
            withContext(Dispatchers.IO) {
                runCatching { doSync(ctx.applicationContext, onProgress) }
                    .onFailure { Log.w(TAG, "sync failed: ${it.message}") }
            }
        }

    private data class Entry(val path: String, val size: Long, val sha256: String)

    private fun doSync(ctx: Context, onProgress: (Int, Int) -> Unit) {
        val root = root(ctx).apply { mkdirs() }
        val base = Core.baseUrl
        val manifest = JSONObject(get("${base}v1/assets/manifest"))
        val version = manifest.optString("version")
        val arr = manifest.getJSONArray("files")
        val entries = (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Entry(o.getString("path"), o.getLong("size"), o.getString("sha256"))
        }.filter { e -> e.path.split('/').none { it.isEmpty() || it.startsWith(".") || it == ".." } }
        if (entries.isEmpty()) {
            error("the server has no client assets (run backend/scripts/fetch-client-assets.sh on the server)")
        }

        val stateFile = File(root, STATE_FILE)
        val known = runCatching { JSONObject(stateFile.readText()) }.getOrDefault(JSONObject())
        val hashes = known.optJSONObject("hashes") ?: JSONObject()
        if (known.optString("version") == version && entries.all { File(root, it.path).let { f -> f.isFile && f.length() == it.size } }) {
            return // already current
        }

        val todo = entries.filter {
            val f = File(root, it.path)
            !(f.isFile && f.length() == it.size && hashes.optString(it.path) == it.sha256)
        }
        var done = 0
        onProgress(0, todo.size)
        for (e in todo) {
            download("${base}v1/assets/files/${e.path}", File(root, e.path), e)
            hashes.put(e.path, e.sha256)
            done++
            onProgress(done, todo.size)
        }

        // drop files the server no longer lists
        val wanted = entries.map { it.path }.toHashSet()
        root.walkBottomUp().filter { it.isFile && !it.name.startsWith(".") }.forEach {
            if (it.relativeTo(root).invariantSeparatorsPath !in wanted) it.delete()
        }
        root.walkBottomUp().filter { it.isDirectory && it != root && it.list().isNullOrEmpty() }.forEach { it.delete() }

        val keep = JSONObject()
        wanted.forEach { keep.put(it, hashes.optString(it)) }
        stateFile.writeText(JSONObject().put("version", version).put("hashes", keep).toString())
        RemoteFonts.refresh()
    }

    private fun get(url: String): String {
        http.newCall(Request.Builder().url(url).build()).execute().use { r ->
            if (!r.isSuccessful) error("GET $url -> HTTP ${r.code}")
            return r.body?.string() ?: error("GET $url -> empty body")
        }
    }

    private fun download(url: String, dest: File, e: Entry) {
        dest.parentFile?.mkdirs()
        val part = File(dest.path + ".part")
        val md = MessageDigest.getInstance("SHA-256")
        http.newCall(Request.Builder().url(url).build()).execute().use { r ->
            if (!r.isSuccessful) error("GET ${e.path} -> HTTP ${r.code}")
            val body = r.body ?: error("GET ${e.path} -> empty body")
            body.byteStream().use { input ->
                part.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        md.update(buf, 0, n)
                        out.write(buf, 0, n)
                    }
                }
            }
        }
        val got = md.digest().joinToString("") { "%02x".format(it) }
        if (!got.equals(e.sha256, ignoreCase = true)) {
            part.delete()
            error("checksum mismatch for ${e.path}")
        }
        if (dest.exists()) dest.delete()
        if (!part.renameTo(dest)) {
            part.delete()
            error("could not store ${e.path}")
        }
    }
}
