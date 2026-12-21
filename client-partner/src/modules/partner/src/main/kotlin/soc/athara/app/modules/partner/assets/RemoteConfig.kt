package soc.athara.app.modules.partner.assets

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import soc.athara.app.core.network.Core

/**
 * UI configuration kept on the server (`GET /v1/config`, table `app_config`): feature flags, strings, tokens.
 * The last response is cached in SharedPreferences and revalidated with an ETag, so the app starts with the
 * previous values and updates them in the background. Reads are Compose state, so UI recomposes on change.
 */
object RemoteConfig {
    private const val TAG = "RemoteConfig"
    private const val PREFS = "remote_config"

    private var revision by mutableIntStateOf(0)
    private var values: JSONObject = JSONObject()
    private var loaded = false

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun ensureLoaded() {
        if (loaded) return
        loaded = true
        val ctx = runCatching { Core.appContext }.getOrNull() ?: return
        values = runCatching { JSONObject(prefs(ctx).getString("body", "{}") ?: "{}") }.getOrDefault(JSONObject())
    }

    fun bool(key: String, field: String, default: Boolean): Boolean {
        revision
        ensureLoaded()
        return values.optJSONObject(key)?.optBoolean(field, default) ?: default
    }

    fun string(key: String, field: String, default: String): String {
        revision
        ensureLoaded()
        return values.optJSONObject(key)?.optString(field, default)?.takeIf { it.isNotEmpty() } ?: default
    }

    /** Fetches the config (conditional request). Failures keep the cached values. */
    suspend fun refresh(ctx: Context): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val app = ctx.applicationContext
            val p = prefs(app)
            val req = Request.Builder().url("${Core.baseUrl}v1/config").apply {
                p.getString("etag", null)?.let { header("If-None-Match", it) }
            }.build()
            Core.http.newCall(req).execute().use { r ->
                when {
                    r.code == 304 -> Unit
                    r.isSuccessful -> {
                        val body = r.body?.string() ?: error("empty body")
                        val parsed = JSONObject(body)
                        p.edit().putString("body", body).putString("etag", r.header("ETag")).apply()
                        values = parsed
                        loaded = true
                        revision++
                    }
                    else -> error("GET /v1/config -> HTTP ${r.code}")
                }
            }
        }.onFailure { Log.w(TAG, "refresh failed: ${it.message}") }
    }
}
