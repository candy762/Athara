package soc.athara.app.modules.partner.home.components

import androidx.annotation.StringRes
import soc.athara.app.modules.partner.R

internal enum class Input { Text, LongText, Number, Date, Time, Tags, Choice, MultiChoice }

internal class Choice(val key: String, @StringRes val label: Int)

internal class Field(val key: String, @StringRes val label: Int, val input: Input = Input.Text, val choices: List<Choice> = emptyList())

private val PriceRanges = listOf(
    Choice("low", R.string.partner_choice_price_low), Choice("mid", R.string.partner_choice_price_mid), Choice("high", R.string.partner_choice_price_high),
)
private val Reservations = listOf(
    Choice("none", R.string.partner_choice_res_none), Choice("recommended", R.string.partner_choice_res_recommended),
    Choice("required", R.string.partner_choice_res_required),
)
private val Difficulties = listOf(
    Choice("easy", R.string.partner_choice_easy), Choice("moderate", R.string.partner_choice_moderate), Choice("hard", R.string.partner_choice_hard),
)
private val Fulfilments = listOf(
    Choice("pickup", R.string.partner_choice_pickup), Choice("delivery", R.string.partner_choice_delivery), Choice("both", R.string.partner_choice_both),
)
private val Days = listOf(
    Choice("mon", R.string.partner_day_mon), Choice("tue", R.string.partner_day_tue), Choice("wed", R.string.partner_day_wed),
    Choice("thu", R.string.partner_day_thu), Choice("fri", R.string.partner_day_fri), Choice("sat", R.string.partner_day_sat),
    Choice("sun", R.string.partner_day_sun),
)

/** A field that two sections share (duration) is one instance, shown and saved once. */
private val Duration = Field("duration", R.string.partner_field_duration)
private val Availability = Field("availability", R.string.partner_field_availability)

internal enum class Section(val key: String, @StringRes val label: Int, val fields: List<Field>) {
    Visitor("visitor", R.string.partner_block_visitor, listOf(
        Field("bestTime", R.string.partner_field_best_time),
        Field("gettingThere", R.string.partner_field_getting_there, Input.LongText), Field("goodToKnow", R.string.partner_field_good_to_know, Input.LongText),
    )),
    Menu("menu", R.string.partner_block_menu, listOf(
        Field("specialties", R.string.partner_field_specialties, Input.Tags), Field("dietary", R.string.partner_field_dietary, Input.Tags), Field("reservations", R.string.partner_field_reservations, Input.Choice, Reservations),
    )),
    Rooms("rooms", R.string.partner_block_rooms, listOf(
        Field("roomTypes", R.string.partner_field_room_types, Input.Tags),
        Field("checkIn", R.string.partner_field_checkin, Input.Time), Field("checkOut", R.string.partner_field_checkout, Input.Time),
        Field("maxGuests", R.string.partner_field_max_guests, Input.Number), Field("amenities", R.string.partner_field_amenities, Input.Tags),
    )),
    Experience("experience", R.string.partner_block_experience, listOf(
        Duration,
        Field("difficulty", R.string.partner_field_difficulty, Input.Choice, Difficulties),
        Field("inclusions", R.string.partner_field_inclusions, Input.Tags), Field("bring", R.string.partner_field_bring, Input.Tags),
    )),
    Event("event", R.string.partner_block_event, listOf(
        Field("organizer", R.string.partner_field_organizer),
        Field("capacity", R.string.partner_field_capacity, Input.Number),
    )),
    Product("product", R.string.partner_block_product, listOf(
        Field("items", R.string.partner_field_items, Input.Tags),
        Availability, Field("fulfilment", R.string.partner_field_fulfilment, Input.Choice, Fulfilments),
    )),
    Service("service", R.string.partner_block_service, listOf(
        Field("services", R.string.partner_field_services, Input.Tags),
        Availability, Field("serviceArea", R.string.partner_field_service_area),
    )),
    Hours("hours", R.string.partner_block_hours, listOf(
        Field("openDays", R.string.partner_field_open_days, Input.MultiChoice, Days),
        Field("openTime", R.string.partner_field_open_time, Input.Time), Field("closeTime", R.string.partner_field_close_time, Input.Time),
        // Free text: also where the "Opening hours" of older posts lands.
        Field("hours", R.string.partner_field_hours),
    )),
    Schedule("schedule", R.string.partner_block_schedule, listOf(
        Field("date", R.string.partner_field_date, Input.Date), Field("time", R.string.partner_field_start, Input.Time), Duration,
    )),
    Booking("booking", R.string.partner_section_booking, listOf(
        Field("seats", R.string.partner_field_seats, Input.Number), Field("cancellation", R.string.partner_field_cancellation),
    )),
    Promo("promo", R.string.partner_block_promo, listOf(
        Field("promo", R.string.partner_field_promo), Field("endDate", R.string.partner_field_offer_end, Input.Date),
    )),
}

/**
 * One source of price per category. Food, stays, products and services are priced item by item on the post's Showcase
 * cards; places, activities and events have one admission price on the post. Price values that no longer belong to the
 * category (older posts, or a changed category) are kept until the partner removes them.
 */
internal object Pricing {
    /** Stored in place of an amount when admission costs nothing. */
    const val FREE = "free"

    val fields: List<Field> = listOf(
        Field("entranceFee", R.string.partner_field_entrance_fee, Input.Number),
        Field("pricePerPerson", R.string.partner_field_price_person, Input.Number),
        Field("entryFee", R.string.partner_field_entry_fee, Input.Number),
        Field("price", R.string.partner_field_price, Input.Number),
        Field("rate", R.string.partner_field_rate, Input.Number),
        Field("nightlyRate", R.string.partner_field_price_night, Input.Number),
        Field("priceRange", R.string.partner_field_price_range, Input.Choice, PriceRanges),
    )

    fun itemized(type: String?): Boolean =
        type == "FOOD_DRINKS" || type == "ACCOMMODATIONS" || type == "LOCAL_PRODUCTS" || type == "LOCAL_SERVICES"

    fun admission(type: String?): Field? {
        val key = when (type) {
            "PLACES" -> "entranceFee"
            "ACTIVITIES" -> "pricePerPerson"
            "EVENTS" -> "entryFee"
            else -> null
        }
        return fields.firstOrNull { it.key == key }
    }

    /** Filled-in price values that are not this category's admission price. */
    fun earlier(type: String?, values: Map<String, String>): List<Field> =
        fields.filter { it.key != admission(type)?.key && !values[it.key].isNullOrBlank() }

    fun amount(value: Double): String =
        if (value % 1.0 == 0.0) "₱" + value.toLong() else "₱" + String.format(java.util.Locale.US, "%.2f", value)
}

/** The category decides which sections start on; the partner can remove them or add any other. */
internal object PostDetails {
    const val ADDED = "added"
    const val REMOVED = "removed"
    private const val VERSION = "v"

    const val MaxCustom = 5
    const val CustomLabelLimit = 30
    const val CustomValueLimit = 200
    const val TextLimit = 80
    const val LongTextLimit = 300
    const val MaxTags = 10
    const val TagLimit = 40

    fun customLabel(i: Int) = "custom$i.label"
    fun customValue(i: Int) = "custom$i.value"
    fun customCount(values: Map<String, String>) = (0 until MaxCustom).takeWhile { customLabel(it) in values }.size

    /** Text typed in a tag field that has not been turned into a tag yet. */
    fun pending(key: String) = "$key.pending"

    fun tags(value: String?): List<String> = value.orEmpty().split('\n').map { it.trim() }.filter { it.isNotEmpty() }
    fun addTag(value: String?, tag: String): String {
        val all = tags(value)
        val new = tag.trim().take(TagLimit)
        return (if (new.isEmpty() || new in all || all.size >= MaxTags) all else all + new).joinToString("\n")
    }

    /** Maps the business types of older posts onto the traveler app's categories. */
    fun category(saved: String?): String? = when (saved) {
        "restaurant", "cafe", "bar" -> "FOOD_DRINKS"
        "hotel" -> "ACCOMMODATIONS"
        "tour" -> "ACTIVITIES"
        "NATURE", "ATTRACTIONS", "HIDDEN_GEMS", "LOCAL_CULTURE" -> "PLACES"
        else -> saved
    }

    fun defaults(type: String?): List<Section> = when (type) {
        "PLACES" -> listOf(Section.Visitor, Section.Hours)
        "FOOD_DRINKS" -> listOf(Section.Menu, Section.Hours)
        "ACCOMMODATIONS" -> listOf(Section.Rooms)
        "ACTIVITIES" -> listOf(Section.Experience, Section.Schedule)
        "EVENTS" -> listOf(Section.Event, Section.Schedule)
        "LOCAL_PRODUCTS" -> listOf(Section.Product)
        "LOCAL_SERVICES" -> listOf(Section.Service, Section.Hours)
        else -> emptyList()
    }

    private fun list(values: Map<String, String>, key: String) = values[key].orEmpty().split(',').filter { it.isNotEmpty() }

    /** The category's own sections first, then add-ons in the order they were added. */
    fun active(type: String?, values: Map<String, String>): List<Section> {
        val removed = list(values, REMOVED)
        val own = defaults(type).filter { it.key !in removed }
        val added = list(values, ADDED).mapNotNull { key -> Section.entries.firstOrNull { it.key == key } }
        return (own + added).distinct()
    }

    /** Each active section with the fields not already shown by an earlier one. */
    fun layout(type: String?, values: Map<String, String>): List<Pair<Section, List<Field>>> {
        val seen = mutableSetOf<String>()
        return active(type, values).map { s -> s to s.fields.filter { seen.add(it.key) } }
    }

    fun add(type: String?, values: MutableMap<String, String>, section: Section) {
        values[REMOVED] = (list(values, REMOVED) - section.key).joinToString(",")
        if (section !in defaults(type)) values[ADDED] = (list(values, ADDED) + section.key).distinct().joinToString(",")
    }

    fun remove(values: MutableMap<String, String>, section: Section) {
        values[ADDED] = (list(values, ADDED) - section.key).joinToString(",")
        values[REMOVED] = (list(values, REMOVED) + section.key).distinct().joinToString(",")
    }

    fun addCustom(values: MutableMap<String, String>) {
        val n = customCount(values)
        if (n < MaxCustom) {
            values[customLabel(n)] = ""
            values[customValue(n)] = ""
        }
    }

    fun removeCustom(values: MutableMap<String, String>, index: Int) {
        val n = customCount(values)
        for (i in index until n - 1) {
            values[customLabel(i)] = values[customLabel(i + 1)].orEmpty()
            values[customValue(i)] = values[customValue(i + 1)].orEmpty()
        }
        values.remove(customLabel(n - 1))
        values.remove(customValue(n - 1))
    }

    /**
     * Carries an older post's values over to the current fields. [otherPrice] and [otherOptions] label the custom
     * fields used when the category has no field of its own for an old value.
     */
    fun upgrade(type: String?, old: Map<String, String>, otherPrice: String, otherOptions: String): Map<String, String> {
        if (old[VERSION] == "2" || old.isEmpty()) return old
        val v = old.toMutableMap()
        old["eventDate"]?.let { v["date"] = it }
        old["eventTime"]?.let { v["time"] = it }
        fun custom(label: String, value: String) {
            val n = customCount(v)
            addCustom(v)
            v[customLabel(n)] = label
            v[customValue(n)] = value
        }
        val price = v.remove("price")?.takeIf { it.isNotBlank() }
        if (price != null) {
            val key = when (type) {
                "PLACES" -> "entranceFee"
                "ACCOMMODATIONS" -> "nightlyRate"
                "ACTIVITIES" -> "pricePerPerson"
                "EVENTS" -> "entryFee"
                "LOCAL_PRODUCTS" -> "price"
                "LOCAL_SERVICES" -> "rate"
                else -> null
            }
            if (key != null) v[key] = price else custom(otherPrice, price)
        }
        val options = (old["options"] ?: old["room"] ?: old["item"])?.takeIf { it.isNotBlank() }
        v.remove("options")
        if (options != null) {
            val key = when (type) {
                "ACCOMMODATIONS" -> "roomTypes"
                "FOOD_DRINKS" -> "specialties"
                "LOCAL_PRODUCTS" -> "items"
                else -> null
            }
            // Kept whole: splitting old free text on commas could cut a package description apart.
            if (key != null) v[key] = options else custom(otherOptions, options)
        }
        // Sections that hold old values stay visible.
        val booking = old["bookable"] == "1" || old["reserve"] == "1"
        Section.entries.forEach { s ->
            val shown = active(type, v).flatMap { it.fields }.map { it.key }.toSet()
            val holds = s.fields.any { it.key !in shown && !v[it.key].isNullOrBlank() }
            if (holds || (s == Section.Booking && booking)) add(type, v, s)
        }
        v.remove("blocks")
        v[VERSION] = "2"
        return v
    }

    /** A pin is required when a traveler has to go there. */
    fun pinRequired(type: String?, values: Map<String, String>): Boolean = when {
        type == "EVENTS" && values["online"] == "1" -> false
        else -> type != null
    }

    /** Only what is visible and filled in. */
    fun clean(type: String?, values: Map<String, String>): Map<String, String> {
        val on = active(type, values)
        val kept = linkedMapOf<String, String>()
        on.flatMap { it.fields }.forEach { f ->
            val value = if (f.input == Input.Tags) addTag(values[f.key], values[pending(f.key)].orEmpty()) else values[f.key].orEmpty().trim()
            if (value.isNotBlank()) kept[f.key] = value
        }
        Pricing.fields.forEach { f ->
            val value = values[f.key].orEmpty().trim()
            if (value.isNotBlank()) kept[f.key] = value
        }
        var n = 0
        for (i in 0 until customCount(values)) {
            val label = values[customLabel(i)].orEmpty().trim()
            val value = values[customValue(i)].orEmpty().trim()
            if (label.isEmpty() || value.isEmpty()) continue
            kept[customLabel(n)] = label
            kept[customValue(n)] = value
            n++
        }
        if (type == "EVENTS" && values["online"] == "1") kept["online"] = "1"
        if (type == "PLACES" && values["area"] == "1") kept["area"] = "1"
        values["locationType"]?.let { kept["locationType"] = it }
        listOf(ADDED, REMOVED).forEach { k -> values[k]?.takeIf { it.isNotEmpty() }?.let { kept[k] = it } }
        if (Section.Booking in on) kept["bookable"] = "1"
        kept[VERSION] = "2"
        return kept
    }
}
