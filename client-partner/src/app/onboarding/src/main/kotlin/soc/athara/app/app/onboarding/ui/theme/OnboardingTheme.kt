package soc.athara.app.app.onboarding.ui.theme

import soc.athara.app.shared.designsystem.AppDarkColors
import soc.athara.app.shared.designsystem.ThemedSystemBars
import soc.athara.app.shared.designsystem.isAppDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.colorResource
import soc.athara.app.app.onboarding.R





@Composable
fun OnboardingTheme(content: @Composable () -> Unit) {
    val dark = isAppDarkTheme()
    ThemedSystemBars(dark)
    val colorScheme = if (dark) AppDarkColors else lightColorScheme(
        primary = colorResource(R.color.onboarding_primary),
        onPrimary = colorResource(R.color.onboarding_on_primary),
        background = colorResource(R.color.onboarding_background),
        onBackground = colorResource(R.color.onboarding_on_background),
        surface = colorResource(R.color.onboarding_background),
        onSurface = colorResource(R.color.onboarding_on_background),
    )
    MaterialTheme(colorScheme = colorScheme) {
        CompositionLocalProvider(
            LocalContentColor provides if (dark) MaterialTheme.colorScheme.onBackground else LocalContentColor.current,
            content = content,
        )
    }
}