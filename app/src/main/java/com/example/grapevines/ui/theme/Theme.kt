package com.example.grapevines.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Palette = darkColorScheme(
    primary = Color(0xFFF7F7F7), onPrimary = Color(0xFF101010),
    background = Color(0xFF101010), onBackground = Color(0xFFF7F7F7),
    surface = Color(0xFF101010), onSurface = Color(0xFFF7F7F7),
    surfaceContainer = Color(0xFF1C1C1C), surfaceVariant = Color(0xFF303030),
    onSurfaceVariant = Color(0xFFAAAAAA), outline = Color(0xFF666666),
    outlineVariant = Color(0xFF303030)
)

@Composable
fun GrapevinesTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Palette, typography = Typography, content = content)
}
