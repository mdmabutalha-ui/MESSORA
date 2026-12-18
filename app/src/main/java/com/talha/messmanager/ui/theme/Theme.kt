package com.talha.messmanager.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

val DeepPurple = Color(0xFF4A148C)
val Violet = Color(0xFF7C4DFF)
val DarkNavy = Color(0xFF0B0A1F)
val SuccessGreen = Color(0xFF4CAF50)
val WarningOrange = Color(0xFFFF9800)
val ErrorRed = Color(0xFFF44336)
val TextSecondary = Color(0xFFB8B5C9)

private val DarkColors = darkColorScheme(
    primary = Violet, onPrimary = Color.White,
    secondary = DeepPurple, onSecondary = Color.White,
    background = DarkNavy, onBackground = Color.White,
    surface = Color(0xFF1B1038), onSurface = Color.White,
    onSurfaceVariant = TextSecondary,
    error = ErrorRed
)

private val LightColors = lightColorScheme(
    primary = DeepPurple, onPrimary = Color.White,
    secondary = Violet, onSecondary = Color.White,
    background = Color(0xFFF4F0FF), onBackground = Color(0xFF1A1033),
    surface = Color.White, onSurface = Color(0xFF1A1033),
    onSurfaceVariant = Color(0xFF5E5875),
    error = ErrorRed
)

@Composable
fun MessTheme(darkTheme: Boolean = true, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}

/** Purple gradient background - sob screen er pichone thakbe */
@Composable
fun MessBackground(content: @Composable BoxScope.() -> Unit) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val colors = if (dark) {
        listOf(DarkNavy, Color(0xFF1A0B3B), Color(0xFF2D1065))
    } else {
        listOf(Color(0xFFF4F0FF), Color(0xFFE6DBFF))
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors)),
        content = content
    )
}

/** Glassmorphism card: halka transparent + border */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val tint = MaterialTheme.colorScheme.onSurface
    var m = modifier
        .clip(shape)
        .background(
            Brush.linearGradient(listOf(tint.copy(alpha = 0.16f), tint.copy(alpha = 0.06f)))
        )
        .border(1.dp, tint.copy(alpha = 0.20f), shape)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Column(modifier = m.padding(16.dp), content = content)
}
