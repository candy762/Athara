package soc.athara.app.modules.partner.home.components

import soc.athara.app.shared.designsystem.themed
import soc.athara.app.shared.designsystem.AppPalette
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import soc.athara.app.shared.designsystem.theme.Divider
import soc.athara.app.shared.designsystem.theme.SurfaceMuted
import soc.athara.app.shared.designsystem.theme.Taupe
import soc.athara.app.shared.designsystem.theme.Teal
import soc.athara.app.shared.designsystem.theme.TealLight
import soc.athara.app.shared.designsystem.theme.TealSoft
import soc.athara.app.shared.designsystem.theme.TextPrimary
import soc.athara.app.shared.designsystem.theme.TextSecondary



internal object PartnerColors {
    val isDark: Boolean @Composable get() = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val base: Color @Composable get() = if (isDark) AppPalette.Base else Color.White
    val textPrimary: Color @Composable get() = if (isDark) AppPalette.Text else TextPrimary
    val textSecondary: Color @Composable get() = if (isDark) AppPalette.Muted else TextSecondary
    val surfaceMuted: Color @Composable get() = if (isDark) AppPalette.Raised else SurfaceMuted
    val divider: Color @Composable get() = if (isDark) AppPalette.Raised else Divider
    val tealLight: Color @Composable get() = if (isDark) AppPalette.AccentContainer else TealLight
    val tealMid: Color @Composable get() = if (isDark) AppPalette.AccentContainer else Color(0xFFBFDCD7)
    
    val accent: Color @Composable get() = if (isDark) AppPalette.Accent else Teal
    val taupe: Color @Composable get() = if (isDark) Color(0xFFCDB9A6) else Color(0xFF8F7A68)
    
    val performanceSurface: Color @Composable get() = if (isDark) AppPalette.Card else Color(0xFFECE7E2)
    
    val textSoft: Color @Composable get() = if (isDark) AppPalette.Soft else Color(0xFF4A5D66)
    
    val cardSurface: Color @Composable get() = if (isDark) AppPalette.Card else Color.White
    
    val actionButton: Color @Composable get() = if (isDark) AppPalette.Accent else Color(0xFF1B1B1B)
    
    val paymentIconTeal: Color get() = themed(Color(0xFF0E6E64), AppPalette.Accent)
    val paymentIconOrange: Color get() = themed(Color(0xFFC65A11), AppPalette.Orange)
    val navGlass: Color @Composable get() = if (isDark) AppPalette.Card else Color.White
}
