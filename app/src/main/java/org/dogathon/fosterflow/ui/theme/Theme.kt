package org.dogathon.fosterflow.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Forest = Color(0xFF174B3A)
val Leaf = Color(0xFF2F7D5B)
val Mint = Color(0xFFCDEBDD)
val Cream = Color(0xFFFFF9F0)
val Amber = Color(0xFFF2B84B)
val Coral = Color(0xFFE66A50)
val Ink = Color(0xFF17231F)

private val LightColors = lightColorScheme(
    primary = Forest,
    onPrimary = Color.White,
    primaryContainer = Mint,
    onPrimaryContainer = Forest,
    secondary = Leaf,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2F4EA),
    tertiary = Amber,
    onTertiary = Ink,
    error = Coral,
    background = Cream,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    outline = Color(0xFF718078),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9DD7BA),
    primaryContainer = Forest,
    secondary = Color(0xFF9DD7BA),
    tertiary = Amber,
)

@Composable
fun FosterFlowTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = MaterialTheme.typography,
        content = content,
    )
}
