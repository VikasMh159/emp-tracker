package com.ept.tracker.presentation.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object EptColors {
    val Primary = Color(0xFF2563EB)
    val PrimaryLight = Color(0xFF93C5FD)
    val PrimaryDark = Color(0xFF1E3A8A)
    val OnPrimary = Color.White

    val Secondary = Color(0xFF0F766E)
    val SecondaryLight = Color(0xFF5EEAD4)
    val SecondaryDark = Color(0xFF115E59)
    val OnSecondary = Color.White

    val BackgroundLight = Color(0xFFF8FAFC)
    val BackgroundDark = Color(0xFF0F172A)
    val SurfaceLight = Color(0xFFFFFFFF)
    val SurfaceDark = Color(0xFF111827)
    val SurfaceVariantLight = Color(0xFFF1F5F9)
    val SurfaceVariantDark = Color(0xFF1E293B)
    val OutlineLight = Color(0xFFE2E8F0)
    val OutlineDark = Color(0xFF334155)
    val OnSurfaceLight = Color(0xFF0F172A)
    val OnSurfaceDark = Color(0xFFE2E8F0)
    val OnSurfaceVariantLight = Color(0xFF64748B)
    val OnSurfaceVariantDark = Color(0xFF94A3B8)

    val Error = Color(0xFFDC2626)
    val OnError = Color.White

    val PriorityLow = Color(0xFF0F9D58)
    val PriorityMedium = Color(0xFFF59E0B)
    val PriorityHigh = Color(0xFFEF4444)

    val StatusPending = Color(0xFF64748B)
    val StatusInProgress = Color(0xFF2563EB)
    val StatusCompleted = Color(0xFF059669)
    val StatusReviewed = Color(0xFF0F766E)

    val RatingExcellent = Color(0xFF0F9D58)
    val RatingGood = Color(0xFF34A853)
    val RatingAverage = Color(0xFFF59E0B)
    val RatingPoor = Color(0xFFFB7185)
    val RatingVeryPoor = Color(0xFFEF4444)

    fun ratingColor(rating: Float): Color = when {
        rating >= 4.5f -> RatingExcellent
        rating >= 3.5f -> RatingGood
        rating >= 2.5f -> RatingAverage
        rating >= 1.5f -> RatingPoor
        else -> RatingVeryPoor
    }
}

private val LightColorScheme = lightColorScheme(
    primary = EptColors.Primary,
    onPrimary = EptColors.OnPrimary,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF172554),
    secondary = EptColors.Secondary,
    onSecondary = EptColors.OnSecondary,
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF134E4A),
    tertiary = Color(0xFF334155),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE2E8F0),
    onTertiaryContainer = Color(0xFF1E293B),
    error = EptColors.Error,
    onError = EptColors.OnError,
    errorContainer = Color(0xFFFFE1DE),
    onErrorContainer = Color(0xFF601410),
    background = EptColors.BackgroundLight,
    onBackground = EptColors.OnSurfaceLight,
    surface = EptColors.SurfaceLight,
    onSurface = EptColors.OnSurfaceLight,
    surfaceVariant = EptColors.SurfaceVariantLight,
    onSurfaceVariant = EptColors.OnSurfaceVariantLight,
    outline = EptColors.OutlineLight,
    outlineVariant = Color(0xFFF1F5F9)
)

private val DarkColorScheme = darkColorScheme(
    primary = EptColors.PrimaryLight,
    onPrimary = Color(0xFF0E245D),
    primaryContainer = EptColors.PrimaryDark,
    onPrimaryContainer = Color(0xFFDCE7FF),
    secondary = EptColors.SecondaryLight,
    onSecondary = Color(0xFF083D37),
    secondaryContainer = EptColors.SecondaryDark,
    onSecondaryContainer = Color(0xFFD4F4EE),
    tertiary = Color(0xFFCBD5E1),
    onTertiary = Color(0xFF0F172A),
    tertiaryContainer = Color(0xFF334155),
    onTertiaryContainer = Color(0xFFE2E8F0),
    error = Color(0xFFFF8B82),
    onError = Color(0xFF690B0A),
    errorContainer = Color(0xFF8B1F1E),
    onErrorContainer = Color(0xFFFFDAD6),
    background = EptColors.BackgroundDark,
    onBackground = EptColors.OnSurfaceDark,
    surface = EptColors.SurfaceDark,
    onSurface = EptColors.OnSurfaceDark,
    surfaceVariant = EptColors.SurfaceVariantDark,
    onSurfaceVariant = EptColors.OnSurfaceVariantDark,
    outline = EptColors.OutlineDark,
    outlineVariant = Color(0xFF25324E)
)

private val AppFontFamily = FontFamily.SansSerif

val EptTypography = Typography(
    displaySmall = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 40.sp),
    headlineLarge = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp),
    headlineMedium = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp),
    headlineSmall = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),
    titleSmall = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 18.sp),
    labelSmall = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp)
)

private val EptShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(20.dp)
)

@Composable
fun EptTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = EptTypography,
        shapes = EptShapes,
        content = content
    )
}
