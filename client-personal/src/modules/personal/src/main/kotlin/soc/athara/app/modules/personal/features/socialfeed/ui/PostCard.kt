package soc.athara.app.modules.personal.features.socialfeed.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.luminance
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.util.Locale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import soc.athara.app.modules.personal.features.socialfeed.model.FeedCta
import soc.athara.app.modules.personal.features.socialfeed.model.FeedOffer
import soc.athara.app.modules.personal.features.socialfeed.model.FeedProduct
import soc.athara.app.modules.personal.features.socialfeed.feed.SocialFeedState
import soc.athara.app.modules.personal.R
import soc.athara.app.modules.personal.features.socialfeed.model.FeedPost

/** Width of the card outline. */
private val OutlineWidth = 0.5.dp

/** Light-gray outline framing each post card (a step darker than the feed divider so it reads on the #F5F5F5 background). */
private val CardOutline = Color(0xFFDADFE0)

/** Post Hero Image frame on the card: 4:3 (20dp rounded corners come from FeedImageShape). */
private const val CardImageAspect = 4f / 3f

/**
 * Feed post card (business-style layout):
 * header (Save at far right) -> rating -> description -> hero image
 * -> featured products -> offer -> CTA -> optional source line
 * -> engagement bar (Like, Comment, Share, left to right).
 */
@Composable
internal fun PostCard(
    post: FeedPost,
    colors: FeedColors,
    state: SocialFeedState,
    onRequireAccount: () -> Boolean,
    modifier: Modifier = Modifier,
    onReadMore: (FeedPost) -> Unit = {},
    onLike: () -> Unit = {},
    onSave: () -> Unit = {},
) {
    val surface = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)

    var showComments by remember(post.id) { mutableStateOf(false) }
    var showReviews by remember(post.id) { mutableStateOf(false) }

    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .border(width = OutlineWidth, color = CardOutline, shape = shape)
            .clip(shape),
    ) {
        CardHeader(post, colors, onSave)
        RatingLine(post, colors) { if (onRequireAccount()) showReviews = true }

        Text(
            text = post.caption,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 20.dp),
        )

        // Posts without an image simply have no hero.
        if (post.heroImageUrl != null) {
            Spacer(Modifier.height(12.dp))
            PostHeroImage(
                post = post,
                modifier = Modifier.padding(horizontal = 20.dp),
                aspectRatio = CardImageAspect,
            )
        }

        if (post.products.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            FeaturedProducts(post.products, colors)
        }

        post.offer?.let {
            Spacer(Modifier.height(16.dp))
            OfferBox(it, colors, surface)
        }

        CtaButton(post, colors) { if (onRequireAccount()) showReviews = true }

        if (post.sourceLabel != null) SourceLine(post, colors, onReadMore)

        Spacer(Modifier.height(8.dp))
        HorizontalDivider(
            color = colors.divider,
            thickness = 1.dp,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        EngagementBar(
            post = post, colors = colors, requireAccount = onRequireAccount, onLike = onLike,
            onComment = { if (onRequireAccount()) showComments = true },
        )
        Spacer(Modifier.height(4.dp))
    }

    if (showComments) CommentsSheet(post, state) { showComments = false }
    if (showReviews) ReviewsSheet(post, state) { showReviews = false }
}

/**
 * Header driven by the partner who made the post: their logo (Storefront icon until it loads, or if they have none),
 * business name, and "location · time ago" (or "location · Sponsored" for promoted posts). Save sits at the far right.
 */
@Composable
private fun CardHeader(post: FeedPost, colors: FeedColors, onSave: () -> Unit) {
    val subtitle = listOfNotNull(
        post.location.takeIf { it.isNotBlank() },
        if (post.isPromoted) stringResource(R.string.socialfeed_sponsored) else post.timeAgo.takeIf { it.isNotBlank() },
    ).joinToString("  ·  ")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PartnerLogo(logoUrl = post.authorLogoUrl, tint = colors.textPrimary)
        Column(modifier = Modifier.padding(start = 14.dp).weight(1f)) {
            Text(
                text = post.authorName,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        // Far right: outlined Save (gray, black once saved)
        SaveButton(saved = post.isSaved, colors = colors, onClick = onSave)
    }
}

/** 52dp logo tile; falls back to the Storefront icon when there is no logo or it fails to load. */
@Composable
private fun PartnerLogo(logoUrl: String?, tint: Color) {
    var failed by remember(logoUrl) { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
        contentAlignment = Alignment.Center,
    ) {
        if (logoUrl != null && !failed) {
            AsyncImage(
                model = logoUrl,
                imageLoader = rememberFeedImageLoader(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                onError = { failed = true },
                modifier = Modifier.fillMaxSize().padding(6.dp),
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.Storefront,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

@Composable
private fun RatingLine(post: FeedPost, colors: FeedColors, onClick: () -> Unit) {
    Row(
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Star, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(18.dp))
        Text(
            text = if (post.ratingCount > 0) {
                String.format(Locale.US, "%.1f ", post.rating) + stringResource(R.string.socialfeed_reviews, post.ratingCount)
            } else {
                stringResource(R.string.socialfeed_write_review)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}

@Composable
private fun FeaturedProducts(products: List<FeedProduct>, colors: FeedColors) {
    Text(
        text = stringResource(R.string.socialfeed_featured_products),
        style = MaterialTheme.typography.titleLarge,
        color = colors.textPrimary,
        modifier = Modifier.padding(horizontal = 20.dp),
    )
    Spacer(Modifier.height(12.dp))
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(products) { product ->
            Column(modifier = Modifier.width(72.dp)) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Storefront, contentDescription = null, tint = colors.textSecondary)
                    if (product.imageUrl != null) {
                        AsyncImage(
                            model = product.imageUrl,
                            imageLoader = rememberFeedImageLoader(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                if (product.name.isNotEmpty()) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textPrimary,
                        maxLines = 2,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                product.price?.takeIf { it > 0 }?.let {
                    Text(
                        text = if (it % 1.0 == 0.0) "₱${it.toLong()}" else "₱" + String.format(Locale.US, "%.2f", it),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun OfferBox(offer: FeedOffer, colors: FeedColors, surface: Color) {
    Column(
        modifier = Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(surface)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            text = stringResource(R.string.socialfeed_special_offer),
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xFF1B7F4B),
        )
        Text(text = offer.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
        if (offer.endDate.isNotBlank()) {
            Text(
                text = stringResource(R.string.socialfeed_offer_ends, offer.endDate),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** The partner's call-to-action. In-app pages other than reviews do not exist in this app yet, so those show no button. */
@Composable
private fun CtaButton(post: FeedPost, colors: FeedColors, onReviews: () -> Unit) {
    val cta = post.cta ?: return
    if (cta.type == "app" && cta.value != "reviews") return
    if (cta.type !in setOf("app", "map") && cta.value.isBlank()) return
    val context = LocalContext.current
    val fill = remember(cta.color) {
        runCatching { Color(android.graphics.Color.parseColor(cta.color)) }.getOrNull()
    } ?: colors.textPrimary

    Spacer(Modifier.height(16.dp))
    Button(
        onClick = {
            if (cta.type == "app") {
                onReviews()
            } else {
                try {
                    context.startActivity(ctaIntent(post, cta))
                } catch (e: ActivityNotFoundException) {
                    Toast.makeText(context, R.string.socialfeed_cta_no_app, Toast.LENGTH_SHORT).show()
                }
            }
        },
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = fill,
            contentColor = if (fill.luminance() > 0.5f) Color.Black else Color.White,
        ),
        modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(44.dp),
    ) {
        Text(
            text = cta.label.ifBlank { stringResource(R.string.socialfeed_cta_open) },
            style = MaterialTheme.typography.titleSmall,
        )
    }
}

/** The value is typed by a partner: web links are forced to http(s), everything else gets a fixed scheme. */
private fun ctaIntent(post: FeedPost, cta: FeedCta): Intent {
    val value = cta.value.trim()
    val uri = when (cta.type) {
        "call" -> Uri.fromParts("tel", value, null)
        "wa" -> Uri.parse("https://wa.me/" + value.filter { it.isDigit() })
        "mail" -> Uri.fromParts("mailto", value, null)
        "map" -> if (post.latitude != null && post.longitude != null) {
            Uri.parse("geo:${post.latitude},${post.longitude}?q=${post.latitude},${post.longitude}")
        } else {
            Uri.parse("geo:0,0?q=" + Uri.encode(post.location))
        }
        else -> Uri.parse(
            if (value.startsWith("http://", true) || value.startsWith("https://", true)) value else "https://$value",
        )
    }
    val action = when (cta.type) {
        "call" -> Intent.ACTION_DIAL
        "mail" -> Intent.ACTION_SENDTO
        else -> Intent.ACTION_VIEW
    }
    return Intent(action, uri)
}

/** Like, Comment, Share in sequence from left to right; counts sit next to their icons. */
@Composable
private fun EngagementBar(
    post: FeedPost,
    colors: FeedColors,
    requireAccount: () -> Boolean,
    onLike: () -> Unit,
    onComment: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LikeButton(liked = post.isLiked, colors = colors, onClick = onLike)
        AnimatedCount(text = post.likeCount, color = colors.textSecondary)

        Spacer(modifier = Modifier.width(8.dp))
        CommentButton(tint = colors.textSecondary, onClick = onComment)
        AnimatedCount(text = post.commentCount, color = colors.textSecondary)

        Spacer(modifier = Modifier.width(8.dp))
        ShareButton(tint = colors.textSecondary, onClick = { requireAccount() })
    }
}

@Composable
private fun SourceLine(post: FeedPost, colors: FeedColors, onReadMore: (FeedPost) -> Unit, modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    val url = post.sourceUrl
    val action: (() -> Unit)? = when {
        post.articleTitle != null -> ({ onReadMore(post) })
        url != null -> ({ uriHandler.openUri(url) })
        else -> null
    }
    Text(
        text = post.sourceLabel.orEmpty() +
            if (action != null) "  •  " + stringResource(R.string.socialfeed_read_more) else "",
        style = MaterialTheme.typography.bodySmall,
        color = colors.textSecondary,
        modifier = modifier
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .then(if (action != null) Modifier.clickable { action() } else Modifier),
    )
}
