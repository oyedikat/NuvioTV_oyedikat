package com.nuvio.tv.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.theme.PosterAccentController

/**
 * Soft light in the current accent colour, like the glow a screen throws into a dark
 * room. Fades between colours when the accent follows a new poster. Draws nothing
 * while "accent from poster" is off.
 */
@Composable
fun AmbientAccentGlow(
    modifier: Modifier = Modifier,
    intensity: Float = 1f
) {
    val enabled by PosterAccentController.enabled.collectAsState()
    val lightMode by com.nuvio.tv.ui.theme.UiEffects.lightMode.collectAsState()
    if (!enabled || lightMode) return
    val accent by animateColorAsState(
        targetValue = NuvioTheme.colors.Secondary,
        animationSpec = tween(durationMillis = 250),
        label = "ambientAccent"
    )
    Box(
        modifier = modifier.drawBehind {
            val w = size.width
            val h = size.height
            // Wide pool of light under the rows.
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.26f * intensity), Color.Transparent),
                    center = Offset(w * 0.32f, h * 1.05f),
                    radius = w * 0.62f
                )
            )
            // Faint echo in the upper right corner.
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.14f * intensity), Color.Transparent),
                    center = Offset(w * 0.95f, h * 0.05f),
                    radius = w * 0.42f
                )
            )
        }
    )
}
