package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = ZolaraPrimary,
    onPrimary = Color.White,
    primaryContainer = ZolaraPrimary100,
    onPrimaryContainer = ZolaraPrimaryDeep,
    secondary = ZolaraPrimaryDark,
    onSecondary = Color.White,
    secondaryContainer = ZolaraPrimary50,
    onSecondaryContainer = ZolaraPrimaryDeep,
    tertiary = ZolaraPrimaryLight,
    onTertiary = Color.White,
    background = ZolaraBackgroundLight,
    onBackground = ZolaraOnSurfaceLight,
    surface = ZolaraSurfaceLight,
    onSurface = ZolaraOnSurfaceLight,
    surfaceVariant = ZolaraSurfaceVariantLight,
    onSurfaceVariant = ZolaraOnSurfaceMutedLight,
    outline = ZolaraOutlineLight,
    outlineVariant = ZolaraOutlineLight,
    error = ZolaraErrorRed,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = ZolaraPrimaryLight,
    onPrimary = Color(0xFF1F0C47),
    primaryContainer = ZolaraPrimaryDeep,
    onPrimaryContainer = ZolaraPrimary100,
    secondary = ZolaraPrimary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF2E224D),
    onSecondaryContainer = ZolaraPrimary300,
    tertiary = ZolaraPrimary300,
    onTertiary = Color(0xFF1F0C47),
    background = ZolaraBackgroundDark,
    onBackground = ZolaraOnSurfaceDark,
    surface = ZolaraSurfaceDark,
    onSurface = ZolaraOnSurfaceDark,
    surfaceVariant = ZolaraSurfaceVariantDark,
    onSurfaceVariant = ZolaraOnSurfaceMutedDark,
    outline = ZolaraOutlineDark,
    outlineVariant = ZolaraOutlineDark,
    error = ZolaraErrorRed,
    onError = Color.White
)

val ZolaraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ZolaraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isArabic: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val typography = if (isArabic) ZolaraTypographyAr else ZolaraTypographyEn
    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = ZolaraShapes,
        content = content
    )
}
