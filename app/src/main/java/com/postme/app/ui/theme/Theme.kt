package com.postme.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object PostMeColors {
    val Canvas = Color(0xFFFFFFFF)
    val White = Color(0xFFFFFFFF)
    val SurfaceSubtle = Color(0xFFF5F6F8)
    val NavBarDark = Color(0xFF1C1C1E)
    val Black = Color(0xFF1A1A1E)
    val Muted = Color(0xFF8E8E93)
    val Hairline = Color(0xFFEFEFF2)

    val Coral = Color(0xFFF25C2A)
    val CoralSoft = Color(0xFFFFF0EB)
    val CoralBorder = Color(0xFFF7A991)

    val Amber = Color(0xFFF4C414)
    val Periwinkle = Color(0xFF6C8AE4)
    val Mint = Color(0xFF3CD070)
    val ElectricBlue = Color(0xFF2575FC)

    val ErrorRed = Color(0xFFD93025)
    val ErrorSoft = Color(0xFFFDECEA)
    val SuccessGreen = Color(0xFF1E8E3E)
    val SuccessSoft = Color(0xFFE6F4EA)
}

private val PostMeColorScheme = lightColorScheme(
    primary = PostMeColors.Coral,
    onPrimary = PostMeColors.White,
    primaryContainer = PostMeColors.CoralSoft,
    onPrimaryContainer = PostMeColors.Black,
    secondary = PostMeColors.Black,
    onSecondary = PostMeColors.White,
    secondaryContainer = PostMeColors.SurfaceSubtle,
    onSecondaryContainer = PostMeColors.Black,
    background = PostMeColors.Canvas,
    onBackground = PostMeColors.Black,
    surface = PostMeColors.White,
    onSurface = PostMeColors.Black,
    surfaceVariant = PostMeColors.SurfaceSubtle,
    onSurfaceVariant = PostMeColors.Muted,
    outline = PostMeColors.Hairline,
    outlineVariant = PostMeColors.Hairline,
    error = PostMeColors.ErrorRed,
    onError = PostMeColors.White,
    errorContainer = PostMeColors.ErrorSoft,
    onErrorContainer = PostMeColors.Black
)

private val PostMeTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 32.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.8).sp
    ),
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelMedium = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium
    ),
    labelSmall = TextStyle(
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium
    )
)

@Composable
fun PostMeTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PostMeColorScheme,
        typography = PostMeTypography,
        content = content
    )
}
