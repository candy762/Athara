package soc.athara.app.shared.designsystem.theme

import soc.athara.app.shared.designsystem.AppDarkColors
import soc.athara.app.shared.designsystem.ThemedSystemBars
import soc.athara.app.shared.designsystem.isAppDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val AtharaColorScheme = lightColorScheme(
    primary = Teal,
    onPrimary = Background,
    primaryContainer = TealLight,
    onPrimaryContainer = TealDark,
    secondary = TextSecondary,
    onSecondary = Background,
    background = Background,
    onBackground = TextPrimary,
    surface = Background,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = TextSecondary,
    outline = Divider,
    error = Badge,
)





@Composable
fun AtharaTheme(content: @Composable () -> Unit) {
    val dark = isAppDarkTheme()
    ThemedSystemBars(dark)
    MaterialTheme(colorScheme = if (dark) AppDarkColors else AtharaColorScheme, typography = AtharaTypography) {
        CompositionLocalProvider(
            LocalContentColor provides if (dark) MaterialTheme.colorScheme.onBackground else LocalContentColor.current,
            content = content,
        )
    }
}
