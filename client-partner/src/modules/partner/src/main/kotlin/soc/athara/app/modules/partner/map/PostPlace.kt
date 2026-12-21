package soc.athara.app.modules.partner.map

import org.json.JSONArray
import org.json.JSONObject

/** Most places one post can list (the backend rejects more). */
const val POST_PLACES_MAX = 10

/** A place picked on the map for a post: the name the map showed and its coordinates. The first one of a post is the main one. */
internal data class PostPlace(val name: String, val latitude: Double, val longitude: Double)

internal fun List<PostPlace>.toJsonArray(): JSONArray = JSONArray().also { arr ->
    forEach { arr.put(JSONObject().put("name", it.name).put("latitude", it.latitude).put("longitude", it.longitude)) }
}

internal fun List<PostPlace>.toJsonString(): String = toJsonArray().toString()

/** Reads what [toJsonArray] wrote; entries that are not complete places are skipped. Null or bad input gives an empty list. */
internal fun placesFromJson(array: JSONArray?): List<PostPlace> {
    if (array == null) return emptyList()
    return (0 until array.length()).mapNotNull { i ->
        val o = array.optJSONObject(i) ?: return@mapNotNull null
        val name = o.optString("name").takeIf { it.isNotBlank() } ?: return@mapNotNull null
        if (!o.has("latitude") || !o.has("longitude")) return@mapNotNull null
        PostPlace(name, o.getDouble("latitude"), o.getDouble("longitude"))
    }
}

internal fun placesFromJson(json: String?): List<PostPlace> =
    runCatching { placesFromJson(JSONArray(json.orEmpty())) }.getOrDefault(emptyList())
