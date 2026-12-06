package com.spamshield.mobile.ui.theme

import androidx.compose.material.MaterialTheme
import androidx.compose.material.Typography
import androidx.compose.material.darkColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Palette lifted from the SpamShield web dashboard (frontend/src/app/globals.css). */
object SsColors {
    val Background = Color(0xFF070B14)
    val Surface = Color(0xFF0E1627)
    val SurfaceHigh = Color(0xFF16213A)
    val Outline = Color(0xFF263552)
    val Cyan = Color(0xFF22D3EE)
    val OnSurface = Color(0xFFE6EDF7)
    val Muted = Color(0xFF8CA0BD)

    val Safe = Color(0xFF34D399)
    val Elevated = Color(0xFFF5A524)
    val High = Color(0xFFFB7C3C)
    val Critical = Color(0xFFF05252)
}

// Material 2 buttons default to wide letter spacing, which makes button labels wrap on narrow phones.
private val SsTypography = Typography(
    button = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, letterSpacing = 0.sp),
    caption = TextStyle(fontSize = 12.sp, letterSpacing = 0.sp),
)

private val DarkColors = darkColors(
    primary = SsColors.Cyan,
    primaryVariant = SsColors.Cyan,
    onPrimary = Color(0xFF031318),
    secondary = SsColors.Safe,
    background = SsColors.Background,
    onBackground = SsColors.OnSurface,
    surface = SsColors.Surface,
    onSurface = SsColors.OnSurface,
    error = SsColors.Critical,
)

@Composable
fun SpamShieldTheme(content: @Composable () -> Unit) {
    // The brand is dark-first, so we always use the dark scheme.
    MaterialTheme(colors = DarkColors, typography = SsTypography, content = content)
}

/** Maps the API's risk_level to a color. */
fun riskColor(level: String): Color = when (level) {
    "critical" -> SsColors.Critical
    "high" -> SsColors.High
    "elevated" -> SsColors.Elevated
    else -> SsColors.Safe
}

fun riskTitle(level: String): String = when (level) {
    "critical" -> "Critical risk"
    "high" -> "High risk"
    "elevated" -> "Suspicious"
    else -> "Looks safe"
}

fun severityColor(severity: String): Color = when (severity) {
    "high" -> SsColors.Critical
    "medium" -> SsColors.Elevated
    else -> SsColors.Cyan
}
