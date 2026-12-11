package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.model.AppThemePreset

private val NagarikColors = lightColorScheme(
    primary = NagarikPrimary,
    onPrimary = NagarikOnPrimary,
    primaryContainer = NagarikPrimaryContainer,
    onPrimaryContainer = NagarikOnPrimaryContainer,
    secondary = NagarikSecondary,
    onSecondary = NagarikOnPrimary,
    secondaryContainer = NagarikSecondaryContainer,
    onSecondaryContainer = NagarikOnSecondaryContainer,
    tertiary = AmberTertiary,
    onTertiary = AmberOnTertiary,
    tertiaryContainer = AmberTertiaryContainer,
    onTertiaryContainer = AmberOnTertiaryContainer,
    background = NagarikBackground,
    onBackground = CreamOnBackground,
    surface = NagarikSurface,
    onSurface = CreamOnBackground,
    surfaceVariant = NagarikSurfaceVariant,
    onSurfaceVariant = NagarikOnSurfaceVariant,
    outline = NagarikOutline,
    outlineVariant = NagarikOutlineVariant,
    error = ExpenseRose,
    onError = EmeraldOnPrimary,
    errorContainer = ExpenseRoseBg
)

private val EmeraldLightColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = EmeraldOnPrimaryContainer,
    secondary = SlateSecondary,
    onSecondary = SlateOnSecondary,
    secondaryContainer = SlateSecondaryContainer,
    onSecondaryContainer = SlateOnSecondaryContainer,
    tertiary = AmberTertiary,
    onTertiary = AmberOnTertiary,
    tertiaryContainer = AmberTertiaryContainer,
    onTertiaryContainer = AmberOnTertiaryContainer,
    background = CreamBackground,
    onBackground = CreamOnBackground,
    surface = CreamSurface,
    onSurface = CreamOnBackground,
    surfaceVariant = CreamSurfaceVariant,
    onSurfaceVariant = CreamOnSurfaceVariant,
    outline = CreamOutline,
    outlineVariant = CreamOutlineVariant,
    error = ExpenseRose,
    onError = EmeraldOnPrimary,
    errorContainer = ExpenseRoseBg
)

private val ColorVariantWarm = androidx.compose.ui.graphics.Color(0xFFF7EFE2)

private val HarvestLightColors = lightColorScheme(
    primary = HarvestPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = HarvestPrimaryContainer,
    onPrimaryContainer = HarvestOnPrimaryContainer,
    secondary = HarvestSecondary,
    onSecondary = EmeraldOnPrimary,
    secondaryContainer = HarvestSecondaryContainer,
    onSecondaryContainer = EmeraldOnPrimaryContainer,
    tertiary = NagarikPrimary,
    onTertiary = NagarikOnPrimary,
    tertiaryContainer = NagarikPrimaryContainer,
    onTertiaryContainer = NagarikOnPrimaryContainer,
    background = HarvestBackground,
    onBackground = CreamOnBackground,
    surface = CreamSurface,
    onSurface = CreamOnBackground,
    surfaceVariant = ColorVariantWarm,
    onSurfaceVariant = CreamOnSurfaceVariant,
    outline = CreamOutline,
    outlineVariant = CreamOutlineVariant,
    error = ExpenseRose,
    onError = EmeraldOnPrimary,
    errorContainer = ExpenseRoseBg
)

private val DarkColors = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutline,
    error = ExpenseRose,
    onError = EmeraldOnPrimary
)

val GorusShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GorusDairyTheme(
    themePreset: AppThemePreset = AppThemePreset.NAGARIK,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themePreset) {
        AppThemePreset.NAGARIK -> NagarikColors
        AppThemePreset.EMERALD -> EmeraldLightColors
        AppThemePreset.HARVEST -> HarvestLightColors
        AppThemePreset.DARK -> DarkColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = GorusTypography,
        shapes = GorusShapes,
        content = content
    )
}
