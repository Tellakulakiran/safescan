package com.safescan.medicalid.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object SafeScanColors {
    val BgDeep = Color(0xFF070D18)
    val BgSurface = Color(0xFF0F172A)
    val BgCard = Color(0xFF141E33)
    val BgInput = Color(0xFF1E293B)
    val BorderSubtle = Color(0x1FFFFFFF)
    val BorderCyan = Color(0x5500D5EC)

    val Cyan = Color(0xFF00D5EC)
    val CyanDark = Color(0xFF0098A6)
    val Red = Color(0xFFE8302A)
    val RedDark = Color(0xFFDC2626)
    val RedSoft = Color(0x28DC2626)
    val Emerald = Color(0xFF10B981)
    val EmeraldSoft = Color(0x2410B981)
    val Amber = Color(0xFFF59E0B)
    val AmberSoft = Color(0x24F59E0B)
    val Blue = Color(0xFF3B82F6)
    val Purple = Color(0xFFC084FC)

    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFB6C2D2)
    val TextMuted = Color(0xFF7D8FA3)
}

private val SafeScanDarkScheme = darkColorScheme(
    primary = SafeScanColors.Cyan,
    onPrimary = SafeScanColors.BgDeep,
    secondary = SafeScanColors.Red,
    onSecondary = Color.White,
    background = SafeScanColors.BgDeep,
    onBackground = SafeScanColors.TextPrimary,
    surface = SafeScanColors.BgSurface,
    onSurface = SafeScanColors.TextPrimary,
    surfaceVariant = SafeScanColors.BgCard,
    onSurfaceVariant = SafeScanColors.TextSecondary,
    error = SafeScanColors.Red,
    outline = SafeScanColors.BorderSubtle
)

private val SafeScanTypography = Typography(
    headlineLarge = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 21.sp, fontWeight = FontWeight.ExtraBold),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, lineHeight = 19.sp),
    labelMedium = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp)
)

@Composable
fun SafeScanTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SafeScanDarkScheme,
        typography = SafeScanTypography,
        content = content
    )
}
