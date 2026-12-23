package soc.athara.app.modules.partner.home.components

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import soc.athara.app.modules.partner.map.PostPlace
import soc.athara.app.modules.partner.map.toJsonArray

/**
 * Unpublished form contents, kept on this device only: one for a new post and one per post being edited.
 * Kept apart from [ShowcaseCardStore] so a draft is never listed, synced or published.
 */
internal object PostDraftStore {
    private fun prefs(context: Context) = context.getSharedPreferences("partner_post_drafts", Context.MODE_PRIVATE)
    private fun key(owner: String, postId: Long?) = "$owner|${postId ?: "new"}"

    fun save(context: Context, owner: String, postId: Long?, c: ShowcaseCard) {
        val json = JSONObject()
            .put("header", c.header).put("tagline", c.tagline).put("imagePath", c.imagePath)
            .put("categories", JSONArray(c.categories)).put("scope", c.scope)
            .put("ctaType", c.ctaType).put("ctaLabel", c.ctaLabel).put("ctaValue", c.ctaValue)
            .put("ctaIcon", c.ctaIcon).put("ctaExternal", c.ctaExternal)
            .put("places", c.places.toJsonArray())
            .put("details", JSONObject(c.details))
        prefs(context).edit().putString(key(owner, postId), json.toString()).apply()
    }

    fun load(context: Context, owner: String, postId: Long?): ShowcaseCard? = runCatching {
        val o = JSONObject(prefs(context).getString(key(owner, postId), null) ?: return null)
        val cats = o.getJSONArray("categories")
        val places = o.getJSONArray("places")
        ShowcaseCard(
            details = o.optJSONObject("details").toStringMap(),
            id = postId ?: 0L, header = o.getString("header"), tagline = o.getString("tagline"),
            imagePath = o.optString("imagePath").ifBlank { null },
            categories = List(cats.length()) { cats.getString(it) }, scope = o.getString("scope"),
            ctaType = o.getString("ctaType"), ctaLabel = o.getString("ctaLabel"), ctaValue = o.getString("ctaValue"),
            ctaIcon = o.getString("ctaIcon"), ctaExternal = o.getBoolean("ctaExternal"),
            places = List(places.length()) {
                val p = places.getJSONObject(it)
                PostPlace(p.getString("name"), p.getDouble("latitude"), p.getDouble("longitude"))
            },
        )
    }.getOrNull()

    fun clear(context: Context, owner: String, postId: Long?) {
        prefs(context).edit().remove(key(owner, postId)).apply()
    }
}
