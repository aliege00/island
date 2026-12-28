package com.island.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Ada'nın düz renk paleti: siyah, gri, mavi ve koyu mavi.
 * Gradyen ve saydamlık geçişi kullanılmaz.
 */
object IslandColors {
    val Black = Color(0xFF000000)
    val Panel = Color(0xFF0E1218)
    val PanelRaised = Color(0xFF151B24)
    val DarkBlue = Color(0xFF0F2138)
    val IconWell = Color(0xFF17304F)
    val Blue = Color(0xFF3D8BFF)
    val Gray = Color(0xFF8B96A5)
    val LightGray = Color(0xFFE9EEF4)
    val Border = Color(0xFF28303C)
    val BorderStrong = Color(0xFF3A4452)
}

private val IslandColorScheme = darkColorScheme(
    primary = IslandColors.Blue,
    onPrimary = IslandColors.Black,
    background = IslandColors.Black,
    onBackground = IslandColors.LightGray,
    surface = IslandColors.Panel,
    onSurface = IslandColors.LightGray,
    surfaceVariant = IslandColors.DarkBlue,
    onSurfaceVariant = IslandColors.Gray,
    outline = IslandColors.Border,
)

@Composable
fun IslandTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = IslandColorScheme,
        content = content,
    )
}
