package soc.athara.app.modules.partner.map.ui.theme

import soc.athara.app.shared.designsystem.AppDarkColors
import soc.athara.app.shared.designsystem.isAppDarkTheme
import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40,
)

@Composable
fun MapTheme(
    darkTheme: Boolean = isAppDarkTheme(),
    // Dynamic color is available on Android 12+.
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    soc.athara.app.shared.designsystem.AppPalette.dark = darkTheme
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> AppDarkColors
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}
