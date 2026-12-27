package com.pixelai.app.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Pure OLED Dark Studio Palette
val OledBlack = Color(0xFF05060A)
val StudioSurface = Color(0xFF0E1019)
val StudioCard = Color(0xFF151826)
val StudioBorder = Color(0xFF252A3F)
val ElectricPurple = Color(0xFF8B5CF6)
val VividViolet = Color(0xFFA855F7)
val CyberBlue = Color(0xFF3B82F6)
val SkyGlow = Color(0xFF60A5FA)
val NeonPink = Color(0xFFEC4899)
val SuccessMint = Color(0xFF34D399)
val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF94A3B8)

val PixelGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF7C3AED), Color(0xFF3B82F6))
)

val PixelGradientVibrant = Brush.linearGradient(
    colors = listOf(Color(0xFFA855F7), Color(0xFF6366F1), Color(0xFF38BDF8))
)

private val PixelDarkColorScheme = darkColorScheme(
    primary = ElectricPurple,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2E1065),
    onPrimaryContainer = Color(0xFFE9D5FF),
    secondary = CyberBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF172554),
    onSecondaryContainer = Color(0xFFBFDBFE),
    tertiary = NeonPink,
    background = OledBlack,
    onBackground = TextPrimary,
    surface = StudioSurface,
    onSurface = TextPrimary,
    surfaceVariant = StudioCard,
    onSurfaceVariant = TextSecondary,
    outline = StudioBorder,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

private val PixelTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 34.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.8).sp
    ),
    headlineLarge = TextStyle(
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontSize = 19.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelMedium = TextStyle(
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.Medium
    )
)

@Composable
fun PixelAiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PixelDarkColorScheme,
        typography = PixelTypography,
        content = content
    )
}
