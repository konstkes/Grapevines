package com.example.grapevines.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.unit.sp
import com.example.grapevines.R

@OptIn(ExperimentalTextApi::class)
private val manrope = FontFamily(
    Font(R.font.manrope, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.manrope, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600)))
)
private val playfair = FontFamily(Font(R.font.playfairdisplay))

private fun style(size: Int, height: Int, bold: Boolean = false) = TextStyle(
    fontFamily = manrope, fontSize = size.sp, lineHeight = height.sp,
    fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal
)

val Typography = Typography(
    headlineLarge = style(32, 40).copy(fontFamily = playfair),
    titleLarge = style(22, 28, true),
    titleMedium = style(16, 24, true),
    bodyLarge = style(16, 24),
    bodyMedium = style(14, 20),
    bodySmall = style(12, 16),
    labelLarge = style(14, 20, true),
    labelMedium = style(12, 16, true)
)
