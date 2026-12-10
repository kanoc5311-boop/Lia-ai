package com.Lia.assistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object LiaColors {
    val Night = Color(0xFF14123A)
    val NightRaised = Color(0xFF211E52)
    val Pearl = Color(0xFFF4F1FF)
    val Marigold = Color(0xFFF5A623)
    val MarigoldDeep = Color(0xFF8A5600)
}

object Spacing {
    val small = 8.dp
    val medium = 16.dp
}

private val dark = darkColorScheme(
    primary = LiaColors.Marigold,
    onPrimary = LiaColors.Night,
    background = LiaColors.Night,
    onBackground = LiaColors.Pearl,
    surface = LiaColors.Night,
    onSurface = LiaColors.Pearl,
    surfaceVariant = LiaColors.NightRaised,
    secondaryContainer = LiaColors.NightRaised,
    onSecondaryContainer = LiaColors.Pearl,
)

private val light = lightColorScheme(
    primary = LiaColors.MarigoldDeep,
    onPrimary = Color.White,
    background = LiaColors.Pearl,
    onBackground = LiaColors.Night,
    surface = LiaColors.Pearl,
    onSurface = LiaColors.Night,
)

@Composable
fun LiaTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) dark else light, content = content)
}
