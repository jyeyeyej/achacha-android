package com.jyeyeyej.achacha.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val AchachaYellow = Color(0xFFFFC928)
val AchachaNavy = Color(0xFF16213B)
val AchachaBlue = Color(0xFF335BDB)
val AchachaSurface = Color(0xFFF7F8FC)

private val LightColors = lightColorScheme(
    primary = AchachaBlue,
    onPrimary = Color.White,
    secondary = AchachaYellow,
    onSecondary = AchachaNavy,
    background = AchachaSurface,
    surface = Color.White,
    onBackground = AchachaNavy,
    onSurface = AchachaNavy,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB5C4FF),
    secondary = AchachaYellow,
    background = Color(0xFF101522),
    surface = Color(0xFF182033),
)

@Composable
fun AchachaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
