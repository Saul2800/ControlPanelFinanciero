package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AuraDarkColorScheme = darkColorScheme(
    primary = PrimaryLime,
    onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryContainer,
    onPrimaryContainer = PrimaryLimeGlow,
    secondary = SecondarySky,
    onSecondary = OnSecondaryDark,
    secondaryContainer = SecondaryContainer,
    onSecondaryContainer = SecondarySky,
    tertiary = TertiaryCyan,
    background = ObsidianBackground,
    onBackground = TextPrimary,
    surface = BaseSurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = CardCerulean,
    onSurfaceVariant = TextSecondary,
    surfaceContainer = CardCerulean,
    surfaceContainerHigh = ContainerHigh,
    surfaceContainerHighest = ContainerHighest,
    outline = OutlineNavy,
    error = DebtAlertRed,
    errorContainer = DebtAlertContainer,
    onErrorContainer = OnDebtAlert
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // AuraFinance está optimizada en Dark Mode por identidad de marca
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AuraDarkColorScheme,
        typography = Typography,
        content = content
    )
}
