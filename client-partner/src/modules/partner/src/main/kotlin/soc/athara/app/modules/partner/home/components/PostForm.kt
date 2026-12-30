package soc.athara.app.modules.partner.home.components

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.unit.offset
import androidx.compose.ui.layout.layout
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.BlendMode
import soc.athara.app.shared.designsystem.AppPalette
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Museum
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Hiking
import androidx.compose.material.icons.outlined.Attractions
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.Tour
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.ui.platform.LocalConfiguration
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.outlined.LocalBar
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import soc.athara.app.modules.partner.R
import soc.athara.app.modules.partner.map.PostPlace
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.ColorFilter
import java.io.File
import androidx.compose.ui.res.painterResource


private const val DescriptionLimit = 2000


private const val MaxShowcase = 6

private const val HeaderLimit = 80


private const val LocationLimit = 120

private const val CtaLabelLimit = 30

private val ThumbSize = 96.dp


private enum class ShowcaseCardCategory(val key: String, val label: Int, val hint: Int, val glyph: String) {
    PLACES("PLACES", R.string.partner_category_places, R.string.partner_category_places_hint, "⌖\uFE0E"),
    FOOD_DRINKS("FOOD_DRINKS", R.string.partner_category_food, R.string.partner_category_food_hint, "♨\uFE0E"),
    ACCOMMODATIONS("ACCOMMODATIONS", R.string.partner_category_stay, R.string.partner_category_stay_hint, "⌂\uFE0E"),
    ACTIVITIES("ACTIVITIES", R.string.partner_category_activities, R.string.partner_category_activities_hint, "✳\uFE0E"),
    EVENTS("EVENTS", R.string.partner_category_events, R.string.partner_category_events_hint, "◷\uFE0E"),
    LOCAL_PRODUCTS("LOCAL_PRODUCTS", R.string.partner_category_products, R.string.partner_category_products_hint, "◇\uFE0E"),
    LOCAL_SERVICES("LOCAL_SERVICES", R.string.partner_category_services, R.string.partner_category_services_hint, "↗\uFE0E"),
}


internal data class ShowcaseCardDraft(
    /** Optional; blank = no header. */
    val header: String,
    val tagline: String,
    
    val imagePath: String,
    val location: String,
    val showcasePaths: List<String>,
    val categories: List<String>,
    /** Blank when the Call-to-Action section is collapsed (no button on the post). */
    val ctaType: String,
    val ctaLabel: String,
    val ctaValue: String,
    val ctaIcon: String,
    val ctaStyle: String,
    val ctaColor: String,
    val ctaExternal: Boolean,
    /** Isolation key shared by the post and the entries on its own Showcase list. */
    val scope: String,
    /** Places picked on the map (first = main, its name is [location]); empty when the location is plain text. */
    val places: List<PostPlace> = emptyList(),
    val details: Map<String, String> = emptyMap(),
)




@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PostForm(
    @StringRes titleRes: Int,
    initial: ShowcaseCard?,
    /** Whose posts "Choose from my posts" lists. */
    ownerKey: String,
    defaultLocation: String,
    onDismiss: () -> Unit,
    onSave: (ShowcaseCardDraft) -> Unit,
    onDelete: (() -> Unit)?,
    modifier: Modifier = Modifier,
    /** Places picked on the map; the parent owns them because it also shows the map step. */
    places: List<PostPlace>,
    onPickLocation: () -> Unit,
    onPlacesChange: (List<PostPlace>) -> Unit,
    /** A saved draft to carry on from, or null. */
    draft: ShowcaseCard? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val originalPath = initial?.imagePath
    val start = draft ?: initial
    // The featured photo a saved draft points at must survive closing the form.
    val draftPath = draft?.imagePath
    // Random key tying this post to its own Showcase list. A saved post keeps the key stored for it (read from the store,
    // because the post object handed in can be older than the store after a cancelled edit).
    val storedScope = remember { initial?.let { p -> ShowcaseCardStore.load(context, ownerKey).firstOrNull { it.id == p.id }?.scope }.orEmpty() }
    val postScope = remember { draft?.scope?.ifBlank { null } ?: storedScope.ifBlank { UUID.randomUUID().toString() } }

    var header by remember { mutableStateOf(start?.header ?: "") }
    var description by remember { mutableStateOf(start?.tagline ?: "") }
    // A collapsed section is "not added": its content is kept while editing but not saved to the post.
    var ctaOn by remember { mutableStateOf(!start?.ctaType.isNullOrBlank()) }
    val cta = remember { CtaFormState(start).also { if (it.label.isBlank()) it.label = context.getString(it.dest.suggestions.first()) } }
    var imagePath by remember { mutableStateOf(draft?.imagePath ?: originalPath) }
    val last = remember { context.getSharedPreferences("post_suggestions", Context.MODE_PRIVATE) }
    var type by remember {
        mutableStateOf(PostDetails.category(start?.categories?.firstOrNull()))
    }
    val details = remember {
        mutableStateMapOf<String, String>().apply {
            putAll(
                PostDetails.upgrade(
                    type, start?.details.orEmpty(),
                    context.getString(R.string.partner_field_price), context.getString(R.string.partner_block_options),
                ),
            )
        }
    }
    val allDetails: () -> Map<String, String> = { PostDetails.clean(type, details.toMap()) }
    var importing by remember { mutableIntStateOf(0) }
    var confirmDelete by remember { mutableStateOf(false) }
    var previewing by remember { mutableStateOf(false) }
    var viewFeatured by remember { mutableStateOf(false) }
    var showShowcasePicker by remember { mutableStateOf(false) }
    var step by remember { mutableIntStateOf(0) }
    // Which showcase card the list opens on (null = just the list). Bumped when the list closes so the row reloads.
    var pickerCardId by remember { mutableStateOf<Long?>(null) }
    var listVersion by remember { mutableIntStateOf(0) }
    // This post's own Showcase list, read fresh every time ShowcaseListScreen has been visited.
    val rowItems = remember(ownerKey, postScope, listVersion, ShowcaseSync.revision) {
        scopedShowcasePhotos(ShowcaseCardStore.load(context, ownerKey), postScope)
    }
    // A post saved before posts had their own list: give it a key right away (so a cancelled edit cannot orphan entries made
    // on its list) and turn the photos it already holds into entries of its own list, so they show on ShowcaseListScreen,
    // where they can be read, edited and deleted.
    LaunchedEffect(Unit) {
        if (initial != null && storedScope.isBlank()) {
            val all = ShowcaseCardStore.load(context, ownerKey)
            var nextId = maxOf(System.currentTimeMillis(), (all.maxOfOrNull { it.id } ?: 0L) + 1)
            val entries = initial.showcasePaths.filter { File(it).isFile }.map { path ->
                ShowcaseCard(
                    nextId++, "", "", imagePath = path, location = initial.location,
                    createdAt = File(path).lastModified().takeIf { it > 0L }?.div(1000) ?: initial.createdAt,
                    scope = postScope,
                )
            }
            val stamped = all.map { if (it.id == initial.id) it.copy(scope = postScope) else it }
            ShowcaseCardStore.save(context, ownerKey, entries + stamped)
            listVersion++
        }
    }

    val pickFeatured = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            importing++
            scope.launch {
                val path = withContext(Dispatchers.IO) { importShowcaseCardImage(context, uri) }
                if (path != null) {
                    if (imagePath != originalPath && imagePath != draftPath) deleteShowcaseCardImage(imagePath)
                    imagePath = path
                }
                importing--
            }
        }
    }
    val imageOnly = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)

    val fromPrice = remember(ownerKey, postScope, listVersion, ShowcaseSync.revision) {
        showcaseFromPrice(ShowcaseCardStore.load(context, ownerKey), postScope)
    }
    // What each step still needs; null when it is complete.
    val missing: List<Int?> = listOf(
        if (imagePath == null || description.isBlank() || type == null) R.string.partner_step_need_basics else null,
        if (places.isEmpty() && PostDetails.pinRequired(type, details)) R.string.partner_step_need_location else null,
        if (ctaOn && !cta.isValid) R.string.partner_step_need_button else null,
    )
    val valid = missing.all { it == null } && importing == 0
    // A step opens only once every step before it is complete.
    val reachable: (Int) -> Boolean = { target -> missing.take(target).all { it == null } }

    
    val cancel: () -> Unit = {
        if (imagePath != originalPath && imagePath != draftPath) deleteShowcaseCardImage(imagePath)
        // A post that was never saved or drafted leaves no entries behind on its Showcase list.
        if (initial == null && draft == null) discardShowcaseScope(context, ownerKey, postScope)
        onDismiss()
    }
    // The form as a card, for Draft and Preview.
    val asCard: () -> ShowcaseCard = {
        ShowcaseCard(
            initial?.id ?: 0L, header.trim(), description.trim(), imagePath = imagePath, likes = initial?.likes ?: 0,
            location = places.firstOrNull()?.name ?: initial?.location?.ifBlank { null } ?: defaultLocation.trim(),
            showcasePaths = scopedShowcasePhotos(ShowcaseCardStore.load(context, ownerKey), postScope).map { it.first },
            categories = listOfNotNull(type),
            ctaType = if (ctaOn) cta.dest.key else "", ctaLabel = cta.label.trim(), ctaValue = cta.value.trim(),
            ctaIcon = cta.icon, ctaStyle = "filled", ctaColor = DefaultCtaColor, ctaExternal = cta.external,
            scope = postScope, places = places, details = allDetails(),
        )
    }
    val saveDraft: () -> Unit = {
        if (draftPath != imagePath && draftPath != originalPath) deleteShowcaseCardImage(draftPath)
        PostDraftStore.save(context, ownerKey, initial?.id, asCard())
        Toast.makeText(context, R.string.partner_post_draft_saved, Toast.LENGTH_SHORT).show()
        onDismiss()
    }
    val publish: () -> Unit = {
        val featuredPath = imagePath
        if (valid && featuredPath != null) {
            last.edit().apply {
                putString("$ownerKey.category", type)
                places.firstOrNull()?.let {
                    putString("$ownerKey.place", it.name)
                    putString("$ownerKey.lat", it.latitude.toString())
                    putString("$ownerKey.lng", it.longitude.toString())
                }
            }.apply()
            
            if (originalPath != null && originalPath != featuredPath) deleteShowcaseCardImage(originalPath)
            if (draftPath != featuredPath && draftPath != originalPath) deleteShowcaseCardImage(draftPath)
            PostDraftStore.clear(context, ownerKey, initial?.id)
            // Isolated: the post keeps exactly the photos on its own Showcase list, read now (newest first).
            val attached = scopedShowcasePhotos(ShowcaseCardStore.load(context, ownerKey), postScope).map { it.first }
            onSave(
                ShowcaseCardDraft(
                    header = header.trim(), tagline = description.trim(), imagePath = featuredPath,
                    location = "", showcasePaths = attached, categories = listOfNotNull(type),
                    ctaType = if (ctaOn) cta.dest.key else "", ctaLabel = cta.label.trim(),
                    ctaValue = if (cta.dest.input == CtaInput.None) "" else cta.value.trim(),
                    ctaIcon = cta.icon, ctaStyle = "filled", ctaColor = DefaultCtaColor,
                    ctaExternal = cta.dest == CtaDest.Web && cta.external,
                    scope = postScope, details = allDetails(),
                ),
            )
        }
    }
    val back: () -> Unit = { if (step > 0) step-- else cancel() }
    BackHandler(onBack = back)

    val base = MaterialTheme.colorScheme.background
    Box(
        modifier.fillMaxSize().background(base)
            
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
            .windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility)
            .windowInsetsPadding(WindowInsets.navigationBarsIgnoringVisibility),
    ) {
        Column(Modifier.fillMaxSize().imePadding()) {
            
            Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                IconButton(onClick = cancel, modifier = Modifier.align(Alignment.CenterStart)) {
                    Icon(Icons.Outlined.Close, stringResource(R.string.partner_showcase_card_close), tint = PartnerColors.textPrimary)
                }
                // Sits right after the close button, which is 48 dp wide.
                Text(
                    stringResource(titleRes),
                    color = PartnerColors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 44.dp),
                )
                Text(
                    stringResource(R.string.partner_post_preview),
                    color = PartnerColors.textPrimary.copy(alpha = if (valid) 1f else 0.35f),
                    fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.CenterEnd)
                        .clickable(enabled = valid, role = Role.Button) { previewing = true }.padding(8.dp),
                )
            }

            StepTabs(current = step, reachable = reachable, onSelect = { step = it })

            Box(Modifier.weight(1f).fillMaxWidth()) {
                val scroll = remember(step) { ScrollState(0) }
                Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                    when (step) {
                        0 -> {
                            val featured = rememberFileBitmap(imagePath, maxSide = 1400)
                            var coverTextHeight by remember { mutableIntStateOf(0) }
                            val coverHeight = (LocalConfiguration.current.screenHeightDp * 0.42f).dp
                            Box(Modifier.fillMaxWidth().heightIn(min = coverHeight).background(PartnerColors.surfaceMuted)) {
                                if (featured != null) {
                                    Image(
                                        featured, null, contentScale = ContentScale.Crop,
                                        modifier = Modifier.matchParentSize().clickable(role = Role.Button) { viewFeatured = true },
                                    )
                                    EditPhotoPill(
                                        onClick = { pickFeatured.launch(imageOnly) },
                                        modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
                                    )
                                } else {
                                    PhotoGrid(
                                        textHeight = coverTextHeight, onClick = { pickFeatured.launch(imageOnly) },
                                        modifier = Modifier.matchParentSize(),
                                    )
                                }
                                CoverText(
                                    title = header, onTitle = { header = it.take(HeaderLimit) },
                                    description = description, onDescription = { description = it.take(DescriptionLimit) },
                                    modifier = Modifier.align(Alignment.BottomStart).onSizeChanged { coverTextHeight = it.height },
                                )
                            }

                            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                                var choosing by remember { mutableStateOf(type == null) }
                                val selected = ShowcaseCardCategory.entries.firstOrNull { it.key == type }
                                ExpandRow(
                                    R.string.partner_field_category,
                                    value = stringResource(selected?.label ?: R.string.partner_showcase_card_required),
                                    open = choosing, onToggle = { choosing = !choosing }, gap = false,
                                ) {
                                    ShowcaseCardCategory.entries.chunked(2).forEach { pair ->
                                        Row(
                                            Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(bottom = 10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            pair.forEach { c ->
                                                CategoryCard(c, selected = c.key == type, onClick = {
                                                    // A new category starts with all of its own sections.
                                                    if (type != c.key) details.remove(PostDetails.REMOVED)
                                                    type = c.key
                                                    choosing = false
                                                }, Modifier.weight(1f).fillMaxHeight())
                                            }
                                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                                // Suggestions come from the last published post and apply only when tapped.
                                val lastCategory = ShowcaseCardCategory.entries.firstOrNull { it.key == PostDetails.category(last.getString("$ownerKey.category", null)) }
                                if (type == null && lastCategory != null) {
                                    Suggestion(stringResource(lastCategory.label)) { type = lastCategory.key; choosing = false }
                                }
                            }
                        }

                        1 -> Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                            val pinNeeded = PostDetails.pinRequired(type, details)
                            StepHeading(
                                R.string.partner_section_location,
                                if (pinNeeded) R.string.partner_showcase_card_required else R.string.partner_row_optional,
                            )
                            LocationSection(
                                type = type, details = details, places = places,
                                plainText = initial?.location?.ifBlank { null } ?: defaultLocation,
                                onPlacesChange = onPlacesChange, onOpenMap = onPickLocation,
                            )
                            val lastName = last.getString("$ownerKey.place", null)
                            if (places.isEmpty() && lastName != null) {
                                Suggestion(lastName) {
                                    val lat = last.getString("$ownerKey.lat", null)?.toDoubleOrNull()
                                    val lng = last.getString("$ownerKey.lng", null)?.toDoubleOrNull()
                                    if (lat != null && lng != null) onPlacesChange(listOf(PostPlace(lastName, lat, lng)))
                                }
                            }
                            HomeSectionGap(Modifier.padding(top = 8.dp))

                            val itemized = Pricing.itemized(type)
                            if (!itemized) {
                                StepHeading(R.string.partner_block_price, R.string.partner_row_optional)
                                AdmissionPrice(type, details)
                                EarlierPrices(type, details)
                                HomeSectionGap(Modifier.padding(top = 8.dp))
                            }
                            StepHeading(
                                when (type) {
                                    "FOOD_DRINKS" -> R.string.partner_items_food
                                    "ACCOMMODATIONS" -> R.string.partner_items_stay
                                    "LOCAL_PRODUCTS" -> R.string.partner_items_products
                                    "LOCAL_SERVICES" -> R.string.partner_items_services
                                    else -> R.string.partner_showcase_card_showcase
                                },
                                R.string.partner_row_optional,
                            )
                            if (itemized) {
                                Text(
                                    if (fromPrice != null) stringResource(R.string.partner_items_from, Pricing.amount(fromPrice))
                                    else stringResource(R.string.partner_items_hint),
                                    color = PartnerColors.textSecondary, fontSize = 13.sp, modifier = Modifier.padding(bottom = 12.dp),
                                )
                            }
                            Row(
                                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                // Only this post's own Showcase list; tap a photo to open its card, "Add more" opens the whole list.
                                rowItems.forEach { (path, cardId) ->
                                    ShowcaseThumb(path, onRemove = null, onClick = { pickerCardId = cardId; showShowcasePicker = true })
                                }
                                AddMoreTile(R.string.partner_showcase_card_add_more, onClick = { pickerCardId = null; showShowcasePicker = true })
                            }
                            if (itemized) EarlierPrices(type, details)
                        }

                        else -> {
                            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                                var detailsOpen by remember { mutableStateOf(false) }
                                ExpandRow(
                                    R.string.partner_section_details, stringResource(R.string.partner_row_optional),
                                    open = detailsOpen, onToggle = { detailsOpen = !detailsOpen },
                                ) {
                                    DetailSections(type, details)
                                }
                                // A switch, so that putting the editor away can never remove the button by accident.
                                Row(
                                    Modifier.fillMaxWidth()
                                        .toggleable(ctaOn, role = Role.Switch) { ctaOn = it }
                                        .padding(vertical = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                                        Text(
                                            stringResource(R.string.partner_showcase_card_cta_title), color = PartnerColors.textPrimary,
                                            fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            stringResource(R.string.partner_showcase_card_cta_desc),
                                            color = PartnerColors.textSecondary, fontSize = 13.sp,
                                        )
                                    }
                                    Switch(checked = ctaOn, onCheckedChange = null)
                                }
                                if (ctaOn) {
                                    CtaEditor(cta)
                                    Spacer(Modifier.height(16.dp))
                                }
                            }
                            if (onDelete != null) {
                                DeleteButton(
                                    label = stringResource(if (confirmDelete) R.string.partner_showcase_card_delete_confirm else R.string.partner_showcase_card_delete),
                                    onClick = { if (confirmDelete) onDelete() else confirmDelete = true },
                                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 24.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }

            val lastStep = step == StepLabels.lastIndex
            missing[step]?.let {
                Text(
                    stringResource(it), color = PartnerColors.textSecondary, fontSize = 13.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                )
            }
            BottomBar(
                draftEnabled = importing == 0,
                primaryLabel = if (lastStep) R.string.partner_add_post_publish else R.string.partner_step_next,
                primaryEnabled = if (lastStep) valid else missing[step] == null && importing == 0,
                onDraft = saveDraft,
                onPrimary = { if (lastStep) publish() else step++ },
            )
        }
    }

    if (showShowcasePicker) {
        ShowcaseListScreen(
            ownerKey = ownerKey, defaultLocation = defaultLocation, openCardId = pickerCardId, postScope = postScope, showPrice = Pricing.itemized(type),
            onBack = { showShowcasePicker = false; pickerCardId = null; listVersion++ },
        )
    }

    if (viewFeatured) {
        FeaturedFullView(imagePath, onDismiss = { viewFeatured = false })
    }

    if (previewing) {
        Column(Modifier.fillMaxSize().background(base)) {
            PostDetailScreen(remember { asCard() }, onBack = { previewing = false }, modifier = Modifier.weight(1f), fromPrice = fromPrice)
            PublishButton(
                label = stringResource(R.string.partner_add_post_publish), enabled = valid, onClick = publish,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 10.dp),
            )
        }
    }
}


/** Title and description typed straight on the photo, over a fade that keeps them readable. */
@Composable
private fun CoverText(
    title: String, onTitle: (String) -> Unit, description: String, onDescription: (String) -> Unit, modifier: Modifier = Modifier,
) {
    var writing by remember { mutableStateOf(false) }
    Column(
        modifier.fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))))
            .padding(start = 20.dp, end = 20.dp, top = 56.dp, bottom = 16.dp),
    ) {
        CoverField(title, onTitle, R.string.partner_showcase_card_title_hint, TextStyle(color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold), 2)
        Spacer(Modifier.height(8.dp))
        CoverField(
            description, onDescription, R.string.partner_showcase_card_description_hint,
            TextStyle(color = Color.White, fontSize = 15.sp), if (writing) 8 else 3,
            Modifier.onFocusChanged { writing = it.isFocused },
        )
    }
}

@Composable
private fun CoverField(value: String, onChange: (String) -> Unit, hint: Int, style: TextStyle, lines: Int, modifier: Modifier = Modifier) {
    BasicTextField(
        value, onChange, modifier.fillMaxWidth(), textStyle = style, maxLines = lines, cursorBrush = SolidColor(Color.White),
        decorationBox = { field ->
            Box {
                if (value.isEmpty()) Text(stringResource(hint), style = style.copy(color = Color.White.copy(alpha = 0.75f)))
                field()
            }
        },
    )
}

/** A row showing its current value; its choices open underneath it. */
@Composable
private fun ExpandRow(label: Int, value: String?, open: Boolean, onToggle: () -> Unit, gap: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    // animateContentSize clips to its bounds, so widen them to the screen edges first or the gray band gets cut off.
    val fullWidth = Modifier.layout { measurable, constraints ->
        val extra = 20.dp.roundToPx() * 2
        val placeable = measurable.measure(constraints.offset(horizontal = extra))
        layout(constraints.maxWidth, placeable.height) { placeable.place(-extra / 2, 0) }
    }
    Column(fullWidth.fillMaxWidth().animateContentSize().padding(horizontal = 20.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onToggle).padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(label), color = PartnerColors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            if (value == null) Spacer(Modifier.weight(1f)) else Text(
                value, color = PartnerColors.textSecondary, fontSize = 14.sp, maxLines = 1,
                textAlign = TextAlign.End, modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
            )
            Icon(Icons.Outlined.KeyboardArrowDown, null, tint = PartnerColors.textSecondary, modifier = Modifier.rotate(if (open) 180f else 0f))
        }
        if (open) {
            content()
            if (gap) HomeSectionGap(Modifier.padding(top = 8.dp))
        } else {
            HorizontalDivider(color = PartnerColors.divider)
        }
    }
}

@Composable
private fun Suggestion(name: String, onConfirm: () -> Unit) {
    TextButton(onClick = onConfirm) { Text(stringResource(R.string.partner_suggestion_use, name), color = formAccent(), fontSize = 14.sp) }
}

@Composable
private fun DeleteButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(10.dp)
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, label = "deleteShowcaseCardScale")
    val red = MaterialTheme.colorScheme.error
    val fill = if (PartnerColors.isDark) AppPalette.ErrorContainer else Color(0xFFFDECEC)
    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .fillMaxWidth(0.9f)
            .height(32.dp)
            .clip(shape)
            .background(fill)
            .border(1.dp, red, shape)
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = red, fontFamily = DetailH1Font, fontWeight = FontWeight.Black, fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
private fun PublishButton(label: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val onAccent = if (PartnerColors.isDark) AppPalette.OnAccent else Color.White
    Box(
        modifier.clip(RoundedCornerShape(16.dp))
            .background(PartnerColors.accent.copy(alpha = if (enabled) 1f else 0.35f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = onAccent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

private val StepLabels = listOf(R.string.partner_step_basics, R.string.partner_step_place, R.string.partner_step_extras)

@Composable
private fun StepTabs(current: Int, reachable: (Int) -> Boolean, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StepLabels.forEachIndexed { i, label ->
            val enabled = reachable(i)
            Column(
                Modifier.weight(1f)
                    .selectable(selected = i == current, enabled = enabled, role = Role.Tab) { onSelect(i) }
                    .padding(vertical = 8.dp),
            ) {
                Box(
                    Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(50))
                        .background(if (i <= current) formAccent() else PartnerColors.divider),
                )
                Text(
                    stringResource(label), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    fontWeight = if (i == current) FontWeight.SemiBold else FontWeight.Normal,
                    color = PartnerColors.textPrimary.copy(alpha = if (i == current) 1f else if (enabled) 0.7f else 0.35f),
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun StepHeading(@StringRes label: Int, @StringRes note: Int) {
    Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(label), color = PartnerColors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        Text(stringResource(note), color = PartnerColors.textSecondary, fontSize = 13.sp)
    }
}

/** "Save draft" is the quiet action, "Next" or "Publish" the main one. */
@Composable
private fun BottomBar(draftEnabled: Boolean, @StringRes primaryLabel: Int, primaryEnabled: Boolean, onDraft: () -> Unit, onPrimary: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.weight(1f).height(48.dp).clickable(enabled = draftEnabled, role = Role.Button, onClick = onDraft),
            contentAlignment = Alignment.Center,
        ) { Text(stringResource(R.string.partner_post_draft), color = PartnerColors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
        Box(
            Modifier.weight(2f).height(48.dp).clip(RoundedCornerShape(8.dp))
                .background(formAccent().copy(alpha = if (primaryEnabled) 1f else 0.4f))
                .clickable(enabled = primaryEnabled, role = Role.Button, onClick = onPrimary),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(primaryLabel), fontSize = 15.sp, fontWeight = FontWeight.Bold,
                color = if (PartnerColors.isDark) AppPalette.OnAccent else Color.White,
            )
        }
    }
}

@Composable
private fun EditPhotoPill(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.partner_showcase_card_edit), color = Color.White,
        fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
        modifier = modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.55f))
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 18.dp, vertical = 8.dp),
    )
}

/** The empty cover: thin lines split it into 9 cells, and a tap anywhere picks a photo. The lines fade out before the text. */
@Composable
private fun PhotoGrid(textHeight: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val line = PartnerColors.textSecondary.copy(alpha = 0.4f)
    val addPhoto = stringResource(R.string.partner_showcase_card_photo_add)
    Box(
        modifier
            .clickable(role = Role.Button, onClickLabel = addPhoto, onClick = onClick)
            .semantics { contentDescription = addPhoto }
            .drawBehind {
                // CoverText has 56dp of empty space above its first line; the lines fade out across it.
                val fadeStart = (size.height - textHeight).coerceAtLeast(0f)
                val brush = Brush.verticalGradient(
                    listOf(line, Color.Transparent), startY = fadeStart, endY = fadeStart + 56.dp.toPx(),
                )
                val stroke = 1.dp.toPx()
                for (i in 1..2) {
                    val x = size.width * i / 3
                    val y = size.height * i / 3
                    drawLine(brush, Offset(x, 0f), Offset(x, size.height), stroke)
                    drawLine(brush, Offset(0f, y), Offset(size.width, y), stroke)
                }
            },
    )
}

/** Full-screen, uncropped view of the featured photo. Tap anywhere or press back to close. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FeaturedFullView(path: String?, onDismiss: () -> Unit) {
    val bitmap = rememberFileBitmap(path, maxSide = 2400)
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            Modifier.fillMaxSize().background(Color.Black)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            if (bitmap != null) Image(bitmap, null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.TopEnd).windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility).padding(8.dp)) {
                Icon(Icons.Outlined.Close, stringResource(R.string.partner_showcase_card_close), tint = Color.White)
            }
        }
    }
}

@Composable
private fun ShowcaseThumb(path: String, onRemove: (() -> Unit)?, onClick: (() -> Unit)? = null) {
    val bitmap = rememberFileBitmap(path, maxSide = 320)
    Box(
        Modifier.size(ThumbSize).clip(RoundedCornerShape(12.dp)).background(PartnerColors.surfaceMuted)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
    ) {
        if (bitmap != null) Image(bitmap, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        if (onRemove != null) {
            Box(
                Modifier.align(Alignment.TopEnd).size(34.dp)
                    .clickable(role = Role.Button, onClickLabel = stringResource(R.string.partner_showcase_card_remove_photo), onClick = onRemove),
            ) {
                Box(Modifier.align(Alignment.Center).size(20.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Close, null, tint = Color.White, modifier = Modifier.size(13.dp))
                }
            }
        }
    }
}

@Composable
private fun AddMoreTile(@StringRes label: Int, onClick: () -> Unit) {
    Column(
        Modifier.size(ThumbSize).clip(RoundedCornerShape(12.dp)).background(PartnerColors.surfaceMuted)
            .clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Outlined.Add, null, tint = PartnerColors.textSecondary, modifier = Modifier.size(26.dp))
        Text(
            stringResource(label), color = PartnerColors.textSecondary,
            fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 1,
        )
    }
}

@Composable
private fun CategoryCard(category: ShowcaseCardCategory, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier.clip(shape)
            .background(if (selected) AppPalette.Accent else Color.Transparent)
            .border(1.dp, if (selected) AppPalette.Accent else PartnerColors.divider, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(16.dp),
    ) {
        Text(category.glyph, color = if (selected) AppPalette.OnAccent else PartnerColors.textPrimary, fontSize = 22.sp)
        Spacer(Modifier.height(12.dp))
        Text(stringResource(category.label), color = if (selected) AppPalette.OnAccent else PartnerColors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(category.hint), color = if (selected) AppPalette.OnAccent else PartnerColors.textSecondary, fontSize = 13.sp)
    }
}


@Composable
internal fun FormTextField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    singleLine: Boolean = true,
    minHeight: Dp = 0.dp,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    isError: Boolean = false,
    footer: String? = null,
    neu: Boolean = false,
) {
    val shape = RoundedCornerShape(12.dp)
    val border = if (isError) MaterialTheme.colorScheme.error else PartnerColors.divider
    Column(
        (if (neu) Modifier.fillMaxWidth().flat(18.dp)
        else Modifier.fillMaxWidth().clip(shape).background(PartnerColors.cardSurface).border(1.dp, border, shape)).padding(16.dp),
    ) {
        Box(Modifier.fillMaxWidth().heightIn(min = minHeight)) {
            if (value.isEmpty()) Text(
                placeholder, fontSize = 16.sp,
                color = if (neu && isError) MaterialTheme.colorScheme.error else PartnerColors.textSecondary,
            )
            BasicTextField(
                value = value, onValueChange = onChange, singleLine = singleLine, keyboardOptions = keyboardOptions,
                textStyle = TextStyle(color = PartnerColors.textPrimary, fontSize = 16.sp, lineHeight = 22.sp),
                cursorBrush = SolidColor(PartnerColors.accent), modifier = Modifier.fillMaxWidth(),
            )
        }
        if (footer != null) {
            Text(footer, color = PartnerColors.textSecondary, fontSize = 13.sp, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        }
    }
}


@Composable
internal fun rememberFileBitmap(path: String?, maxSide: Int): ImageBitmap? =
    produceState<ImageBitmap?>(null, path) {
        value = if (path == null) null else withContext(Dispatchers.IO) { decodeSampled(path, maxSide) }
    }.value

private fun decodeSampled(path: String, maxSide: Int): ImageBitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
    BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
}.getOrNull()
