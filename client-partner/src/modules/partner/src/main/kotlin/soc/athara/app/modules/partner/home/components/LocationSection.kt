package soc.athara.app.modules.partner.home.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import soc.athara.app.modules.partner.R
import soc.athara.app.modules.partner.map.PostPlace

/** Main pin first, then branches or numbered route stops. */
@Composable
internal fun LocationSection(
    type: String?,
    details: MutableMap<String, String>,
    places: List<PostPlace>,
    plainText: String,
    onPlacesChange: (List<PostPlace>) -> Unit,
    onOpenMap: () -> Unit,
) {
    val allowed = PostDetails.locationKinds(type)
    val kind = details["locationType"]?.takeIf { it in allowed } ?: "one"
    LocationPicker(
        place = places.firstOrNull(),
        plainText = plainText,
        onSelect = { picked -> onPlacesChange(if (picked == null) places.drop(1) else listOf(picked) + places.drop(1)) },
        onOpenMap = onOpenMap,
    )
    Text(
        stringResource(if (PostDetails.pinRequired(type, details)) R.string.partner_pin_required else R.string.partner_pin_optional),
        color = PartnerColors.textSecondary, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp),
    )
    if (type == "EVENTS") PinSwitch(R.string.partner_pin_online, details, "online")
    if (type == "PLACES") PinSwitch(R.string.partner_pin_area, details, "area")
    var more by rememberSaveable { mutableStateOf(false) }
    if (!more && kind == "one" && places.size < 2) {
        TextButton(onClick = { more = true }) { Text(stringResource(R.string.partner_pin_more), color = formAccent()) }
    } else {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("one" to R.string.partner_pin_one, "branches" to R.string.partner_pin_branches, "route" to R.string.partner_pin_route)
            .filter { it.first in allowed }
            .forEach { (key, label) ->
                FilterChip(selected = kind == key, onClick = { details["locationType"] = key }, label = { Text(stringResource(label)) })
            }
    }
    }
    // Extra points stay listed even after switching back to one pin, so none are hidden.
    places.drop(1).forEachIndexed { i, place ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            val name = if (kind == "route") "${i + 1}. ${place.name}" else place.name
            Text(name, color = PartnerColors.textPrimary, fontSize = 14.sp, maxLines = 2, modifier = Modifier.weight(1f))
            TextButton(onClick = { onPlacesChange(listOf(place) + (places - place)) }) {
                Text(stringResource(R.string.partner_pin_make_main), color = formAccent())
            }
            TextButton(onClick = { onPlacesChange(places - place) }) {
                Text(stringResource(R.string.partner_block_remove), color = PartnerColors.textSecondary)
            }
        }
    }
    if (kind != "one") OutlinedButton(onClick = onOpenMap) { Text(stringResource(R.string.partner_pin_add), color = formAccent()) }
}

@Composable
private fun PinSwitch(label: Int, details: MutableMap<String, String>, key: String) {
    val on = details[key] == "1"
    Row(
        Modifier.fillMaxWidth().toggleable(on, role = Role.Switch) { details[key] = if (it) "1" else "" }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(label), color = PartnerColors.textPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Switch(checked = on, onCheckedChange = null)
    }
}
