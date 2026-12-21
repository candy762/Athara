package soc.athara.app.modules.partner.map

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import soc.athara.app.modules.partner.R
import soc.athara.app.modules.partner.map.ui.theme.MapTheme

/**
 * Post step 2: the full map. Search a place or drop a pin to add it; every pin on the map when Publish is tapped becomes a place
 * of the post (the first one added is the main location). With no pin the post keeps the profile location as plain text.
 */
@Composable
internal fun PostLocationStep(
    onBack: () -> Unit,
    fallbackLocation: String,
    onPublish: (List<PostPlace>) -> Unit,
    modifier: Modifier = Modifier,
    /** Places already on the map (Edit post); empty for a new post. */
    initialPlaces: List<PostPlace> = emptyList(),
    @StringRes publishLabel: Int = R.string.partner_add_post_publish,
) {
    MapTheme {
        Box(modifier.fillMaxSize().background(Color.White)) {
            MapScreen(PostMode(fallbackLocation, initialPlaces, publishLabel, onBack, onPublish))
        }
    }
}

/** Turns [MapScreen] into the post location step: a bar on top with Back and Publish, and pins start from [initialPlaces] and are not saved. */
internal class PostMode(
    val fallbackLocation: String,
    val initialPlaces: List<PostPlace>,
    @StringRes val publishLabel: Int,
    val onBack: () -> Unit,
    val onPublish: (List<PostPlace>) -> Unit,
)

@Composable
internal fun PostBar(mode: PostMode, placeCount: Int, onPublish: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(onClick = mode.onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.partner_map_post_back))
            }
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.partner_add_post_step2), style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(R.string.partner_map_post_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Button(onClick = onPublish) {
                Text(
                    if (placeCount == 0) stringResource(mode.publishLabel)
                    else "${stringResource(mode.publishLabel)} ($placeCount)",
                )
            }
        }
        Text(
            if (placeCount == 0) stringResource(R.string.partner_map_post_fallback, mode.fallbackLocation.ifBlank { "—" })
            else stringResource(R.string.partner_map_post_hint),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
    }
}
