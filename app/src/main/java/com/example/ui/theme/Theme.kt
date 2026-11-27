package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.ThemeMode

private val AcademyLightColorScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9E4F7),
    onPrimaryContainer = NavyDeep,
    secondary = SaffronPrimary,
    onSecondary = Color.White,
    secondaryContainer = SaffronContainerLight,
    onSecondaryContainer = Color(0xFF4A2000),
    tertiary = KhakiGold,
    onTertiary = NavyDeep,
    tertiaryContainer = KhakiSoft,
    onTertiaryContainer = KhakiDark,
    background = SurfaceLight,
    onBackground = TextPrimaryLight,
    surface = CardLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = TextSecondaryLight,
    error = CrimsonError,
    onError = Color.White,
    outline = Color(0xFFCBD5E1)
)

private val AcademyDarkColorScheme = darkColorScheme(
    primary = Color(0xFF7FA8FF),
    onPrimary = NavyDeep,
    primaryContainer = NavyElevated,
    onPrimaryContainer = Color(0xFFDCE7FF),
    secondary = SaffronSoft,
    onSecondary = NavyDeep,
    secondaryContainer = SaffronContainerDark,
    onSecondaryContainer = SaffronContainerLight,
    tertiary = KhakiGold,
    onTertiary = NavyDeep,
    tertiaryContainer = KhakiDark,
    onTertiaryContainer = KhakiSoft,
    background = SurfaceDark,
    onBackground = TextPrimaryDark,
    surface = CardDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextSecondaryDark,
    error = Color(0xFFF87171),
    onError = NavyDeep,
    outline = Color(0xFF2B4677)
)

val AcademyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AcademyTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) AcademyDarkColorScheme else AcademyLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AcademyTypography,
        shapes = AcademyShapes,
        content = content
    )
}
