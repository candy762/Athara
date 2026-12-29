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

    val Accent = Color(0xFF5CC7B8)
    val OnAccent = Color(0xFF00201C)
    val AccentContainer = Color(0xFF17403A)
    val Base = Color(0xFF121212)
    val Card = Color(0xFF1E1E1E)
    val Raised = Color(0xFF2C2C2C)
    val Text = Color(0xFFE3E3E3)
    val Soft = Color(0xFFC7C7C7)
    val Muted = Color(0xFF9E9E9E)
    val Outline = Color(0xFF707070)
    // Status hues, softened for dark surfaces.
    val Error = Color(0xFFF2A19B)
    val ErrorContainer = Color(0xFF3B2220)
    val Heart = Color(0xFFF59BAD)
    val Success = Color(0xFF7FCF9F)
    val Warning = Color(0xFFE8BC6A)
    val Rating = Color(0xFFE6C168)
    val Orange = Color(0xFFEBAA7C)
    val Blue = Color(0xFF9DBDF0)
    val BlueFill = Color(0xFF8FB2EE)
    val BlueContainer = Color(0xFF22304A)
    val OnBlueContainer = Color(0xFFC5D8F8)
}

/** [light] in light mode (unchanged), [night] in dark mode. */
fun themed(light: Color, night: Color): Color = if (AppPalette.dark) night else light

val AppDarkColors = with(AppPalette) {
    darkColorScheme(
        primary = Accent, onPrimary = OnAccent,
        primaryContainer = AccentContainer, onPrimaryContainer = Text,
        secondary = Accent, onSecondary = OnAccent,
        secondaryContainer = AccentContainer, onSecondaryContainer = Text,
        tertiary = Blue, onTertiary = OnAccent,
        background = Base, onBackground = Text,
        surface = Base, onSurface = Text,
        surfaceVariant = Raised, onSurfaceVariant = Soft,
        surfaceContainerLowest = Base, surfaceContainerLow = Card,
        surfaceContainer = Card, surfaceContainerHigh = Card,
        surfaceContainerHighest = Raised,
        surfaceTint = Color.Transparent,
        outline = Outline, outlineVariant = Raised,
        error = Error, onError = OnAccent,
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
