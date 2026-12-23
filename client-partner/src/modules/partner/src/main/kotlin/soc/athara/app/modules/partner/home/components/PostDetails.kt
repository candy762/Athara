package soc.athara.app.modules.partner.home.components

import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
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

private enum class Block(val key: String, @StringRes val label: Int, val fields: List<Field>) {
    Price("price", R.string.partner_block_price, listOf(Field("price", R.string.partner_field_price, Input.Number))),
    Options("options", R.string.partner_block_options, listOf(Field("options", R.string.partner_field_options))),
    Schedule("schedule", R.string.partner_block_schedule, listOf(
        Field("date", R.string.partner_field_date, Input.Date), Field("time", R.string.partner_field_start, Input.Time),
        Field("hours", R.string.partner_field_hours),
    )),
    Booking("booking", R.string.partner_section_booking, listOf(
        Field("seats", R.string.partner_field_seats, Input.Number), Field("cancellation", R.string.partner_field_cancellation),
    )),
    Promo("promo", R.string.partner_block_promo, listOf(
        Field("promo", R.string.partner_field_promo), Field("endDate", R.string.partner_field_offer_end, Input.Date),
    )),
}

/** A post is a short core plus blocks. The category only decides which blocks start switched on. */
internal object PostDetails {
    private const val BLOCKS = "blocks"

    /** Maps the business types of older posts onto the traveler app's categories. */
    fun category(saved: String?): String? = when (saved) {
        "restaurant", "cafe", "bar" -> "FOOD_DRINKS"
        "hotel" -> "ACCOMMODATIONS"
        "tour" -> "ACTIVITIES"
        else -> saved
    }

    /** Carries the values of older posts over to the block fields. */
    fun upgrade(old: Map<String, String>): Map<String, String> {
        val v = old.toMutableMap()
        old["eventDate"]?.let { v["date"] = it }
        old["eventTime"]?.let { v["time"] = it }
        (old["room"] ?: old["item"])?.let { v["options"] = it }
        return v
    }

    private fun defaults(type: String?) = when (type) {
        "ATTRACTIONS" -> listOf(Block.Price, Block.Schedule)
        "FOOD_DRINKS" -> listOf(Block.Price)
        "ACTIVITIES" -> listOf(Block.Price, Block.Schedule, Block.Booking)
        "ACCOMMODATIONS" -> listOf(Block.Price, Block.Options, Block.Booking)
        "EVENTS" -> listOf(Block.Schedule, Block.Price)
        else -> emptyList()
    }

    private fun active(type: String?, values: Map<String, String>): List<Block> {
        val chosen = values[BLOCKS]
        if (chosen != null) return Block.entries.filter { it.key in chosen.split(',') }
        val filled = Block.entries.filter { b ->
            b.fields.any { !values[it.key].isNullOrBlank() } ||
                (b == Block.Booking && (values["bookable"] == "1" || values["reserve"] == "1"))
        }
        return Block.entries.filter { it in defaults(type) || it in filled }
    }

    /** A pin is required when a traveler has to go there. */
    fun pinRequired(type: String?, values: Map<String, String>): Boolean = when {
        type == "EVENTS" && values["online"] == "1" -> false
        Block.Booking in active(type, values) -> true
        else -> type != null && type != "LOCAL_CULTURE"
    }

    /** Only the values of the blocks that are on. */
    fun clean(type: String?, values: Map<String, String>): Map<String, String> {
        val on = active(type, values)
        val keys = on.flatMap { it.fields }.map { it.key }.toSet()
        val kept = values.filter { (k, v) -> k in keys && v.isNotBlank() }.toMutableMap()
        if (type == "EVENTS" && values["online"] == "1") kept["online"] = "1"
        if ((type == "NATURE" || type == "HIDDEN_GEMS") && values["area"] == "1") kept["area"] = "1"
        values["locationType"]?.let { kept["locationType"] = it }
        kept[BLOCKS] = on.joinToString(",") { it.key }
        if (Block.Booking in on) kept["bookable"] = "1"
        return kept
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    fun Blocks(type: String?, values: Map<String, String>, onChange: (String, String) -> Unit) {
        val on = active(type, values)
        fun set(blocks: List<Block>) = onChange(BLOCKS, blocks.joinToString(",") { it.key })
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            on.forEach { block ->
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(block.label), color = PartnerColors.textPrimary, fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { set(on - block) }) {
                        Text(stringResource(R.string.partner_block_remove), color = PartnerColors.textSecondary)
                    }
                }
                if (block == Block.Booking) {
                    Text(stringResource(R.string.partner_booking_approve_hint), color = PartnerColors.textSecondary, fontSize = 13.sp)
                }
                block.fields.forEach { f ->
                    Row(Modifier.fillMaxWidth()) { DetailField(f, values[f.key].orEmpty()) { onChange(f.key, it) } }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (Block.entries - on.toSet()).forEach { block ->
                    OutlinedButton(onClick = { set(on + block) }) {
                        Text("+ " + stringResource(block.label), color = formAccent())
                    }
                }
            }
        }
    }

    /** Label and value lines for the preview. */
    @Composable
    fun Summary(type: String?, values: Map<String, String>): List<Pair<String, String>> {
        val v = upgrade(values)
        return active(category(type), v).flatMap { it.fields }.mapNotNull { f ->
            v[f.key]?.takeIf { it.isNotBlank() }?.let { stringResource(f.label) to it }
        }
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
