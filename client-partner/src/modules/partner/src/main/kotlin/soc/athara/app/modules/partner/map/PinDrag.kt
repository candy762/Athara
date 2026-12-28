package soc.athara.app.modules.partner.map

import android.graphics.Color as AColor
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.hypot
import kotlin.math.roundToInt

/** Hold a dropped pin, then drag without lifting the finger. While held, the pin is drawn by [DraggedPin]. */
class PinDragState {
    var pin by mutableStateOf<Pin?>(null)
        private set
    var tip by mutableStateOf(Offset.Zero) // screen px of the spot the pin will land on
        private set
    var undo by mutableStateOf<Pin?>(null) // the pin as it was before the last move
    val moved = mutableSetOf<Long>()       // moved by hand: GPS refinement must leave these alone

    private var finger = Offset.Zero
    private var grab = Offset.Zero // tip relative to the finger, so the pin doesn't jump on pickup
    private var dragged = false
    private var mapCancelled = false
    private var onDrop: (Offset) -> Unit = {}

    fun start(view: View, p: Pin, tipPx: Offset, fingerPx: Offset, drop: (Offset) -> Unit) {
        pin = p; tip = tipPx; finger = fingerPx; grab = tipPx - fingerPx
        dragged = false; mapCancelled = false; onDrop = drop
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    /** True when the touch belongs to a pin drag, so the map must not pan. */
    fun touch(view: View, e: MotionEvent): Boolean {
        if (pin == null) return false
        if (e.actionMasked == MotionEvent.ACTION_DOWN) { pin = null; return false } // stale drag
        if (!mapCancelled) { // end the map's own gesture cleanly
            mapCancelled = true
            val cancel = MotionEvent.obtain(e).apply { action = MotionEvent.ACTION_CANCEL }
            view.onTouchEvent(cancel)
            cancel.recycle()
            view.parent?.requestDisallowInterceptTouchEvent(true)
        }
        val now = Offset(e.x, e.y)
        if (!dragged && hypot(now.x - finger.x, now.y - finger.y) > ViewConfiguration.get(view.context).scaledTouchSlop) dragged = true
        if (dragged) tip = now + grab
        if (e.actionMasked == MotionEvent.ACTION_UP) { if (dragged) onDrop(tip); pin = null }
        if (e.actionMasked == MotionEvent.ACTION_CANCEL) pin = null
        return true
    }
}

/** The held pin: enlarged and lifted above its landing dot. */
@Composable
internal fun DraggedPin(state: PinDragState) {
    if (state.pin == null) return
    val bitmap = remember {
        PinImages.make(AColor.parseColor(PinCats.COLOR["drop"] ?: PinCats.DEFAULT), PinCats.glyph("drop")).asImageBitmap()
    }
    val density = LocalDensity.current
    val w = 52.dp; val h = 62.dp; val lift = 20.dp
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.offset { with(density) { IntOffset((state.tip.x - 4.dp.toPx()).roundToInt(), (state.tip.y - 4.dp.toPx()).roundToInt()) } }
                .size(8.dp).background(MaterialTheme.colorScheme.onSurface, CircleShape),
        )
        Image(
            bitmap, contentDescription = null,
            modifier = Modifier.offset {
                with(density) { IntOffset((state.tip.x - w.toPx() / 2).roundToInt(), (state.tip.y - h.toPx() - lift.toPx()).roundToInt()) }
            }.size(w, h),
        )
    }
}

/** "Pin moved / Undo", offered for 5 seconds. */
@Composable
internal fun PinMovedBar(state: PinDragState, onUndo: (Pin) -> Unit, modifier: Modifier = Modifier) {
    val before = state.undo ?: return
    LaunchedEffect(before) { kotlinx.coroutines.delay(5000); state.undo = null }
    Surface(modifier, shape = CircleShape, color = MaterialTheme.colorScheme.inverseSurface, shadowElevation = 6.dp) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Pin moved", color = MaterialTheme.colorScheme.inverseOnSurface)
            TextButton({ state.undo = null; onUndo(before) }) {
                Text("Undo", color = MaterialTheme.colorScheme.inversePrimary)
            }
        }
    }
}
