package soc.athara.app.modules.partner.home.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Soft grey-blue neumorphism: one surface colour, depth from a dark and a light shadow. No outlines, no gradients. */
internal object Neu {
    val background: Color @Composable get() = if (PartnerColors.isDark) Color(0xFF23272E) else Color(0xFFE6EBF2)
    val shade: Color @Composable get() = if (PartnerColors.isDark) Color(0xFF14171B) else Color(0xFFB4BFD0)
    val light: Color @Composable get() = if (PartnerColors.isDark) Color(0xFF30363F) else Color(0xFFFFFFFF)
}

/** Raised out of the surface, or pressed into it when [pressed]. */
internal fun Modifier.neu(radius: Dp, pressed: Boolean = false): Modifier = composed {
    val fill = Neu.background.toArgb()
    val shade = Neu.shade.toArgb()
    val light = Neu.light.toArgb()
    drawBehind {
        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            val r = radius.toPx().coerceAtMost(size.minDimension / 2)
            val offset = 3.dp.toPx()
            val blur = 6.dp.toPx()
            val paint = Paint().asFrameworkPaint().apply { isAntiAlias = true; color = fill }
            if (!pressed) {
                for ((shift, shadow) in listOf(offset to shade, -offset to light)) {
                    paint.setShadowLayer(blur, shift, shift, shadow)
                    native.drawRoundRect(0f, 0f, size.width, size.height, r, r, paint)
                }
                paint.clearShadowLayer()
                native.drawRoundRect(0f, 0f, size.width, size.height, r, r, paint)
            } else {
                native.drawRoundRect(0f, 0f, size.width, size.height, r, r, paint)
                // A frame just outside the shape casts its shadows inwards.
                val hole = android.graphics.Path().apply {
                    addRoundRect(0f, 0f, size.width, size.height, r, r, android.graphics.Path.Direction.CW)
                }
                val frame = android.graphics.Path(hole).apply {
                    fillType = android.graphics.Path.FillType.EVEN_ODD
                    addRect(-blur * 3, -blur * 3, size.width + blur * 3, size.height + blur * 3, android.graphics.Path.Direction.CW)
                }
                native.save()
                native.clipPath(hole)
                for ((shift, shadow) in listOf(offset to shade, -offset to light)) {
                    paint.setShadowLayer(blur, shift, shift, shadow)
                    native.drawPath(frame, paint)
                }
                native.restore()
            }
        }
    }
}

@Composable
internal fun NeuButton(text: String, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.neu(12.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) { Text(text, color = color, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
}
