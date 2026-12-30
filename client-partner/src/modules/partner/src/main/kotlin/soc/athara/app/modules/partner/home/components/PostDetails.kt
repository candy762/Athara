package soc.athara.app.modules.partner.home.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import soc.athara.app.modules.partner.R
import java.util.Calendar
import java.util.Locale

internal fun JSONObject?.toStringMap(): Map<String, String> =
    if (this == null) emptyMap() else keys().asSequence().associateWith { optString(it) }

/** The Details part of the post form. */
@Composable
internal fun DetailSections(type: String?, values: MutableMap<String, String>) {
    if (type == null) {
        Text(stringResource(R.string.partner_details_pick_category), color = PartnerColors.textSecondary, fontSize = 14.sp)
        return
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PostDetails.layout(type, values).forEach { (section, fields) ->
            Heading(section.label) { PostDetails.remove(values, section) }
            if (section == Section.Booking) {
                Text(stringResource(R.string.partner_booking_approve_hint), color = PartnerColors.textSecondary, fontSize = 13.sp)
            }
            fields.forEach { DetailField(it, values) }
        }

        repeat(PostDetails.customCount(values)) { i ->
            Heading(R.string.partner_custom_field) { PostDetails.removeCustom(values, i) }
            val label = values[PostDetails.customLabel(i)].orEmpty()
            val value = values[PostDetails.customValue(i)].orEmpty()
            Labeled(R.string.partner_custom_label) {
                TextBox(label, { values[PostDetails.customLabel(i)] = it.take(PostDetails.CustomLabelLimit) })
            }
            Labeled(R.string.partner_custom_value) {
                TextBox(value, { values[PostDetails.customValue(i)] = it.take(PostDetails.CustomValueLimit) }, singleLine = false)
            }
            if (label.isBlank() != value.isBlank()) {
                Text(stringResource(R.string.partner_custom_incomplete), color = PartnerColors.textSecondary, fontSize = 13.sp)
            }
        }

        val available = Section.entries - PostDetails.active(type, values).toSet()
        if (available.isNotEmpty()) {
            var menu by remember { mutableStateOf(false) }
            Box {
                FlatButton(stringResource(R.string.partner_details_add_section), formAccent(), { menu = true })
                DropdownMenu(menu, onDismissRequest = { menu = false }) {
                    available.forEach { s ->
                        DropdownMenuItem(
                            text = { Text(stringResource(s.label)) },
                            onClick = { PostDetails.add(type, values, s); menu = false },
                        )
                    }
                }
            }
        }
        if (PostDetails.customCount(values) < PostDetails.MaxCustom) {
            FlatButton(stringResource(R.string.partner_details_add_custom), formAccent(), { PostDetails.addCustom(values) })
        }
    }
}

/** Preview lines: a heading per section, then label and value pairs. */
@Composable
internal fun detailSummary(category: String?, saved: Map<String, String>): List<Pair<String, List<Pair<String, String>>>> {
    val type = PostDetails.category(category)
    val values = PostDetails.upgrade(type, saved, stringResource(R.string.partner_field_price), stringResource(R.string.partner_block_options))
    val groups = PostDetails.layout(type, values).map { (section, fields) ->
        stringResource(section.label) to fields.mapNotNull { f ->
            val raw = values[f.key]?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val shown = when (f.input) {
                Input.Tags -> PostDetails.tags(raw).joinToString(", ")
                Input.Choice, Input.MultiChoice -> {
                    val picked = raw.split(',')
                    f.choices.filter { it.key in picked }.map { stringResource(it.label) }.joinToString(", ")
                }
                else -> raw
            }
            stringResource(f.label) to shown
        }
    }
    val custom = (0 until PostDetails.customCount(values)).map {
        values[PostDetails.customLabel(it)].orEmpty() to values[PostDetails.customValue(it)].orEmpty()
    }
    return (groups + (stringResource(R.string.partner_custom_more) to custom)).filter { it.second.isNotEmpty() }
}

@Composable
private fun Heading(label: Int, onRemove: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(label), color = PartnerColors.textPrimary, fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onRemove) { Text(stringResource(R.string.partner_block_remove), color = PartnerColors.textSecondary) }
    }
}

@Composable
private fun Labeled(label: Int, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(label), color = PartnerColors.textSecondary, fontSize = 13.sp)
        content()
    }
}

@Composable
private fun TextBox(
    value: String,
    onChange: (String) -> Unit,
    singleLine: Boolean = true,
    options: KeyboardOptions = KeyboardOptions.Default,
    actions: KeyboardActions = KeyboardActions.Default,
) {
    BasicTextField(
        value, onChange,
        singleLine = singleLine,
        textStyle = TextStyle(color = PartnerColors.textPrimary, fontSize = 15.sp),
        cursorBrush = SolidColor(formAccent()),
        keyboardOptions = options,
        keyboardActions = actions,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).flat(8.dp),
        decorationBox = { inner -> Box(Modifier.padding(12.dp)) { inner() } },
    )
}

@Composable
private fun DetailField(field: Field, values: MutableMap<String, String>) {
    val value = values[field.key].orEmpty()
    Labeled(field.label) {
        when (field.input) {
            Input.Text -> TextBox(value, { values[field.key] = it.take(PostDetails.TextLimit) })
            Input.LongText -> TextBox(value, { values[field.key] = it.take(PostDetails.LongTextLimit) }, singleLine = false)
            Input.Number -> TextBox(
                value, { new -> values[field.key] = new.filter { it.isDigit() || it == '.' }.take(9) },
                options = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
            Input.Date, Input.Time -> PickBox(field.input, value) { values[field.key] = it }
            Input.Tags -> TagBox(field.key, values)
            Input.Choice, Input.MultiChoice -> Choices(field, value) { values[field.key] = it }
        }
    }
}

@Composable
private fun PickBox(input: Input, value: String, onChange: (String) -> Unit) {
    val context = LocalContext.current
    fun pick() {
        val now = Calendar.getInstance()
        if (input == Input.Date) {
            DatePickerDialog(
                context,
                { _, y, m, d -> onChange(String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)) },
                now[Calendar.YEAR], now[Calendar.MONTH], now[Calendar.DAY_OF_MONTH],
            ).show()
        } else {
            TimePickerDialog(context, { _, h, m -> onChange(String.format(Locale.US, "%02d:%02d", h, m)) }, 9, 0, false).show()
        }
    }
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).flat(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            value.ifBlank { stringResource(R.string.partner_field_choose) },
            color = if (value.isBlank()) PartnerColors.textSecondary else PartnerColors.textPrimary, fontSize = 15.sp,
            modifier = Modifier.weight(1f).clickable(role = Role.Button) { pick() }.padding(12.dp),
        )
        if (value.isNotBlank()) {
            TextButton(onClick = { onChange("") }) { Text(stringResource(R.string.partner_block_remove), color = PartnerColors.textSecondary) }
        }
    }
}

@Composable
private fun TagBox(key: String, values: MutableMap<String, String>) {
    val tags = PostDetails.tags(values[key])
    val typed = values[PostDetails.pending(key)].orEmpty()
    fun commit() {
        values[key] = PostDetails.addTag(values[key], typed)
        values[PostDetails.pending(key)] = ""
    }
    if (tags.isNotEmpty()) {
        WrapRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            tags.forEach { tag ->
                val remove = stringResource(R.string.partner_tag_remove, tag)
                Text(
                    "$tag  ✕", color = PartnerColors.textPrimary, fontSize = 14.sp,
                    modifier = Modifier.flat(8.dp).clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button, onClickLabel = remove) { values[key] = (tags - tag).joinToString("\n") }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
    if (tags.size < PostDetails.MaxTags) {
        TextBox(
            typed, { values[PostDetails.pending(key)] = it.replace("\n", "").take(PostDetails.TagLimit) },
            options = KeyboardOptions(imeAction = ImeAction.Done),
            actions = KeyboardActions(onDone = { commit() }),
        )
        if (typed.isNotBlank()) {
            TextButton(onClick = { commit() }) { Text(stringResource(R.string.partner_tag_add), color = formAccent()) }
        }
    }
}

@Composable
private fun Choices(field: Field, value: String, onChange: (String) -> Unit) {
    val picked = value.split(',').filter { it.isNotEmpty() }
    val many = field.input == Input.MultiChoice
    WrapRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        field.choices.forEach { c ->
            val on = c.key in picked
            Text(
                stringResource(c.label), color = if (on) formAccent() else PartnerColors.textPrimary, fontSize = 14.sp,
                fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.flat(8.dp, selected = on).clip(RoundedCornerShape(8.dp))
                    .toggleable(on, role = if (many) Role.Checkbox else Role.RadioButton) {
                        val next = when {
                            !many -> if (on) emptyList() else listOf(c.key)
                            on -> picked - c.key
                            else -> picked + c.key
                        }
                        onChange(next.joinToString(","))
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
    }
}
