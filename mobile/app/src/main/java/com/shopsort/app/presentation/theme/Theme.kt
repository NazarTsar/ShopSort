package com.shopsort.app.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF2E5E4E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5E8DF),
    onPrimaryContainer = Color(0xFF0F2A21),
    secondary = Color(0xFF8A5A2B),
    secondaryContainer = Color(0xFFF4E3CF),
    background = Color(0xFFFBF8F3),
    surface = Color(0xFFFBF8F3),
    errorContainer = Color(0xFFFADAD5),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF9DCFBA),
    onPrimary = Color(0xFF0F2A21),
    primaryContainer = Color(0xFF1F4537),
    secondary = Color(0xFFE5BE93),
    secondaryContainer = Color(0xFF5A3C1D),
)

@Composable
fun ShopSortTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
