package com.cdlmaster.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

val CloudBlue = Color(0xFF1A73E8)
val CloudBlueDark = Color(0xFF0D47A1)
val CloudBlueContainerLight = Color(0xFFDCE9FE)
val CloudBlueOnContainerLight = Color(0xFF082D63)

val CloudBlueNight = Color(0xFF8AB4F8)
val CloudBlueOnPrimaryNight = Color(0xFF062E6F)
val CloudBlueContainerNight = Color(0xFF123B7A)
val CloudBlueOnContainerNight = Color(0xFFD2E3FC)

val CloudTeal = Color(0xFF00897B)
val CloudTealContainerLight = Color(0xFFCDEEE9)
val CloudTealOnContainerLight = Color(0xFF003730)
val CloudTealNight = Color(0xFF64D8CB)
val CloudTealContainerNight = Color(0xFF004D45)
val CloudTealOnContainerNight = Color(0xFFBFF0EA)

val CloudPurple = Color(0xFF7B1FA2)
val CloudAmber = Color(0xFFF9AB00)
val CloudOrange = Color(0xFFE65100)
val CloudGreen = Color(0xFF2E7D32)
val CloudGreenNight = Color(0xFF81C995)
val CloudRed = Color(0xFFC62828)
val CloudRedNight = Color(0xFFF28B82)

val LightBackground = Color(0xFFF6F8FC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE9EEF6)
val LightSurfaceContainerLow = Color(0xFFF2F5FA)
val LightSurfaceContainerHigh = Color(0xFFE3E9F3)
val LightOnBackground = Color(0xFF171C24)
val LightOnSurfaceVariant = Color(0xFF495364)
val LightOutline = Color(0xFF758093)
val LightOutlineVariant = Color(0xFFD2DAE6)

val DarkBackground = Color(0xFF101318)
val DarkSurface = Color(0xFF181C23)
val DarkSurfaceVariant = Color(0xFF262C36)
val DarkSurfaceContainerLow = Color(0xFF151920)
val DarkSurfaceContainerHigh = Color(0xFF232933)
val DarkOnBackground = Color(0xFFE6EBF3)
val DarkOnSurfaceVariant = Color(0xFFB3BCCB)
val DarkOutline = Color(0xFF7D8798)
val DarkOutlineVariant = Color(0xFF333B48)

fun sectionColor(hex: String): Color {
    val cleaned = hex.trim().removePrefix("#")
    val parsed = when (cleaned.length) {
        6 -> cleaned.toLongOrNull(16)?.or(0xFF000000L)
        8 -> cleaned.toLongOrNull(16)
        else -> null
    }
    return if (parsed != null) Color(parsed) else CloudBlue
}

fun readableAccentColor(base: Color, isDark: Boolean): Color {
    if (!isDark) return base
    return if (base.luminance() < 0.25f) {
        lerp(base, Color.White, 0.50f)
    } else {
        base
    }
}

fun readableSectionColor(hex: String, isDark: Boolean): Color =
    readableAccentColor(sectionColor(hex), isDark)
