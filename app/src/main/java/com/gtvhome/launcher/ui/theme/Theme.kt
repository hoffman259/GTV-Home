package com.gtvhome.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val GtvDarkColorScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF082F49),
    secondary = Color(0xFF7DD3FC),
    onSecondary = Color(0xFF0C4A6E),
    background = Color(0xFF060A12),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xCC0F172A),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xB31E293B),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0x4DFFFFFF)
)

@Composable
fun GtvHomeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GtvDarkColorScheme,
        content = content
    )
}
