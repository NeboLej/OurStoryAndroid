package com.nebo.ourstory.Extensions

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.toArgb
import java.util.Locale

private fun displayP3(r: Int, g: Int, b: Int) =
    Color(r / 255f, g / 255f, b / 255f, 1f, ColorSpaces.DisplayP3)

@Immutable
class OurStoryColors(dark: Boolean) {
    val backgroundFill = if (dark) displayP3(41, 42, 47) else displayP3(239, 235, 226)
    val myPrimatyMulticolor = if (dark) displayP3(182, 214, 191) else displayP3(82, 111, 89)
    val textMulticolor = if (dark) Color(0xFFFEFFFF) else Color.Black
    val myPrimaryColor = Color(0xFFB6D6BF)
    val myAccentColor1 = Color(0xFFCC6759)
    val myAccentColor2 = Color(0xFFACA6F8)
    val titleDarkColor = Color.Black
    val descriptionDarkColor = Color(0xFF827C7C)

    val placeholder = Color(0xFFA39E93)
    val calendarCell = Color(0xFF767680).copy(alpha = 0.3f)
    val temporaryFriend = Color(0xFFAAAAAA)
    val memoryStar = Color(1f, 0.84f, 0.58f)
}

val Color.Companion.pickerColors: List<Color> get() = profileColors

private val profileColors = listOf(
    Color(0xFFFF3B30), Color(0xFFFF7A00), Color(0xFFFFD60A), Color(0xFFA8E600),
    Color(0xFF00D084), Color(0xFF00D9C0), Color(0xFFFF4FD8), Color(0xFFFF69B4),
    Color(0xFFB44AFF), Color(0xFF3563FF)
)

fun Color.Companion.fromHex(hex: String): Color {
    val digits = hex.trim { !it.isLetterOrDigit() }
    val rgb = if (digits.length == 3) digits.map { "$it$it" }.joinToString("") else digits
    val value = rgb.toLongOrNull(16) ?: return Color.Transparent
    return when (rgb.length) {
        6 -> Color(0xFF000000L or value)
        8 -> Color(value)
        else -> Color.Transparent
    }
}

// Swift accepts AARRGGBB on input but writes RRGGBBAA for translucent colors.
fun Color.toHex(): String {
    val argb = toArgb()
    val rgb = String.format(Locale.ROOT, "%06X", argb and 0xFFFFFF)
    val alpha = argb ushr 24
    return if (alpha == 255) rgb else rgb + String.format(Locale.ROOT, "%02X", alpha)
}
