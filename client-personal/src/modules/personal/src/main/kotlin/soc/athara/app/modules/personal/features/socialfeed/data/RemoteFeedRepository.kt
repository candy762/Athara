package soc.athara.app.modules.personal.features.socialfeed.data

import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ResponseBody
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import soc.athara.app.modules.personal.features.socialfeed.model.FeedComment
import soc.athara.app.modules.personal.features.socialfeed.model.FeedCta
import soc.athara.app.modules.personal.features.socialfeed.model.FeedOffer
import soc.athara.app.modules.personal.features.socialfeed.model.FeedProduct
import soc.athara.app.modules.personal.features.socialfeed.model.FeedReview
import soc.athara.app.modules.personal.features.travel.model.PlaceCategory
import retrofit2.http.Query
import soc.athara.app.core.network.ApiResult
import soc.athara.app.core.network.Core
import soc.athara.app.core.network.apiCall
import soc.athara.app.modules.personal.features.socialfeed.model.FeedMedia
import soc.athara.app.modules.personal.features.socialfeed.model.FeedPost
import soc.athara.app.modules.personal.features.travel.model.PlaceSelection

internal interface FeedApi {
    @GET("v1/feed/posts")
    suspend fun feed(@Query("limit") limit: Int, @Query("before") before: String?): Response<ResponseBody>

    @PUT("v1/posts/{id}/like") suspend fun like(@Path("id") id: String): Response<ResponseBody>
    @DELETE("v1/posts/{id}/like") suspend fun unlike(@Path("id") id: String): Response<ResponseBody>
    @PUT("v1/posts/{id}/save") suspend fun save(@Path("id") id: String): Response<ResponseBody>
    @DELETE("v1/posts/{id}/save") suspend fun unsave(@Path("id") id: String): Response<ResponseBody>
    @GET("v1/posts/{id}/comments") suspend fun comments(@Path("id") id: String): Response<ResponseBody>
    @POST("v1/posts/{id}/comments") suspend fun addComment(@Path("id") id: String, @Body body: RequestBody): Response<ResponseBody>
    @GET("v1/partners/{id}/reviews") suspend fun reviews(@Path("id") id: String): Response<ResponseBody>
    @PUT("v1/partners/{id}/reviews/mine") suspend fun putReview(@Path("id") id: String, @Body body: RequestBody): Response<ResponseBody>
}

/**
 * Real partner posts from `GET /v1/feed/posts` (newest first, keyset-paginated).
 *
 * The backend feed is global, so the selected place is not used yet.
 */
internal class RemoteFeedRepository(
    private val nowSeconds: () -> Long = { System.currentTimeMillis() / 1000 },
) : FeedRepository {
    private val api by lazy { Core.create(FeedApi::class.java) }

    override suspend fun page(place: PlaceSelection, cursor: String?): FeedPage =
        when (val result = apiCall { api.feed(PAGE_SIZE, cursor) }) {
            is ApiResult.Ok -> withContext(Dispatchers.IO) {
                try {
                    parse(result.value.string(), nowSeconds())
                } catch (e: JSONException) {
                    throw FeedException("Couldn't read the feed", e)
                }
            }
            is ApiResult.Failure -> throw FeedException(
                if (result.network) "No connection. Check your internet and try again." else "Couldn't load the feed",
            )
        }

    override suspend fun setLiked(postId: String, liked: Boolean): Pair<Boolean, Int?> {
        val json = json("Couldn't update the like") { if (liked) api.like(postId) else api.unlike(postId) }
        return json.getBoolean("active") to json.getInt("likeCount")
    }

    override suspend fun setSaved(postId: String, saved: Boolean): Boolean =
        json("Couldn't update the save") { if (saved) api.save(postId) else api.unsave(postId) }.getBoolean("active")

    override suspend fun comments(postId: String): List<FeedComment> =
        json("Couldn't load comments") { api.comments(postId) }.getJSONArray("comments").objects().map { comment(it) }

    override suspend fun addComment(postId: String, body: String): FeedComment =
        comment(json("Couldn't send the comment") { api.addComment(postId, JSONObject().put("body", body).body()) })

    override suspend fun reviews(partnerId: String): List<FeedReview> =
        json("Couldn't load reviews") { api.reviews(partnerId) }.getJSONArray("reviews").objects().map {
            FeedReview(it.getString("id"), it.str("author").orEmpty(), it.getInt("rating"), it.str("body").orEmpty(), it.getBoolean("mine"))
        }

    override suspend fun putReview(partnerId: String, rating: Int, body: String) {
        val request = JSONObject().put("rating", rating).put("body", body).body()
        json("Couldn't send the review") { api.putReview(partnerId, request) }
    }

    private suspend fun json(error: String, call: suspend () -> Response<ResponseBody>): JSONObject =
        when (val result = apiCall { call() }) {
            is ApiResult.Ok -> withContext(Dispatchers.IO) {
                try {
                    JSONObject(result.value.string())
                } catch (e: JSONException) {
                    throw FeedException(error, e)
                }
            }
            is ApiResult.Failure -> throw FeedException(error)
        }

    private fun comment(it: JSONObject) =
        FeedComment(it.getString("id"), it.getString("author"), it.getString("body"), it.getLong("createdAt"))

    private fun JSONObject.body(): RequestBody = toString().toRequestBody("application/json".toMediaType())

    internal companion object {
        const val PAGE_SIZE = 20

        private val Palette = listOf(
            Color(0xFF14B8A6), Color(0xFF3B82F6), Color(0xFFF59E0B),
            Color(0xFF8B5CF6), Color(0xFFEC4899), Color(0xFF10B981),
        )

        fun parse(body: String, nowSeconds: Long): FeedPage {
            val root = JSONObject(body)
            val posts = root.getJSONArray("posts").objects().map { post(it, nowSeconds) }
            return FeedPage(posts, root.str("nextCursor"))
        }

        private fun post(json: JSONObject, nowSeconds: Long): FeedPost {
            val author = json.getJSONObject("author")
            val authorId = author.getString("id")
            val name = author.getString("name")
            val tint = Palette[Math.floorMod(authorId.hashCode(), Palette.size)]
            return FeedPost(
                id = json.getString("id"),
                authorName = name,
                authorInitial = name.firstOrNull()?.uppercase().orEmpty(),
                authorLogoUrl = author.str("logoUrl"),
                avatarColor = tint,
                timeAgo = timeAgo(nowSeconds - json.getLong("createdAt")),
                location = author.str("location").orEmpty(),
                caption = json.str("caption").orEmpty(),
                imageColor = tint.copy(alpha = 0.35f),
                likeCount = formatCount(json.optInt("likeCount")),
                commentCount = formatCount(json.optInt("commentCount")),
                isLiked = json.optBoolean("liked"),
                isSaved = json.optBoolean("saved"),
                category = PlaceCategory.fromName(json.str("category")),
                rating = json.optDouble("rating", 0.0).toFloat(),
                ratingCount = json.optInt("ratingCount"),
                partnerId = authorId,
                latitude = json.num("latitude"),
                longitude = json.num("longitude"),
                cta = json.optJSONObject("cta")?.let {
                    FeedCta(it.getString("type"), it.getString("label"), it.getString("value"), it.getString("color"))
                },
                offer = json.optJSONObject("offer")?.let { FeedOffer(it.getString("title"), it.getString("endDate")) },
                products = json.optJSONArray("products")?.objects().orEmpty().map {
                    FeedProduct(it.getString("name"), it.num("price"), it.str("imageUrl"))
                },
                media = json.getJSONArray("media").objects().map { media(it) },
            )
        }

        private fun media(json: JSONObject): FeedMedia {
            val url = json.getString("url")
            return if (json.str("kind") == "VIDEO") FeedMedia.Video(url) else FeedMedia.Image(url)
        }

        /** "now", "12m", "3h", "2d", "3w", in a compact style. */
        fun timeAgo(elapsedSeconds: Long): String {
            val s = elapsedSeconds.coerceAtLeast(0)
            return when {
                s < 60 -> "now"
                s < 3_600 -> "${s / 60}m"
                s < 86_400 -> "${s / 3_600}h"
                s < 604_800 -> "${s / 86_400}d"
                else -> "${s / 604_800}w"
            }
        }

        /** `optString` returns the text "null" for JSON null on Android, so null is checked explicitly. */
        fun JSONObject.str(name: String): String? = if (isNull(name)) null else getString(name)


        private fun JSONObject.num(name: String): Double? = if (isNull(name)) null else getDouble(name)

        fun JSONArray.objects(): List<JSONObject> = List(length()) { getJSONObject(it) }
    }
}
