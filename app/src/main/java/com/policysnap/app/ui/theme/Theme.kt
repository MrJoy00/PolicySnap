package com.policysnap.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class PolicySnapColors(
    val canvas: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val heroGlow: Color,
    val successText: Color,
    val successBg: Color,
    val warningText: Color,
    val warningBg: Color,
    val errorText: Color,
    val errorBg: Color
)

private val LightExtraColors = PolicySnapColors(
    canvas = Color(0xFFF4F7F9),
    surface = Color(0xFFFFFFFF),
    surfaceMuted = Color(0xFFEEF3F6),
    border = Color(0xFFE1E8EE),
    textPrimary = Color(0xFF0E1B24),
    textSecondary = Color(0xFF5A6B7B),
    heroStart = Color(0xFF083A36),
    heroEnd = Color(0xFF0F5C56),
    heroGlow = Color(0xFF2DD4BF),
    successText = Color(0xFF157347),
    successBg = Color(0xFFE7F6EE),
    warningText = Color(0xFF9A5804),
    warningBg = Color(0xFFFFF3DC),
    errorText = Color(0xFFB4233C),
    errorBg = Color(0xFFFDECEE)
)

private val DarkExtraColors = PolicySnapColors(
    canvas = Color(0xFF0A1116),
    surface = Color(0xFF121C24),
    surfaceMuted = Color(0xFF1A2731),
    border = Color(0xFF243441),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF94A6B8),
    heroStart = Color(0xFF082E2C),
    heroEnd = Color(0xFF0D4A46),
    heroGlow = Color(0xFF2DD4BF),
    successText = Color(0xFF5FE09E),
    successBg = Color(0xFF102E21),
    warningText = Color(0xFFFCC96E),
    warningBg = Color(0xFF31240C),
    errorText = Color(0xFFFF8AA0),
    errorBg = Color(0xFF35131B)
)

val LocalPolicySnapColors = staticCompositionLocalOf { LightExtraColors }

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0D7C72),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDDF3F0),
    onPrimaryContainer = Color(0xFF063A35),
    secondary = Color(0xFF1F3B4D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE6EEF3),
    onSecondaryContainer = Color(0xFF132633),
    tertiary = Color(0xFF0F766E),
    background = Color(0xFFF4F7F9),
    onBackground = Color(0xFF0E1B24),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0E1B24),
    surfaceVariant = Color(0xFFEEF3F6),
    onSurfaceVariant = Color(0xFF5A6B7B),
    outline = Color(0xFFCBD5DF),
    outlineVariant = Color(0xFFE1E8EE),
    error = Color(0xFFB4233C),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFDECEE),
    onErrorContainer = Color(0xFF7A1426)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF35C4B6),
    onPrimary = Color(0xFF042B28),
    primaryContainer = Color(0xFF0E3D39),
    onPrimaryContainer = Color(0xFFB5F2EB),
    secondary = Color(0xFFA9C3D6),
    onSecondary = Color(0xFF132633),
    secondaryContainer = Color(0xFF1D303D),
    onSecondaryContainer = Color(0xFFD6E6F2),
    tertiary = Color(0xFF5EEAD4),
    background = Color(0xFF0A1116),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF121C24),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1A2731),
    onSurfaceVariant = Color(0xFF94A6B8),
    outline = Color(0xFF3A4C5C),
    outlineVariant = Color(0xFF243441),
    error = Color(0xFFFF8AA0),
    onError = Color(0xFF4F0918),
    errorContainer = Color(0xFF35131B),
    onErrorContainer = Color(0xFFFFC2CE)
)

private val AppTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.8).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.5.sp,
        lineHeight = 21.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.5.sp,
        lineHeight = 18.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun PolicySnapTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extraColors = if (darkTheme) DarkExtraColors else LightExtraColors

    CompositionLocalProvider(LocalPolicySnapColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}

object PolicySnapThemeTokens {
    val colors: PolicySnapColors
        @Composable get() = LocalPolicySnapColors.current
}
