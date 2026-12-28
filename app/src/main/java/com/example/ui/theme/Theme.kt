package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val ColorOutlineSubtle = androidx.compose.ui.graphics.Color(0xFF174E3D)

private val CartaColorScheme = darkColorScheme(
    primary = MoroccanGold,
    onPrimary = EmeraldDeep,
    primaryContainer = MoroccanGoldDim,
    onPrimaryContainer = IvoryText,
    secondary = ForestSuccess,
    onSecondary = EmeraldDeep,
    secondaryContainer = EmeraldCardSurface,
    onSecondaryContainer = IvoryText,
    tertiary = RoyalSapphire,
    onTertiary = IvoryText,
    background = EmeraldDeep,
    onBackground = IvoryText,
    surface = EmeraldNight,
    onSurface = IvoryText,
    surfaceVariant = EmeraldSalon,
    onSurfaceVariant = MutedSage,
    outline = EmeraldBorder,
    outlineVariant = ColorOutlineSubtle,
    error = TerracottaRed,
    onError = IvoryText
)

private val CartaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CartaMarocTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = CartaColorScheme,
            typography = CartaTypography,
            shapes = CartaShapes,
            content = content
        )
    }
}
