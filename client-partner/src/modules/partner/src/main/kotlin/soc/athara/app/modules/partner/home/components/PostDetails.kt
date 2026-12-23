package soc.athara.app.modules.partner.home.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import soc.athara.app.modules.partner.R
import java.util.Calendar
import java.util.Locale

internal fun JSONObject?.toStringMap(): Map<String, String> =
    if (this == null) emptyMap() else keys().asSequence().associateWith { optString(it) }

private enum class Input { Text, Number, Date, Time }

private class Field(val key: String, @StringRes val label: Int, val input: Input = Input.Text)

/** Which fields a post has, from its business type and post type. Booking terms are recorded, not yet bookable. */
internal object PostDetails {
    const val KIND = "kind"
    const val RESERVE = "reserve"
    val KINDS = listOf("update" to R.string.partner_kind_update, "offer" to R.string.partner_kind_offer, "event" to R.string.partner_kind_event)

    /** Cafés and bars add reservations only if they want them. */
    fun canAddReservations(type: String?) = type == "cafe" || type == "bar"

    private val price = Field("price", R.string.partner_field_price, Input.Number)
    private val cancellation = Field("cancellation", R.string.partner_field_cancellation)
    private val tables = listOf(Field("seats", R.string.partner_field_tables, Input.Number), cancellation)

    /** Rows of fields, in the order shown. */
    private fun rows(type: String?, values: Map<String, String>): List<List<Field>> {
        val rows = ArrayList<List<Field>>()
        when (type) {
            "cafe" -> rows.add(listOf(Field("item", R.string.partner_field_item), price))
            "restaurant" -> rows.add(listOf(Field("item", R.string.partner_field_dish), price))
            "bar" -> {
                rows.add(listOf(Field("item", R.string.partner_field_drink), price))
                rows.add(listOf(Field("hours", R.string.partner_field_hours)))
            }
            "hotel" -> {
                rows.add(listOf(Field("room", R.string.partner_field_room)))
                rows.add(listOf(Field("price", R.string.partner_field_price_night, Input.Number), Field("rooms", R.string.partner_field_rooms, Input.Number)))
                rows.add(listOf(Field("guests", R.string.partner_field_guests, Input.Number), Field("checkin", R.string.partner_field_checkin, Input.Time)))
                rows.add(listOf(cancellation))
            }
            "tour" -> {
                rows.add(listOf(Field("date", R.string.partner_field_date, Input.Date), Field("time", R.string.partner_field_start, Input.Time)))
                rows.add(listOf(Field("price", R.string.partner_field_price_person, Input.Number), Field("seats", R.string.partner_field_seats, Input.Number)))
                rows.add(listOf(Field("duration", R.string.partner_field_duration), Field("meeting", R.string.partner_field_meeting)))
                rows.add(listOf(cancellation))
            }
        }
        if (type == "restaurant" || (canAddReservations(type) && values[RESERVE] == "1")) rows.add(tables)
        when (values[KIND]) {
            "offer" -> rows.add(listOf(Field("endDate", R.string.partner_field_offer_end, Input.Date)))
            "event" -> {
                rows.add(listOf(Field("eventDate", R.string.partner_field_date, Input.Date), Field("eventTime", R.string.partner_field_start, Input.Time)))
                rows.add(listOf(Field("cover", R.string.partner_field_cover, Input.Number)))
            }
        }
        return rows
    }

    /** Only what applies to this type, so switching type leaves nothing stray on the post. */
    fun clean(type: String?, values: Map<String, String>): Map<String, String> {
        val keys = rows(type, values).flatten().map { it.key }.toMutableSet()
        keys.add(KIND)
        if (canAddReservations(type)) keys.add(RESERVE)
        return values.filter { (k, v) -> k in keys && v.isNotBlank() }
    }

    @Composable
    fun Fields(type: String?, values: Map<String, String>, onChange: (String, String) -> Unit) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rows(type, values).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { f -> DetailField(f, values[f.key].orEmpty()) { onChange(f.key, it) } }
                }
            }
            if (canAddReservations(type)) {
                val on = values[RESERVE] == "1"
                TextButton(onClick = { onChange(RESERVE, if (on) "" else "1") }) {
                    Text(
                        stringResource(if (on) R.string.partner_reserve_remove else R.string.partner_reserve_add),
                        color = formAccent(), fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }

    /** Label and value lines for the preview. */
    @Composable
    fun Summary(type: String?, values: Map<String, String>): List<Pair<String, String>> =
        rows(type, values).flatten().mapNotNull { f ->
            values[f.key]?.takeIf { it.isNotBlank() }?.let { stringResource(f.label) to it }
        }
}

@Composable
private fun RowScope.DetailField(field: Field, value: String, onChange: (String) -> Unit) {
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
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(field.label), color = PartnerColors.textSecondary, fontSize = 13.sp)
        val box = Modifier.fillMaxWidth().heightIn(min = 48.dp).flat(8.dp).clip(shape)
        if (picks) {
            Column(box.clickable { pick() }.padding(12.dp)) {
                Text(
                    value.ifBlank { stringResource(R.string.partner_field_choose) },
                    color = if (value.isBlank()) PartnerColors.textSecondary else PartnerColors.textPrimary, fontSize = 15.sp,
                )
            }
        } else {
            BasicTextField(
                value,
                { new -> onChange(if (field.input == Input.Number) new.filter { it.isDigit() || it == '.' }.take(9) else new.take(80)) },
                singleLine = true,
                textStyle = TextStyle(color = PartnerColors.textPrimary, fontSize = 15.sp),
                cursorBrush = SolidColor(formAccent()),
                keyboardOptions = KeyboardOptions(keyboardType = if (field.input == Input.Number) KeyboardType.Decimal else KeyboardType.Text),
                modifier = box,
                decorationBox = { inner -> Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.Start) { inner() } },
            )
        }
    }
}
