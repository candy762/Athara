package soc.athara.app.modules.partner.home.components

import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import soc.athara.app.modules.partner.R
import soc.athara.app.modules.partner.map.PostLocationStep

/**
 * New post, opened from the + button on [PostScreen] and from the Home "Create post" buttons. [PostForm] publishes;
 * [PostLocationStep] is its place picker.
 */
@Composable
internal fun AddPostScreen(
    /** Whose posts "Choose from my posts" lists. */
    ownerKey: String,
    defaultLocation: String,
    onDismiss: () -> Unit,
    onSave: (ShowcaseCardDraft) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val draft = remember { PostDraftStore.load(context, ownerKey, null) }
    var places by remember { mutableStateOf(draft?.places.orEmpty().take(1)) }
    var picking by remember { mutableStateOf(false) }
    // A post with no map places keeps its location as plain text.
    val fallback = defaultLocation.trim()

    Box(modifier.fillMaxSize()) {
        PostForm(
            titleRes = R.string.partner_add_post_title,
            initial = null, ownerKey = ownerKey, defaultLocation = defaultLocation,
            onDismiss = onDismiss,
            onSave = { d -> onSave(d.copy(location = places.firstOrNull()?.name ?: fallback, places = places)) },
            onDelete = null,
            places = places, onPickLocation = { picking = true }, onPlacesChange = { places = it }, draft = draft,
        )

        if (picking) {
            PostLocationStep(
                onBack = { picking = false },
                fallbackLocation = fallback,
                initialPlaces = places,
                publishLabel = R.string.partner_showcase_card_location_done,
                onPublish = { places = it.take(1); picking = false },
            )
        }
    }
}
