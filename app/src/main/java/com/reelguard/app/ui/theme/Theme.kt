package com.reelguard.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object RgColors {
    val Background = Color(0xFF0A0D12)
    val Surface = Color(0xFF121720)
    val SurfaceElevated = Color(0xFF18202D)
    val SurfaceBorder = Color(0xFF232E40)

    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)

    val AccentTeal = Color(0xFF2DD4BF)
    val AccentTealDim = Color(0xFF134E4A)
    val AccentBlue = Color(0xFF38BDF8)
    val WarningAmber = Color(0xFFF59E0B)
    val WarningAmberDim = Color(0xFF451A03)
    val DangerRose = Color(0xFFF43F5E)
    val DangerRoseDim = Color(0xFF4C0519)
    val SuccessEmerald = Color(0xFF34D399)
    val PurpleSoft = Color(0xFFA78BFA)
}

private val ReelGuardDarkColorScheme = darkColorScheme(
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

private val ReelGuardTypography = Typography(
    displaySmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.5).sp,
        color = RgColors.TextPrimary
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp,
        color = RgColors.TextPrimary
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        color = RgColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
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
        lineHeight = 16.sp,
        color = RgColors.TextMuted
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp,
        color = RgColors.TextPrimary
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.0.sp,
        color = RgColors.TextMuted
    )
)

@Composable
fun ReelGuardTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ReelGuardDarkColorScheme,
        typography = ReelGuardTypography,
        content = content
    )
}
