package com.drinkbird.nexttram.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import com.drinkbird.nexttram.domain.Line

/** The amber of the displays at the stops. */
val Amber = Color(0xFFFFB300)

// Light enough to read on black.
val Line.color get() = if (this == Line.RED) Color(0xFFFF6B6B) else Color(0xFF5FD38D)

private val WatchColors = ColorScheme(
    primary = Amber,
    primaryDim = Color(0xFFE09E00),
    primaryContainer = Color(0xFF4A3500),
    onPrimary = Color.Black,
    onPrimaryContainer = Color(0xFFFFDF9E),
)

@Composable
fun WatchTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = WatchColors, content = content)
}
