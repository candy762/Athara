package soc.athara.app.modules.partner.home.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.location.LocationManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.Style
import org.maplibre.android.snapshotter.MapSnapshotter
import soc.athara.app.modules.partner.R
import soc.athara.app.modules.partner.map.LIBERTY_STYLE
import soc.athara.app.modules.partner.map.PostPlace
import soc.athara.app.modules.partner.map.SearchHit
import soc.athara.app.modules.partner.map.geocode
import soc.athara.app.modules.partner.map.reverseGeocode

/** Expandable card that ties a post to one destination: search, current location, or the full map. */
@Composable
internal fun LocationPicker(
    place: PostPlace?,
    /** Text kept by a post that has a location but no map point. */
    plainText: String,
    onSelect: (PostPlace?) -> Unit,
    onOpenMap: () -> Unit,
) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val accent = if (PartnerColors.isDark) Color(0xFF4FB3E8) else Color(0xFF0077B6)
    var expanded by remember { mutableStateOf(true) }
    var changing by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var hits by remember { mutableStateOf<List<SearchHit>>(emptyList()) }
    var status by remember { mutableStateOf<Int?>(null) }
    var locating by remember { mutableStateOf(false) }

    fun choose(p: PostPlace?) {
        query = ""; hits = emptyList(); status = null; changing = false
        focus.clearFocus()
        onSelect(p)
    }

    // Search as the partner types, after a short pause.
    LaunchedEffect(query) {
        hits = emptyList(); status = null
        val q = query.trim()
        if (q.length < 3) return@LaunchedEffect
        delay(400)
        try {
            hits = geocode(q)
            if (hits.isEmpty()) status = R.string.partner_location_none
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            status = R.string.partner_location_failed
        }
    }

    fun noFix() {
        locating = false
        Toast.makeText(context, R.string.partner_location_no_fix, Toast.LENGTH_LONG).show()
    }

    fun locate() {
        locating = true
        currentLocation(context) { at ->
            if (at == null) noFix()
            else scope.launch {
                val name = runCatching { reverseGeocode(at)?.name }.getOrNull()
                    ?: context.getString(R.string.partner_map_post_pinned)
                locating = false
                choose(PostPlace(name, at.latitude, at.longitude))
            }
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted.values.any { it }) locate() else noFix()
    }
    val onCurrent = {
        val permissions = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (permissions.any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }) locate()
        else permission.launch(permissions)
    }

    Column(
        Modifier.fillMaxWidth().padding(top = 8.dp).neu(20.dp, pressed = expanded).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth().clickable { expanded = !expanded }, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.partner_location_title), color = PartnerColors.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (!expanded && place != null) place.name else stringResource(R.string.partner_location_helper),
                    color = PartnerColors.textSecondary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown, null, tint = accent)
        }

        AnimatedVisibility(expanded) {
            // The padding keeps the shadows inside the area the animation clips to.
            Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (place == null || changing) {
                    Row(
                        Modifier.fillMaxWidth().neu(14.dp, pressed = true).padding(start = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.LocationOn, null, tint = accent, modifier = Modifier.size(22.dp))
                        Box(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                            if (query.isEmpty()) Text(
                                stringResource(R.string.partner_location_search),
                                color = PartnerColors.textSecondary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                            BasicTextField(
                                query, { query = it.take(100) }, singleLine = true,
                                textStyle = TextStyle(color = PartnerColors.textPrimary, fontSize = 15.sp),
                                cursorBrush = SolidColor(accent), modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Box(
                            Modifier.padding(6.dp).size(36.dp).neu(12.dp, pressed = locating).clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !locating, onClick = onCurrent),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (locating) CircularProgressIndicator(Modifier.size(18.dp), color = accent, strokeWidth = 2.dp)
                            else Icon(Icons.Outlined.MyLocation, stringResource(R.string.partner_location_current), tint = accent)
                        }
                    }
                    hits.forEach { hit ->
                        PlaceRow(
                            hit.name, accent,
                            Modifier.neu(14.dp).clip(RoundedCornerShape(14.dp))
                                .clickable { choose(PostPlace(hit.name, hit.lat, hit.lon)) }.padding(8.dp),
                        )
                    }
                    status?.let { Text(stringResource(it), color = PartnerColors.textSecondary, fontSize = 13.sp) }
                    if (place == null && plainText.isNotBlank()) {
                        Text(plainText, color = PartnerColors.textSecondary, fontSize = 13.sp)
                    }
                    NeuButton(stringResource(R.string.partner_location_open_map), accent, onOpenMap)
                } else {
                    PlaceRow(place.name, accent)
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        NeuButton(stringResource(R.string.partner_location_change), accent, { changing = true })
                        NeuButton(stringResource(R.string.partner_location_remove), accent, { choose(null) })
                    }
                    MapPreview(place, accent, onOpenMap)
                }
            }
        }
    }
}

/** Pin icon, place name, then the rest of the address underneath. */
@Composable
private fun PlaceRow(fullName: String, accent: Color, modifier: Modifier = Modifier) {
    val details = fullName.substringAfter(", ", "")
    Row(modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(40.dp).neu(12.dp),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Outlined.LocationOn, null, tint = accent) }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(fullName.substringBefore(", "), color = PartnerColors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            if (details.isNotEmpty()) {
                Text(details, color = PartnerColors.textSecondary, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** A still picture of the map around the place; tapping it opens the full map. */
@Composable
private fun MapPreview(place: PostPlace, accent: Color, onClick: () -> Unit) {
    val context = LocalContext.current
    val density = LocalDensity.current
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(140.dp).neu(16.dp).padding(6.dp).clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val width = with(density) { maxWidth.roundToPx() }
        val height = with(density) { 140.dp.roundToPx() }
        var picture by remember(place) { mutableStateOf<Bitmap?>(null) }
        DisposableEffect(place, width) {
            MapLibre.getInstance(context.applicationContext)
            val snapshotter = MapSnapshotter(
                context,
                MapSnapshotter.Options(width, height)
                    .withStyleBuilder(Style.Builder().fromUri(LIBERTY_STYLE))
                    .withCameraPosition(
                        CameraPosition.Builder().target(LatLng(place.latitude, place.longitude)).zoom(15.0).build(),
                    ),
            )
            snapshotter.start({ snapshot -> picture = snapshot.bitmap })
            onDispose { snapshotter.cancel() }
        }
        picture?.let {
            Image(it.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
        }
        // Lifted by half its height so the tip sits on the point.
        Icon(Icons.Outlined.LocationOn, null, tint = accent, modifier = Modifier.padding(bottom = 36.dp).size(36.dp))
        Text(
            stringResource(R.string.partner_location_open_map), color = Color.White, fontSize = 12.sp,
            modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp).clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.55f)).padding(horizontal = 12.dp, vertical = 4.dp),
        )
    }
}

/** One fresh fix, or null when location is off or nothing comes back. The caller checks the permission. */
@SuppressLint("MissingPermission")
private fun currentLocation(context: Context, onResult: (LatLng?) -> Unit) {
    val manager = context.getSystemService(LocationManager::class.java)
    val provider = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
        .firstOrNull { manager.isProviderEnabled(it) }
    if (provider == null) return onResult(null)
    runCatching {
        manager.getCurrentLocation(provider, null, ContextCompat.getMainExecutor(context)) { l ->
            onResult(l?.let { LatLng(it.latitude, it.longitude) })
        }
    }.onFailure { onResult(null) }
}
