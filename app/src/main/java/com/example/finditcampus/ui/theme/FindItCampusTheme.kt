
package com.example.finditcampus.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val FindItLightColors = lightColorScheme(
    primary = AppColors.Secondary,
    onPrimary = AppColors.White,

    secondary = AppColors.TextSecondary,
    onSecondary = AppColors.White,

    background = AppColors.Background,
    onBackground = AppColors.TextPrimary,

    surface = AppColors.Surface,
    onSurface = AppColors.TextPrimary,

    outline = AppColors.Border
)

@Composable
fun FindItCampusTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FindItLightColors,
        content = content
    )
}
