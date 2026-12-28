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

val AppDarkColors = darkColorScheme(
    primary = Color(0xFF0F766E), onPrimary = Color(0xFFF8FAFC),
    primaryContainer = Color(0xFF134E4A), onPrimaryContainer = Color(0xFFF8FAFC),
    secondary = Color(0xFF5EEAD4), onSecondary = Color(0xFF0B1320),
    secondaryContainer = Color(0xFF134E4A), onSecondaryContainer = Color(0xFFF8FAFC),
    background = Color(0xFF0B1320), onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF0B1320), onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF334155), onSurfaceVariant = Color(0xFFCBD5E1),
    surfaceContainerLowest = Color(0xFF0B1320), surfaceContainerLow = Color(0xFF334155),
    surfaceContainer = Color(0xFF334155), surfaceContainerHigh = Color(0xFF334155),
    surfaceContainerHighest = Color(0xFF334155),
    outline = Color(0xFF64748B), outlineVariant = Color(0xFF334155),
)

/** Status and navigation bar icons that contrast with the current theme. */
@Composable
fun ThemedSystemBars(dark: Boolean) {
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }
}
