package com.reelguard.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Calm Obsidian Design System for Pacehold.
 * Communicates trust, self-control, and quiet focus without neon glare.
 */
object RgColors {
    val Background = Color(0xFF0D1115)
    val Surface = Color(0xFF141A21)
    val SurfaceElevated = Color(0xFF1C242D)
    val SurfaceBorder = Color(0xFF26303B)

    val TextPrimary = Color(0xFFEBF0F2)
    val TextSecondary = Color(0xFF9AA7B2)
    val TextMuted = Color(0xFF687785)

    // Primary Sage-Teal (#6CC4AE)
    val AccentTeal = Color(0xFF6CC4AE)
    val AccentTealDim = Color(0xFF162C27)

    // Secondary Slate-Blue & Soft Sand
    val AccentBlue = Color(0xFF6FA3C7)
    val WarningAmber = Color(0xFFD99B43)
    val WarningAmberDim = Color(0xFF2C2214)

    // Warning / Limit Accent: Soft Terracotta-Rose (#D16B73)
    val DangerRose = Color(0xFFD16B73)
    val DangerRoseDim = Color(0xFF2F191C)

    val SuccessEmerald = Color(0xFF5DBB94)
    val PurpleSoft = Color(0xFFD9B47A) // Warm sand for trusted PIN & milestones
}

private val PaceholdDarkColorScheme = darkColorScheme(
    primary = RgColors.AccentTeal,
    onPrimary = RgColors.Background,
    primaryContainer = RgColors.AccentTealDim,
    onPrimaryContainer = RgColors.AccentTeal,
    secondary = RgColors.AccentBlue,
    onSecondary = RgColors.Background,
    background = RgColors.Background,
    onBackground = RgColors.TextPrimary,
    surface = RgColors.Surface,
    onSurface = RgColors.TextPrimary,
    surfaceVariant = RgColors.SurfaceElevated,
    onSurfaceVariant = RgColors.TextSecondary,
    outline = RgColors.SurfaceBorder,
    error = RgColors.DangerRose,
    onError = Color.White,
    errorContainer = RgColors.DangerRoseDim,
    onErrorContainer = RgColors.DangerRose
)

private val PaceholdTypography = Typography(
    displaySmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = "tnum",
        color = RgColors.TextPrimary
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 23.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.25).sp,
        fontFeatureSettings = "tnum",
        color = RgColors.TextPrimary
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontFeatureSettings = "tnum",
        color = RgColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        fontFeatureSettings = "tnum",
        color = RgColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = RgColors.TextSecondary
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        color = RgColors.TextMuted
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.15.sp,
        color = RgColors.TextPrimary
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.9.sp,
        color = RgColors.TextMuted
    )
)

@Composable
fun ReelGuardTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PaceholdDarkColorScheme,
        typography = PaceholdTypography,
        content = content
    )
}
