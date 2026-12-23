package com.roguetrader.companion.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class RtExtendedColors(
    val gold: Color,
    val emerald: Color,
    val crimson: Color,
    val warpViolet: Color,
    val voidBlue: Color,
    val cardBorder: Color,
    val subtleSurface: Color
)

val LocalRtColors = staticCompositionLocalOf {
    RtExtendedColors(
        gold = Color(0xFFD4A843),
        emerald = Color(0xFF3F9E72),
        crimson = Color(0xFFE05252),
        warpViolet = Color(0xFFA78BFA),
        voidBlue = Color(0xFF5BA0E0),
        cardBorder = Color(0xFF282F3D),
        subtleSurface = Color(0xFF1B202C)
    )
}

private val DarkImperialColorScheme = darkColorScheme(
    primary = Color(0xFFD4A843),
    onPrimary = Color(0xFF15120A),
    primaryContainer = Color(0xFF2E2511),
    onPrimaryContainer = Color(0xFFF5DB92),
    secondary = Color(0xFF8B9BB4),
    onSecondary = Color(0xFF12161E),
    secondaryContainer = Color(0xFF222938),
    onSecondaryContainer = Color(0xFFD2DCEB),
    tertiary = Color(0xFFA78BFA),
    onTertiary = Color(0xFF1C1330),
    tertiaryContainer = Color(0xFF2B2145),
    onTertiaryContainer = Color(0xFFE4DAFF),
    background = Color(0xFF0B0D12),
    onBackground = Color(0xFFECE6D8),
    surface = Color(0xFF131720),
    onSurface = Color(0xFFECE6D8),
    surfaceVariant = Color(0xFF1B202C),
    onSurfaceVariant = Color(0xFFA09A8E),
    outline = Color(0xFF2B3242),
    error = Color(0xFFE05252),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFF3B1517),
    onErrorContainer = Color(0xFFFFB4B4)
)

private val LightParchmentColorScheme = lightColorScheme(
    primary = Color(0xFF8C6413),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF1E0B6),
    onPrimaryContainer = Color(0xFF3E2B03),
    secondary = Color(0xFF4E5B6E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE2E6EC),
    onSecondaryContainer = Color(0xFF1F2733),
    tertiary = Color(0xFF633FA4),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFEAE0FA),
    onTertiaryContainer = Color(0xFF2E1757),
    background = Color(0xFFF4EEE0),
    onBackground = Color(0xFF1E1A15),
    surface = Color(0xFFFBF8F0),
    onSurface = Color(0xFF1E1A15),
    surfaceVariant = Color(0xFFEAE0CB),
    onSurfaceVariant = Color(0xFF5D5446),
    outline = Color(0xFFD2C5AA),
    error = Color(0xFFA62626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DADA),
    onErrorContainer = Color(0xFF5C0F0F)
)

private val DarkExtended = RtExtendedColors(
    gold = Color(0xFFD4A843),
    emerald = Color(0xFF3F9E72),
    crimson = Color(0xFFE05252),
    warpViolet = Color(0xFFA78BFA),
    voidBlue = Color(0xFF5BA0E0),
    cardBorder = Color(0xFF282F3D),
    subtleSurface = Color(0xFF1B202C)
)

private val LightExtended = RtExtendedColors(
    gold = Color(0xFF8C6413),
    emerald = Color(0xFF22734E),
    crimson = Color(0xFFA62626),
    warpViolet = Color(0xFF633FA4),
    voidBlue = Color(0xFF26629E),
    cardBorder = Color(0xFFD6C9AE),
    subtleSurface = Color(0xFFEFE6D2)
)

private val RtTypography = Typography(
    displayMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 44.sp,
        lineHeight = 50.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun RogueTraderTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkImperialColorScheme else LightParchmentColorScheme
    val extended = if (darkTheme) DarkExtended else LightExtended

    CompositionLocalProvider(LocalRtColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RtTypography,
            content = content
        )
    }
}
