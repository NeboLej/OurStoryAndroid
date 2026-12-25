package com.nebo.ourstory.Resources.Font

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font as ResourceFont
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.nebo.ourstory.R

val Lora = FontFamily(
    ResourceFont(R.font.lora_regular),
    ResourceFont(R.font.lora_italic, FontWeight.Normal, FontStyle.Italic),
    ResourceFont(R.font.lora_medium, FontWeight.Medium),
    ResourceFont(R.font.lora_medium_italic, FontWeight.Medium, FontStyle.Italic),
    ResourceFont(R.font.lora_semibold, FontWeight.SemiBold),
    ResourceFont(R.font.lora_semibold_italic, FontWeight.SemiBold, FontStyle.Italic),
    ResourceFont(R.font.lora_bold, FontWeight.Bold),
    ResourceFont(R.font.lora_bold_italic, FontWeight.Bold, FontStyle.Italic)
)

object Font {
    private fun lora(size: Number, weight: FontWeight, style: FontStyle = FontStyle.Normal) =
        TextStyle(fontFamily = Lora, fontSize = size.toFloat().sp, fontWeight = weight, fontStyle = style)

    fun myRegular(size: Number) = lora(size, FontWeight.Normal)
    fun myItalic(size: Number) = lora(size, FontWeight.Normal, FontStyle.Italic)
    fun myMedium(size: Number) = lora(size, FontWeight.Medium)
    fun myMediumItalic(size: Number) = lora(size, FontWeight.Medium, FontStyle.Italic)
    fun mySemiBold(size: Number) = lora(size, FontWeight.SemiBold)
    fun mySemiBoldItalic(size: Number) = lora(size, FontWeight.SemiBold, FontStyle.Italic)
    fun myBold(size: Number) = lora(size, FontWeight.Bold)
    fun myBoldItalic(size: Number) = lora(size, FontWeight.Bold, FontStyle.Italic)
}

private val defaults = Typography()
val ourStoryTypography = with(defaults) {
    Typography(
        displayLarge = displayLarge.copy(fontFamily = Lora),
        displayMedium = displayMedium.copy(fontFamily = Lora),
        displaySmall = displaySmall.copy(fontFamily = Lora),
        headlineLarge = headlineLarge.copy(fontFamily = Lora),
        headlineMedium = headlineMedium.copy(fontFamily = Lora),
        headlineSmall = headlineSmall.copy(fontFamily = Lora),
        titleLarge = titleLarge.copy(fontFamily = Lora),
        titleMedium = titleMedium.copy(fontFamily = Lora),
        titleSmall = titleSmall.copy(fontFamily = Lora),
        bodyLarge = bodyLarge.copy(fontFamily = Lora),
        bodyMedium = bodyMedium.copy(fontFamily = Lora),
        bodySmall = bodySmall.copy(fontFamily = Lora),
        labelLarge = labelLarge.copy(fontFamily = Lora),
        labelMedium = labelMedium.copy(fontFamily = Lora),
        labelSmall = labelSmall.copy(fontFamily = Lora)
    )
}
