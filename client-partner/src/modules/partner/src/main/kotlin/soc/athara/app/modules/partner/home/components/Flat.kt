package soc.athara.app.modules.partner.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The post form's one accent colour. */
@Composable
internal fun formAccent(): Color = if (PartnerColors.isDark) Color(0xFF6CB8EA) else Color(0xFF0A66A3)

/** Flat box: the page's own surface and a hairline; [selected] draws it in the accent. */
internal fun Modifier.flat(radius: Dp, selected: Boolean = false): Modifier = composed {
    val shape = RoundedCornerShape(radius)
    background(MaterialTheme.colorScheme.background, shape)
        .border(if (selected) 2.dp else 1.dp, if (selected) formAccent() else PartnerColors.divider, shape)
}

@Composable
internal fun FlatButton(text: String, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.flat(8.dp).clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) { Text(text, color = color, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
}
