package com.nila.jarvis.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object NilaColors {
    val DeepObsidian = Color(0xFF040812)
    val HudSurface = Color(0xFF0A1224)
    val HudPanel = Color(0xFF0F1B33)
    val HudBorder = Color(0xFF1A3A5C)
    val ArcCyan = Color(0xFF00F0FF)
    val ElectricTeal = Color(0xFF00B8D9)
    val ReactorAmber = Color(0xFFFFB800)
    val CrimsonAlert = Color(0xFFFF3B5C)
    val EmeraldPulse = Color(0xFF00E699)
    val TextPrimary = Color(0xFFEAF6FF)
    val TextSecondary = Color(0xFF8AA8C7)
}

private val NilaDarkScheme = darkColorScheme(
    primary = NilaColors.ArcCyan,
    onPrimary = NilaColors.DeepObsidian,
    secondary = NilaColors.ElectricTeal,
    onSecondary = NilaColors.DeepObsidian,
    tertiary = NilaColors.ReactorAmber,
    background = NilaColors.DeepObsidian,
    onBackground = NilaColors.TextPrimary,
    surface = NilaColors.HudSurface,
    onSurface = NilaColors.TextPrimary,
    surfaceVariant = NilaColors.HudPanel,
    onSurfaceVariant = NilaColors.TextSecondary,
    outline = NilaColors.HudBorder,
    error = NilaColors.CrimsonAlert
)

private val NilaTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        letterSpacing = 2.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        letterSpacing = 0.5.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 1.sp
    )
)

@Composable
fun NilaJarvisTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NilaDarkScheme,
        typography = NilaTypography,
        content = content
    )
}
