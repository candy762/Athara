package soc.athara.app.modules.personal.features.socialfeed.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import soc.athara.app.modules.personal.R
import soc.athara.app.modules.personal.features.socialfeed.data.FeedException
import soc.athara.app.modules.personal.features.socialfeed.feed.SocialFeedState
import soc.athara.app.modules.personal.features.socialfeed.model.FeedComment
import soc.athara.app.modules.personal.features.socialfeed.model.FeedPost
import soc.athara.app.modules.personal.features.socialfeed.model.FeedReview

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CommentsSheet(post: FeedPost, state: SocialFeedState, onDismiss: () -> Unit) {
    var comments by remember { mutableStateOf<List<FeedComment>?>(null) }
    var draft by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var sending by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(post.id) {
        try {
            comments = state.comments(post.id)
        } catch (e: FeedException) {
            error = e.message
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp).imePadding()) {
            Text(stringResource(R.string.socialfeed_comments), style = MaterialTheme.typography.titleLarge)
            if (comments?.isEmpty() == true) {
                Text(stringResource(R.string.socialfeed_no_comments), modifier = Modifier.padding(vertical = 16.dp))
            }
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 320.dp)) {
                items(comments.orEmpty(), key = { it.id }) {
                    Column(Modifier.padding(vertical = 8.dp)) {
                        Text(it.author, style = MaterialTheme.typography.titleSmall)
                        Text(it.body, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 16.dp)) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(1000) },
                    placeholder = { Text(stringResource(R.string.socialfeed_add_comment)) },
                    maxLines = 4,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    enabled = draft.isNotBlank() && !sending,
                    onClick = {
                        sending = true
                        scope.launch {
                            try {
                                val sent = state.addComment(post.id, draft.trim())
                                comments = comments.orEmpty() + sent
                                draft = ""
                                error = null
                            } catch (e: FeedException) {
                                error = e.message
                            } finally {
                                sending = false
                            }
                        }
                    },
                ) { Text(stringResource(R.string.socialfeed_send)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReviewsSheet(post: FeedPost, state: SocialFeedState, onDismiss: () -> Unit) {
    var reviews by remember { mutableStateOf<List<FeedReview>?>(null) }
    var rating by remember { mutableIntStateOf(0) }
    var draft by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var sending by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(post.partnerId) {
        try {
            val loaded = state.reviews(post.partnerId)
            reviews = loaded
            loaded.firstOrNull { it.mine }?.let {
                rating = it.rating
                draft = it.body
            }
        } catch (e: FeedException) {
            error = e.message
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp).imePadding()) {
            Text(post.authorName, style = MaterialTheme.typography.titleLarge)
            if (reviews?.isEmpty() == true) {
                Text(stringResource(R.string.socialfeed_no_reviews), modifier = Modifier.padding(vertical = 8.dp))
            }
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 240.dp)) {
                items(reviews.orEmpty(), key = { it.id }) {
                    Column(Modifier.padding(vertical = 8.dp)) {
                        val author = it.author.ifBlank { stringResource(R.string.socialfeed_traveler) }
                        Text("$author  ·  ${"★".repeat(it.rating.coerceIn(0, 5))}", style = MaterialTheme.typography.titleSmall)
                        if (it.body.isNotBlank()) Text(it.body, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Row {
                for (star in 1..5) {
                    IconButton(onClick = { rating = star }) {
                        Icon(
                            imageVector = if (star <= rating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            contentDescription = "$star",
                            tint = Color(0xFFF59E0B),
                        )
                    }
                }
            }
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.take(1000) },
                placeholder = { Text(stringResource(R.string.socialfeed_review_hint)) },
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            TextButton(
                enabled = rating > 0 && !sending,
                modifier = Modifier.align(Alignment.End).padding(bottom = 16.dp),
                onClick = {
                    sending = true
                    scope.launch {
                        try {
                            reviews = state.putReview(post.partnerId, rating, draft.trim())
                            error = null
                        } catch (e: FeedException) {
                            error = e.message
                        } finally {
                            sending = false
                        }
                    }
                },
            ) { Text(stringResource(R.string.socialfeed_send)) }
        }
    }
}
