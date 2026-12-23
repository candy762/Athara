package soc.athara.app.modules.partner.home.components

import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import soc.athara.app.modules.partner.R
import soc.athara.app.modules.partner.data.BookingDto
import soc.athara.app.modules.partner.data.BookingRepository

@Composable
internal fun BookingRequestsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf<List<BookingDto>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    suspend fun load() {
        failed = false
        val result = BookingRepository.pending()
        if (result == null) failed = true else items = result
    }
    LaunchedEffect(Unit) { load() }
    BackHandler(onBack = onBack)

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding().padding(horizontal = 20.dp)) {
        TextButton(onClick = onBack) { Text(stringResource(R.string.partner_showcase_card_close), color = formAccent()) }
        Text(stringResource(R.string.partner_bookings_title), color = PartnerColors.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        if (failed) {
            Text(stringResource(R.string.partner_bookings_error), color = PartnerColors.textSecondary)
            TextButton(onClick = { scope.launch { load() } }) { Text(stringResource(R.string.partner_bookings_retry), color = formAccent()) }
        }
        val list = items
        if (list == null) {
            if (!failed) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 16.dp), color = formAccent())
        } else if (list.isEmpty()) {
            Text(stringResource(R.string.partner_bookings_empty), color = PartnerColors.textSecondary, modifier = Modifier.padding(top = 16.dp))
        } else LazyColumn {
            items(list, key = { it.id }) { b ->
                val answer: (Boolean) -> Unit = { approve ->
                    busy = true
                    scope.launch {
                        if (BookingRepository.decide(b.id, approve)) load() else failed = true
                        busy = false
                    }
                }
                Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                    Text(b.title, color = PartnerColors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    val at = DateUtils.formatDateTime(context, b.startsAt * 1000, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME)
                    Text(at + " · " + stringResource(R.string.partner_bookings_guests, b.guests), color = PartnerColors.textSecondary, fontSize = 14.sp)
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button({ answer(true) }, enabled = !busy, colors = ButtonDefaults.buttonColors(containerColor = formAccent())) {
                            Text(stringResource(R.string.partner_bookings_approve))
                        }
                        OutlinedButton({ answer(false) }, enabled = !busy) { Text(stringResource(R.string.partner_bookings_decline), color = PartnerColors.textPrimary) }
                    }
                }
                HorizontalDivider(color = PartnerColors.divider)
            }
        }
    }
}
