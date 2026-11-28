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
    val White = Color(0xFFFFFFFF)
    val SurfaceSubtle = Color(0xFFFAFAFA)
    val Black = Color(0xFF111111)
    val Muted = Color(0xFF52525B)
    val Hairline = Color(0xFFE4E4E7)
    val Yellow = Color(0xFFFFD400)
    val YellowSoft = Color(0xFFFFF6C2)
    val ErrorRed = Color(0xFFD32F2F)
    val ErrorSoft = Color(0xFFFFEBEE)
    val SuccessGreen = Color(0xFF1B5E20)
    val SuccessSoft = Color(0xFFE8F5E9)
}

private val PostMeColorScheme = lightColorScheme(
    primary = PostMeColors.Yellow,
    onPrimary = PostMeColors.Black,
    primaryContainer = PostMeColors.YellowSoft,
    onPrimaryContainer = PostMeColors.Black,
    secondary = PostMeColors.Black,
    onSecondary = PostMeColors.White,
    secondaryContainer = PostMeColors.YellowSoft,
    onSecondaryContainer = PostMeColors.Black,
    background = PostMeColors.White,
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
    headlineSmall = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold,
        color = PostMeColors.Black,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        color = PostMeColors.Black
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        color = PostMeColors.Black
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        color = PostMeColors.Black,
        lineHeight = 18.sp
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        color = PostMeColors.Muted,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = PostMeColors.Black
    ),
    labelMedium = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        color = PostMeColors.Black
    ),
    labelSmall = TextStyle(
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
        color = PostMeColors.Black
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
