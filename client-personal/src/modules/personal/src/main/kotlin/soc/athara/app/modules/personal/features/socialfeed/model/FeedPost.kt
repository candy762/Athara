package soc.athara.app.modules.personal.features.socialfeed.model

import androidx.compose.ui.graphics.Color
import soc.athara.app.modules.personal.features.travel.model.PlaceCategory


internal data class FeedPost(
    val id: String,
    val authorName: String,
    val authorInitial: String,
    /** The partner's logo (authenticated URL on the API host); null when they have none, or for sample posts. */
    val authorLogoUrl: String? = null,
    val avatarColor: Color,
    val timeAgo: String,
    val location: String,
    val caption: String,
    val imageColor: Color,
    val likeCount: String,
    val commentCount: String,
    val isSaved: Boolean = false,
    val isLiked: Boolean = false,
    
    val sourceLabel: String? = null,
    val sourceUrl: String? = null,
    val articleTitle: String? = null,
    val isPromoted: Boolean = false,
    val category: PlaceCategory? = null,
    
    val rating: Float = 0f,
    
    val media: List<FeedMedia> = emptyList(),

    val partnerId: String = "",
    val ratingCount: Int = 0,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val cta: FeedCta? = null,
    val offer: FeedOffer? = null,
    val products: List<FeedProduct> = emptyList(),
)

internal data class FeedCta(val type: String, val label: String, val value: String, val color: String)

internal data class FeedOffer(val title: String, val endDate: String)

internal data class FeedProduct(val name: String, val price: Double?, val imageUrl: String?)

internal data class FeedComment(val id: String, val author: String, val body: String, val createdAt: Long)

internal data class FeedReview(val id: String, val author: String, val rating: Int, val body: String, val mine: Boolean)
