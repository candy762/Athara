package soc.athara.app.modules.personal.features.socialfeed.data

import soc.athara.app.modules.personal.features.socialfeed.model.FeedComment
import soc.athara.app.modules.personal.features.socialfeed.model.FeedReview
import soc.athara.app.modules.personal.features.socialfeed.model.FeedPost
import soc.athara.app.modules.personal.features.travel.model.PlaceSelection

internal class FeedPage(val posts: List<FeedPost>, val nextCursor: String?)


internal class FeedException(message: String, cause: Throwable? = null) : Exception(message, cause)





internal interface FeedRepository {
    suspend fun page(place: PlaceSelection, cursor: String? = null): FeedPage

    
    suspend fun setLiked(postId: String, liked: Boolean): Pair<Boolean, Int?>

    suspend fun setSaved(postId: String, saved: Boolean): Boolean

    suspend fun comments(postId: String): List<FeedComment>

    suspend fun addComment(postId: String, body: String): FeedComment

    suspend fun reviews(partnerId: String): List<FeedReview>

    suspend fun putReview(partnerId: String, rating: Int, body: String)
}

internal fun formatCount(n: Int): String = if (n <= 0) "" else n.toString()
