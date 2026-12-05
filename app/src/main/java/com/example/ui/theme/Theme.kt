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
import com.rarekeyboard.model.ThemeBrightnessMode

private val RareDarkColorScheme = darkColorScheme(
    primary = RareCyan,
    onPrimary = RareMidnight,
    primaryContainer = RareSurfaceElevated,
    onPrimaryContainer = RareCyan,
    secondary = RareAzure,
    onSecondary = RareMidnight,
    secondaryContainer = Color(0xFF15346E),
    onSecondaryContainer = Color(0xFFD0EAFF),
    tertiary = RareAmber,
    onTertiary = RareMidnight,
    background = RareMidnight,
    onBackground = Color(0xFFF1F5FF),
    surface = RareSurfaceDark,
    onSurface = Color(0xFFF1F5FF),
    surfaceVariant = RareSurfaceElevated,
    onSurfaceVariant = Color(0xFFB3C4E6),
    outline = Color(0xFF2B4888),
    error = RareCoral,
    onError = Color.White
)

private val RareLightColorScheme = lightColorScheme(
    primary = RareNavyDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5E6FF),
    onPrimaryContainer = RareNavyDeep,
    secondary = RareCyanDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFFBF2),
    onSecondaryContainer = Color(0xFF003B32),
    tertiary = RareAzure,
    onTertiary = Color.White,
    background = RareLightBg,
    onBackground = RareLightOnBg,
    surface = RareLightSurface,
    onSurface = RareLightOnBg,
    surfaceVariant = RareLightSurfaceVariant,
    onSurfaceVariant = Color(0xFF3E5078),
    outline = Color(0xFFB5C6E6),
    error = Color(0xFFD32F2F),
    onError = Color.White
)

val RareShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RareKeyboardTheme(
    brightnessMode: ThemeBrightnessMode = ThemeBrightnessMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (brightnessMode) {
        ThemeBrightnessMode.DARK -> true
        ThemeBrightnessMode.LIGHT -> false
        ThemeBrightnessMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (isDark) RareDarkColorScheme else RareLightColorScheme,
        typography = Typography,
        shapes = RareShapes,
        content = content
    )
}
