package soc.athara.app.shared.designsystem

import android.app.Activity
import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** The user's theme choice, saved across launches. SYSTEM until changed. */
object ThemeSettings {
    private var state by mutableStateOf<ThemeMode?>(null)

    private fun prefs(c: Context) = c.getSharedPreferences("theme_prefs", Context.MODE_PRIVATE)

    fun mode(c: Context): ThemeMode =
        state ?: ThemeMode.entries.firstOrNull { it.name == prefs(c).getString("mode", null) } ?: ThemeMode.SYSTEM

    fun set(c: Context, mode: ThemeMode) {
        state = mode
        prefs(c).edit().putString("mode", mode.name).apply()
        // Android 12+: makes the splash and XML resources follow the choice too.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            c.getSystemService(UiModeManager::class.java).setApplicationNightMode(
                when (mode) {
                    ThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
                    ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
                    ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
                },
            )
        }
    }
}

@Composable
fun isAppDarkTheme(): Boolean = when (ThemeSettings.mode(LocalContext.current)) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/**
 * The dark palette, and the only place dark hex values should be added.
 * Depth comes from lighter surfaces: Base (screen) -> Card (cards, sheets, dialogs) -> Raised (controls on cards).
 */
object AppPalette {
    /** Set by the theme composables; snapshot state, so draw lambdas and getters update too. */
    var dark by mutableStateOf(false)

    val Lime = Color(0xFFBFFF3A)
    val OnLime = Color(0xFF101828)
    val LimeContainer = Color(0xFF344739)
    val Base = Color(0xFF101828)
    val Card = Color(0xFF1D2939)
    val Raised = Color(0xFF344054)
    val Text = Color(0xFFF2F4F7)
    val Soft = Color(0xFFD0D5DD)
    val Muted = Color(0xFF98A2B3)
    val Outline = Color(0xFF667085)
    // Status hues, softened for dark surfaces.
    val Error = Color(0xFFF97066)
    val ErrorContainer = Color(0xFF3A1F24)
    val Heart = Color(0xFFFF7A93)
    val Success = Color(0xFF47CD89)
    val Warning = Color(0xFFFDB022)
    val Rating = Color(0xFFF2C14B)
    val Orange = Color(0xFFFF9F5A)
    val Blue = Color(0xFF6EA8FE)
    val BlueFill = Color(0xFF528BFF)
    val BlueContainer = Color(0xFF1F3352)
    val OnBlueContainer = Color(0xFFB2CCFF)
}

/** [light] in light mode (unchanged), [night] in dark mode. */
fun themed(light: Color, night: Color): Color = if (AppPalette.dark) night else light

val AppDarkColors = with(AppPalette) {
    darkColorScheme(
        primary = Lime, onPrimary = OnLime,
        primaryContainer = LimeContainer, onPrimaryContainer = Text,
        secondary = Lime, onSecondary = OnLime,
        secondaryContainer = LimeContainer, onSecondaryContainer = Text,
        tertiary = Blue, onTertiary = OnLime,
        background = Base, onBackground = Text,
        surface = Base, onSurface = Text,
        surfaceVariant = Raised, onSurfaceVariant = Soft,
        surfaceContainerLowest = Base, surfaceContainerLow = Card,
        surfaceContainer = Card, surfaceContainerHigh = Card,
        surfaceContainerHighest = Raised,
        surfaceTint = Color.Transparent,
        outline = Outline, outlineVariant = Raised,
        error = Error, onError = OnLime,
        errorContainer = ErrorContainer, onErrorContainer = Text,
        inverseSurface = Text, inverseOnSurface = Base,
    )
}

/** Status and navigation bar icons that contrast with the current theme. */
@Composable
fun ThemedSystemBars(dark: Boolean) {
    AppPalette.dark = dark
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }
}
