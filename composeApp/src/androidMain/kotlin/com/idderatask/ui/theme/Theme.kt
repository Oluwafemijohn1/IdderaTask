package com.idderatask.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val LightColorScheme = androidx.compose.material3.lightColorScheme(
    primary = Color(0xFF1B5E5B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFB9ECE5),
    onPrimaryContainer = Color(0xFF00201E),
    secondary = Color(0xFF5B6473),
    secondaryContainer = Color(0xFFDFE6F9),
    background = Color(0xFFF6F8FB),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE8EEF4),
    outline = Color(0xFF70818A),
    error = Color(0xFFB3261E),
)

@Composable
fun IdderaTheme(
    largerText: Boolean,
    content: @Composable () -> Unit,
) {
    val scale = if (largerText) 1.12f else 1f
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = appTypography(scale),
        content = content,
    )
}

private fun appTypography(scale: Float): Typography {
    return Typography(
        headlineLarge = TextStyle(
            fontSize = 32.sp * scale,
            lineHeight = 38.sp * scale,
            fontWeight = FontWeight.Bold,
        ),
        headlineMedium = TextStyle(
            fontSize = 26.sp * scale,
            lineHeight = 32.sp * scale,
            fontWeight = FontWeight.SemiBold,
        ),
        titleLarge = TextStyle(
            fontSize = 20.sp * scale,
            lineHeight = 26.sp * scale,
            fontWeight = FontWeight.SemiBold,
        ),
        titleMedium = TextStyle(
            fontSize = 16.sp * scale,
            lineHeight = 22.sp * scale,
            fontWeight = FontWeight.Medium,
        ),
        bodyLarge = TextStyle(
            fontSize = 16.sp * scale,
            lineHeight = 24.sp * scale,
        ),
        bodyMedium = TextStyle(
            fontSize = 14.sp * scale,
            lineHeight = 21.sp * scale,
        ),
        labelLarge = TextStyle(
            fontSize = 14.sp * scale,
            lineHeight = 20.sp * scale,
            fontWeight = FontWeight.SemiBold,
        ),
    )
}
