package soc.athara.app.modules.partner.map

import soc.athara.app.shared.designsystem.themed
import soc.athara.app.shared.designsystem.AppPalette
import soc.athara.app.modules.partner.R
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import soc.athara.app.modules.partner.home.components.PartnerColors
import kotlinx.coroutines.delay
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val IconLocationOn = fpIcon(
    "location_on",
    "M12,2C8.13,2 5,5.13 5,9c0,5.25 7,13 7,13s7,-7.75 7,-13c0,-3.87 -3.13,-7 -7,-7zM12,11.5c-1.38,0 -2.5,-1.12 -2.5,-2.5s1.12,-2.5 2.5,-2.5 2.5,1.12 2.5,2.5 -1.12,2.5 -2.5,2.5z",
)

/**
 * Bottom sheet shown right after the map-pin button drops a pin at the map centre.
 * The pin is already saved when this opens (pins auto-save), so the X, "Pin only" and "Create building footprints"
 * all keep it; they only differ in what happens next.
 */
@Composable
fun DropPinSheet(
    onClose: () -> Unit,
    onFootprints: () -> Unit,
    onPinOnly: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = themed(Color(0xFFF8FAFD), AppPalette.Card),
        tonalElevation = 2.dp,
        shadowElevation = 8.dp,
    ) {
        Column(
            Modifier.padding(horizontal = 16.dp).padding(top = 10.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(width = 40.dp, height = 4.dp)
                .clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.outlineVariant))

            // header: title, X at the far right
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Dropped pin", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontSize = 28.sp, fontWeight = FontWeight.Black, maxLines = 1)
                IconButton(onClose, Modifier.size(40.dp)) { Icon(Icons.Default.Close, contentDescription = "Close (pin is saved)") }
            }

            // two cards in the Category style: the tapped one fills lime briefly, then acts
            var picked by remember { mutableStateOf<Int?>(null) }
            LaunchedEffect(picked) {
                val choice = picked ?: return@LaunchedEffect
                delay(180)
                if (choice == 0) onFootprints() else onPinOnly()
                picked = null
            }
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PinCard(
                    painterResource(R.drawable.ic_map_pins_solid), "Create building footprints", "Outline the building here",
                    selected = picked == 0, onClick = { if (picked == null) picked = 0 }, Modifier.weight(1f).fillMaxHeight(),
                )
                PinCard(
                    rememberVectorPainter(IconLocationOn), "Pin only", "Just keep the dropped pin",
                    selected = picked == 1, onClick = { if (picked == null) picked = 1 }, Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
    }
}

@Composable
private fun PinCard(icon: Painter, title: String, hint: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    val ink = if (selected) AppPalette.OnAccent else PartnerColors.textPrimary
    Column(
        modifier.clip(shape)
            .background(if (selected) AppPalette.Accent else Color.Transparent)
            .border(1.dp, if (selected) AppPalette.Accent else PartnerColors.divider, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
    ) {
        Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(12.dp))
        Text(title, color = ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(hint, color = if (selected) AppPalette.OnAccent else PartnerColors.textSecondary, fontSize = 13.sp)
    }
}
