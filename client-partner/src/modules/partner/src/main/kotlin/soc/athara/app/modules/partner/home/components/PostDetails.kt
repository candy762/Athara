package soc.athara.app.modules.partner.home.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject
import soc.athara.app.modules.partner.R

internal fun JSONObject?.toStringMap(): Map<String, String> =
    if (this == null) emptyMap() else keys().asSequence().associateWith { optString(it) }

private enum class Input { Text, Long, Number, Date, Time, Choice, Multi, Items }

private class Col(val key: String, @StringRes val label: Int, val number: Boolean = false, val required: Boolean = true)

private val roomColumns = listOf(
    Col("name", R.string.pf_col_room), Col("guests", R.string.pf_col_guests, number = true),
    Col("rate", R.string.pf_col_rate, number = true), Col("qty", R.string.pf_col_qty, number = true),
)
private val dishColumns = listOf(Col("name", R.string.pf_col_dish), Col("price", R.string.pf_col_price, number = true))
private val ticketColumns = listOf(
    Col("name", R.string.pf_col_ticket), Col("price", R.string.pf_col_price, number = true),
    Col("qty", R.string.pf_col_available, number = true, required = false),
)
private const val MaxItems = 20

/** Entries are stored as a JSON array inside the flat details map. */
private fun items(value: String?): List<Map<String, String>> = runCatching {
    val array = JSONArray(value.orEmpty())
    List(array.length()) { array.getJSONObject(it).toStringMap() }
}.getOrDefault(emptyList())

private fun encode(rows: List<Map<String, String>>): String = JSONArray(rows.map { JSONObject(it) }).toString()

private fun filled(value: String?) = items(value).filter { row -> row.values.any { it.isNotBlank() } }

private class Field(
    val key: String, @StringRes val label: Int, val input: Input,
    val required: Boolean = false, val more: Boolean = false, val options: List<String> = emptyList(),
    val columns: List<Col> = emptyList(), val only: List<String> = emptyList(),
)

/** Each category has its own fields. Stored values stay a flat string map. */
internal object PostDetails {
    private val forms: Map<String, List<Field>> = mapOf(
        "FOOD_DRINKS" to listOf(
            Field("venue", R.string.pf_food_drinks_venue, Input.Choice, required = true, options = listOf("Restaurant", "Café", "Bar", "Stall or carinderia", "Other")),
            Field("cuisine", R.string.pf_food_drinks_cuisine, Input.Text, required = true),
            Field("priceRange", R.string.pf_food_drinks_pricerange, Input.Text, required = true),
            Field("hours", R.string.pf_food_drinks_hours, Input.Text, required = true),
            Field("service", R.string.pf_food_drinks_service, Input.Multi, required = true, options = listOf("Dine-in", "Takeout", "Delivery")),
            Field("menu", R.string.pf_menu, Input.Items, columns = dishColumns),
            Field("diet", R.string.pf_food_drinks_diet, Input.Multi, more = true, options = listOf("Vegetarian", "Vegan", "Halal"), only = listOf("Restaurant", "Café", "Stall or carinderia", "Other")),
            Field("seats", R.string.pf_food_drinks_seats, Input.Number, more = true, only = listOf("Restaurant", "Café", "Bar", "Other")),
            Field("promo", R.string.pf_food_drinks_promo, Input.Text, more = true),
            Field("endDate", R.string.pf_food_drinks_enddate, Input.Date, more = true),
        ),
        "ACCOMMODATIONS" to listOf(
            Field("stayType", R.string.pf_accommodations_staytype, Input.Choice, required = true, options = listOf("Hotel", "Resort", "Homestay", "Hostel", "Campsite", "Other")),
            Field("rooms", R.string.pf_rooms, Input.Items, required = true, columns = roomColumns),
            Field("checkin", R.string.pf_accommodations_checkin, Input.Time, required = true),
            Field("checkout", R.string.pf_accommodations_checkout, Input.Time, required = true),
            Field("amenities", R.string.pf_accommodations_amenities, Input.Multi, options = listOf("Wi-Fi", "Air conditioning", "Parking", "Pool", "Breakfast", "Hot shower"), only = listOf("Hotel", "Resort", "Homestay", "Hostel", "Other")),
            Field("campAmenities", R.string.pf_accommodations_amenities, Input.Multi, options = listOf("Tent rental", "Campfire", "Restroom", "Shower", "Parking", "Drinking water"), only = listOf("Campsite")),
            Field("rules", R.string.pf_accommodations_rules, Input.Long, more = true, only = listOf("Homestay", "Hostel", "Campsite", "Other")),
            Field("arrival", R.string.pf_accommodations_arrival, Input.Long, more = true),
            Field("cancellation", R.string.pf_accommodations_cancellation, Input.Long, more = true),
            Field("promo", R.string.pf_accommodations_promo, Input.Text, more = true),
            Field("endDate", R.string.pf_accommodations_enddate, Input.Date, more = true),
        ),
        "ACTIVITIES" to listOf(
            Field("activityType", R.string.pf_activities_activitytype, Input.Choice, required = true, options = listOf("Tour", "Water activity", "Outdoor adventure", "Workshop or class", "Wellness", "Other")),
            Field("duration", R.string.pf_activities_duration, Input.Number, required = true),
            Field("price", R.string.pf_activities_price, Input.Number, required = true),
            Field("priceUnit", R.string.pf_activities_priceunit, Input.Choice, required = true, options = listOf("Per person", "Per group")),
            Field("meeting", R.string.pf_activities_meeting, Input.Text, required = true),
            Field("availability", R.string.pf_activities_availability, Input.Choice, required = true, options = listOf("Fixed times", "On request")),
            Field("hours", R.string.pf_activities_hours, Input.Text),
            Field("options", R.string.pf_activities_options, Input.Long),
            Field("seats", R.string.pf_activities_seats, Input.Number, more = true),
            Field("difficulty", R.string.pf_activities_difficulty, Input.Choice, more = true, options = listOf("Easy", "Moderate", "Hard"), only = listOf("Water activity", "Outdoor adventure", "Other")),
            Field("age", R.string.pf_activities_age, Input.Text, more = true, only = listOf("Water activity", "Outdoor adventure", "Wellness", "Other")),
            Field("bring", R.string.pf_activities_bring, Input.Long, more = true, only = listOf("Tour", "Water activity", "Outdoor adventure", "Workshop or class", "Other")),
            Field("weather", R.string.pf_activities_weather, Input.Long, more = true, only = listOf("Tour", "Water activity", "Outdoor adventure", "Other")),
            Field("cancellation", R.string.pf_activities_cancellation, Input.Long, more = true),
            Field("promo", R.string.pf_activities_promo, Input.Text, more = true),
            Field("endDate", R.string.pf_activities_enddate, Input.Date, more = true),
        ),
        "EVENTS" to listOf(
            Field("eventType", R.string.pf_events_eventtype, Input.Choice, required = true, options = listOf("Festival", "Concert or show", "Market or fair", "Sports", "Workshop or talk", "Other")),
            Field("date", R.string.pf_events_date, Input.Date, required = true),
            Field("time", R.string.pf_events_time, Input.Time, required = true),
            Field("dateEnd", R.string.pf_events_dateend, Input.Date, required = true),
            Field("timeEnd", R.string.pf_events_timeend, Input.Time),
            Field("entry", R.string.pf_events_entry, Input.Choice, required = true, options = listOf("Free", "Paid")),
            Field("organizer", R.string.pf_events_organizer, Input.Text, required = true),
            Field("tickets", R.string.pf_tickets, Input.Items, columns = ticketColumns),
            Field("ticketLink", R.string.pf_events_ticketlink, Input.Text, more = true),
            Field("program", R.string.pf_events_program, Input.Long, more = true, only = listOf("Festival", "Concert or show", "Sports", "Workshop or talk", "Other")),
            Field("seats", R.string.pf_events_seats, Input.Number, more = true),
            Field("age", R.string.pf_events_age, Input.Text, more = true, only = listOf("Concert or show", "Sports", "Other")),
            Field("status", R.string.pf_events_status, Input.Choice, more = true, options = listOf("Cancelled", "Moved")),
        ),
        "PLACES" to listOf(
            Field("placeType", R.string.pf_places_placetype, Input.Choice, required = true, options = listOf("Nature spot", "Landmark or heritage", "Park or viewpoint", "Religious site", "Other")),
            Field("access", R.string.pf_places_access, Input.Long, required = true),
            Field("hours", R.string.pf_places_hours, Input.Text, required = true),
            Field("price", R.string.pf_places_price, Input.Number, required = true),
            Field("bestTime", R.string.pf_places_besttime, Input.Text, only = listOf("Nature spot", "Park or viewpoint", "Other")),
            Field("duration", R.string.pf_places_duration, Input.Number, only = listOf("Nature spot", "Landmark or heritage", "Park or viewpoint", "Other")),
            Field("facilities", R.string.pf_places_facilities, Input.Multi, options = listOf("Restroom", "Parking", "Food", "Guide", "Wheelchair access")),
            Field("rules", R.string.pf_places_rules, Input.Long, more = true),
            Field("source", R.string.pf_places_source, Input.Choice, more = true, options = listOf("Official", "Business", "Community")),
        ),
        "LOCAL_PRODUCTS" to listOf(
            Field("productType", R.string.pf_local_products_producttype, Input.Choice, required = true, options = listOf("Packaged food", "Fresh produce", "Handicraft", "Clothing", "Other")),
            Field("price", R.string.pf_local_products_price, Input.Number, required = true),
            Field("unit", R.string.pf_local_products_unit, Input.Text, required = true),
            Field("fulfil", R.string.pf_local_products_fulfil, Input.Multi, required = true, options = listOf("Buy on site", "Pickup", "Delivery")),
            Field("options", R.string.pf_local_products_options, Input.Long),
            Field("stock", R.string.pf_local_products_stock, Input.Choice, options = listOf("In stock", "Made to order")),
            Field("prep", R.string.pf_local_products_prep, Input.Text, more = true),
            Field("shelf", R.string.pf_local_products_shelf, Input.Text, more = true, only = listOf("Packaged food", "Fresh produce", "Other")),
            Field("packing", R.string.pf_local_products_packing, Input.Long, more = true, only = listOf("Packaged food", "Fresh produce", "Handicraft", "Other")),
            Field("coverage", R.string.pf_local_products_coverage, Input.Text, more = true),
            Field("promo", R.string.pf_local_products_promo, Input.Text, more = true),
            Field("endDate", R.string.pf_local_products_enddate, Input.Date, more = true),
        ),
        "LOCAL_SERVICES" to listOf(
            Field("serviceType", R.string.pf_local_services_servicetype, Input.Choice, required = true, options = listOf("Guide", "Photography", "Rental", "Repair", "Wellness or beauty", "Other")),
            Field("mode", R.string.pf_local_services_mode, Input.Multi, required = true, options = listOf("At my location", "Goes to customer")),
            Field("coverage", R.string.pf_local_services_coverage, Input.Text, required = true),
            Field("price", R.string.pf_local_services_price, Input.Number, required = true),
            Field("rateUnit", R.string.pf_local_services_rateunit, Input.Choice, required = true, options = listOf("Per job", "Per hour", "Per day")),
            Field("availability", R.string.pf_local_services_availability, Input.Text, required = true),
            Field("options", R.string.pf_local_services_options, Input.Long),
            Field("lead", R.string.pf_local_services_lead, Input.Text, more = true),
            Field("response", R.string.pf_local_services_response, Input.Text, more = true),
            Field("languages", R.string.pf_local_services_languages, Input.Text, more = true, only = listOf("Guide", "Photography", "Other")),
            Field("permit", R.string.pf_local_services_permit, Input.Text, more = true, only = listOf("Guide", "Rental", "Repair", "Wellness or beauty", "Other")),
            Field("promo", R.string.pf_local_services_promo, Input.Text, more = true),
            Field("endDate", R.string.pf_local_services_enddate, Input.Date, more = true),
        ),
    )

    private val bookable = setOf("FOOD_DRINKS", "ACCOMMODATIONS", "ACTIVITIES", "EVENTS")

    /** Maps the business types of older posts onto the traveler app's categories. */
    fun category(saved: String?): String? = when (saved) {
        "restaurant", "cafe", "bar" -> "FOOD_DRINKS"
        "hotel" -> "ACCOMMODATIONS"
        "tour" -> "ACTIVITIES"
        "NATURE", "ATTRACTIONS", "HIDDEN_GEMS", "LOCAL_CULTURE" -> "PLACES"
        else -> saved
    }

    /** Carries the values of older posts over to the block fields. */
    fun upgrade(old: Map<String, String>): Map<String, String> {
        val v = old.toMutableMap()
        old["eventDate"]?.let { v["date"] = it }
        old["eventTime"]?.let { v["time"] = it }
        (old["room"] ?: old["item"])?.let { v["options"] = it }
        if (old["v"] == null) old["price"]?.let { v.putIfAbsent("nightly", it); v.putIfAbsent("priceRange", it) }
        val lines = old["options"].orEmpty().lines().filter { it.isNotBlank() }
        val rate = old["nightly"] ?: old["price"]
        if ("rooms" !in old && (lines.isNotEmpty() || rate != null)) {
            v["rooms"] = encode(lines.ifEmpty { listOf("") }.map { mapOf("name" to it, "rate" to rate.orEmpty()) })
        }
        if (lines.isNotEmpty()) listOf("menu", "tickets").forEach { key -> v.putIfAbsent(key, encode(lines.map { mapOf("name" to it) })) }
        return v
    }

    private fun only(values: Map<String, String>, key: String, option: String) = values[key] == option

    /** Which location layouts make sense for a category. */
    fun locationKinds(type: String?): List<String> = when (type) {
        "ACTIVITIES", "EVENTS", "PLACES" -> listOf("one", "route")
        else -> listOf("one", "branches")
    }

    /** A pin is required unless the traveler never has to go there. */
    fun pinRequired(type: String?, values: Map<String, String>): Boolean = when {
        type == null -> false
        type == "EVENTS" && values["online"] == "1" -> false
        type == "LOCAL_PRODUCTS" && only(values, "fulfil", "Delivery") -> false
        type == "LOCAL_SERVICES" && only(values, "mode", "Goes to customer") -> false
        else -> true
    }

    private val typeKeys = listOf("venue", "stayType", "activityType", "eventType", "placeType", "productType", "serviceType")

    /** The category's fields, minus those the partner's own answers make irrelevant. */
    private fun fields(type: String?, values: Map<String, String>): List<Field> = forms[type].orEmpty().filter { f ->
        // The type comes first; nothing else shows until it is picked.
        val kind = typeKeys.firstNotNullOfOrNull { key -> values[key]?.takeIf { v -> forms[type].orEmpty().any { it.key == key && v in it.options } } }
        if (f.key !in typeKeys && (kind == null || (f.only.isNotEmpty() && kind !in f.only))) false
        else when (f.key) {
            "endDate" -> !values["promo"].isNullOrBlank()
            "prep" -> values["stock"] == "Made to order"
            "tickets", "ticketLink" -> values["entry"] == "Paid"
            "hours" -> type != "ACTIVITIES" || values["availability"] == "Fixed times"
            "coverage" -> when (type) {
                "LOCAL_SERVICES" -> "Goes to customer" in values["mode"].orEmpty()
                "LOCAL_PRODUCTS" -> "Delivery" in values["fulfil"].orEmpty()
                else -> true
            }
            else -> true
        }
    }

    /** Keys of fields that block publishing: empty required ones, half-filled entries, bad event dates. */
    fun missing(type: String?, values: Map<String, String>): List<String> = fields(type, values).filter { f ->
        if (f.input == Input.Items) {
            val rows = filled(values[f.key])
            val needed = f.required || (f.key == "tickets" && values["entry"] == "Paid")
            (needed && rows.isEmpty()) || rows.any { row -> f.columns.any { it.required && row[it.key].isNullOrBlank() } }
        } else {
            val start = values["date"].orEmpty()
            val end = values[f.key].orEmpty()
            // ISO dates compare correctly as text.
            (f.required && end.isBlank()) || (f.key in typeKeys && end !in f.options) || (f.key == "dateEnd" && start.isNotEmpty() && end.isNotEmpty() && end < start)
        }
    }.map { it.key }

    /** Only this category's values are saved. */
    fun clean(type: String?, values: Map<String, String>): Map<String, String> {
        val keys = fields(type, values).map { it.key }.toSet()
        val kept = values.filter { (k, v) -> k in keys && v.isNotBlank() }.toMutableMap()
        if (type == "EVENTS" && values["online"] == "1") kept["online"] = "1"
        if (type == "PLACES" && values["area"] == "1") kept["area"] = "1"
        values["locationType"]?.takeIf { it in locationKinds(type) }?.let { kept["locationType"] = it }
        if (type in bookable && values["bookable"] == "1") kept["bookable"] = "1"
        forms[type].orEmpty().filter { it.input == Input.Items }.forEach { f ->
            val rows = filled(kept[f.key])
            if (rows.isEmpty() || (f.key == "tickets" && values["entry"] == "Free")) kept.remove(f.key) else kept[f.key] = encode(rows)
        }
        // Lowest room rate, kept for budget search.
        if (type == "ACCOMMODATIONS") {
            filled(kept["rooms"]).mapNotNull { it["rate"]?.toDoubleOrNull() }.minOrNull()?.let { kept["nightly"] = it.toString() }
        }
        kept["v"] = "2"
        return kept
    }

    @Composable
    fun Blocks(type: String?, values: Map<String, String>, onChange: (String, String) -> Unit) {
        val fields = fields(type, values)
        if (type !in forms) {
            Text(stringResource(R.string.pf_pick), color = PartnerColors.textSecondary, fontSize = 14.sp)
            return
        }
        var more by remember(type) { mutableStateOf(false) }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            fields.filter { more || !it.more || !values[it.key].isNullOrBlank() }.forEach { f ->
                DetailField(f, values[f.key].orEmpty()) { onChange(f.key, it) }
            }
            if (fields.any { it.more }) TextButton(onClick = { more = !more }) {
                Text(stringResource(if (more) R.string.pf_less else R.string.pf_more), color = formAccent())
            }
            if (type in bookable) {
                val on = values["bookable"] == "1"
                Row(
                    Modifier.fillMaxWidth().toggleable(on, role = Role.Switch) { onChange("bookable", if (it) "1" else "") },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.partner_booking_accept), color = PartnerColors.textPrimary, fontSize = 15.sp)
                        Text(stringResource(R.string.partner_booking_approve_hint), color = PartnerColors.textSecondary, fontSize = 13.sp)
                    }
                    Switch(checked = on, onCheckedChange = null)
                }
            }
        }
    }

    /** Label and value lines for the preview. */
    @Composable
    fun Summary(type: String?, values: Map<String, String>): List<Pair<String, String>> {
        val v = upgrade(values)
        return fields(category(type), v).mapNotNull { f ->
            val text = if (f.input == Input.Items) {
                val labels = f.columns.associate { it.key to stringResource(it.label) }
                filled(v[f.key]).joinToString("\n") { row ->
                    f.columns.mapNotNull { c ->
                        row[c.key]?.takeIf { it.isNotBlank() }?.let { if (c.key == "name") it else "${labels[c.key]}: $it" }
                    }.joinToString(", ")
                }
            } else v[f.key].orEmpty()
            if (text.isBlank()) null else stringResource(f.label) to text
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailField(field: Field, value: String, onChange: (String) -> Unit) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(8.dp)
    val picks = field.input == Input.Date || field.input == Input.Time
    fun pick() {
        val now = Calendar.getInstance()
        if (field.input == Input.Date) {
            DatePickerDialog(
                context,
                { _, y, m, d -> onChange(String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)) },
                now[Calendar.YEAR], now[Calendar.MONTH], now[Calendar.DAY_OF_MONTH],
            ).show()
        } else {
            TimePickerDialog(context, { _, h, m -> onChange(String.format(Locale.US, "%02d:%02d", h, m)) }, 9, 0, false).show()
        }
    }
    val label = stringResource(field.label)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            if (field.required) stringResource(R.string.pf_required, label) else label,
            color = PartnerColors.textSecondary, fontSize = 13.sp,
        )
        val box = Modifier.fillMaxWidth().heightIn(min = 48.dp).flat(8.dp).clip(shape)
        if (picks) {
            Column(box.clickable { pick() }.padding(12.dp)) {
                Text(
                    value.ifBlank { stringResource(R.string.partner_field_choose) },
                    color = if (value.isBlank()) PartnerColors.textSecondary else PartnerColors.textPrimary, fontSize = 15.sp,
                )
            }
        } else if (field.input == Input.Items) {
            ItemRows(field.columns, value, onChange)
        } else if (field.input == Input.Choice || field.input == Input.Multi) {
            val chosen = value.split(", ").filter { it.isNotEmpty() }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                field.options.forEach { option ->
                    val selected = option in chosen
                    FilterChip(
                        selected = selected,
                        onClick = {
                            onChange(
                                if (field.input == Input.Choice) { if (selected) "" else option }
                                else field.options.filter { if (it == option) !selected else it in chosen }.joinToString(", "),
                            )
                        },
                        label = { Text(option) },
                    )
                }
            }
        } else {
            val number = field.input == Input.Number
            val long = field.input == Input.Long
            BasicTextField(
                value,
                { new ->
                    if (!number) onChange(new.take(if (long) 600 else 120))
                    else if (new.length <= 9 && new.count { it == '.' } <= 1 && new.all { it.isDigit() || it == '.' }) onChange(new)
                },
                singleLine = !long, minLines = if (long) 3 else 1,
                textStyle = TextStyle(color = PartnerColors.textPrimary, fontSize = 15.sp),
                cursorBrush = SolidColor(formAccent()),
                keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Decimal else KeyboardType.Text),
                modifier = box,
                decorationBox = { inner -> Column(Modifier.padding(12.dp)) { inner() } },
            )
        }
    }
}

@Composable
private fun ItemRows(columns: List<Col>, value: String, onChange: (String) -> Unit) {
    val rows = items(value)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEachIndexed { i, row ->
            Column(Modifier.fillMaxWidth().flat(8.dp).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                columns.forEach { c ->
                    Text(stringResource(c.label), color = PartnerColors.textSecondary, fontSize = 13.sp)
                    BasicTextField(
                        row[c.key].orEmpty(),
                        { new ->
                            val ok = !c.number || (new.length <= 9 && new.count { it == '.' } <= 1 && new.all { it.isDigit() || it == '.' })
                            if (ok) onChange(encode(rows.mapIndexed { n, r -> if (n == i) r + (c.key to new.take(80)) else r }))
                        },
                        singleLine = true,
                        textStyle = TextStyle(color = PartnerColors.textPrimary, fontSize = 15.sp),
                        cursorBrush = SolidColor(formAccent()),
                        keyboardOptions = KeyboardOptions(keyboardType = if (c.number) KeyboardType.Decimal else KeyboardType.Text),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp),
                    )
                }
                TextButton(onClick = { onChange(encode(rows.filterIndexed { n, _ -> n != i })) }) {
                    Text(stringResource(R.string.partner_block_remove), color = PartnerColors.textSecondary)
                }
            }
        }
        if (rows.size < MaxItems) TextButton(onClick = { onChange(encode(rows + emptyMap<String, String>())) }) {
            Text(stringResource(R.string.pf_add_entry), color = formAccent())
        }
    }
}
