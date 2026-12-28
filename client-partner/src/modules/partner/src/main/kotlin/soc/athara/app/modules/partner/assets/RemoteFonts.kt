package soc.athara.app.modules.partner.assets

import android.graphics.Typeface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontFamily
import soc.athara.app.core.network.Core

/**
 * Inter (Black) is downloaded from the backend instead of being packed in the APK (see [RemoteAssets]).
 * Until the file is on the device the system sans-serif is used. [interBlack] reads Compose state, so any
 * composable that calls it recomposes once the font arrives.
 */
object RemoteFonts {
    private const val PATH = "fonts/inter_variable.ttf"

    private var revision by mutableIntStateOf(0)
    private var cached: FontFamily? = null

    fun interBlack(): FontFamily {
        revision // subscribe
        cached?.let { return it }
        val ctx = runCatching { Core.appContext }.getOrNull() ?: return FontFamily.Default
        val file = RemoteAssets.file(ctx, PATH) ?: return FontFamily.Default
        val typeface = runCatching {
            Typeface.Builder(file).setFontVariationSettings("'wght' 900").build()
        }.getOrNull() ?: return FontFamily.Default
        return FontFamily(typeface).also { cached = it }
    }

    internal fun refresh() {
        cached = null
        revision++
    }
}
