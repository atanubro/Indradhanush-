package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalUseDarkTheme

/**
 * Refined Frosted Glassmorphism surface tuned for Indradhanush Launcher.
 * Combines translucent Material You surface tinting with a subtle luminous glass rim.
 */
@Composable
fun FrostedGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    glassEnabled: Boolean = true,
    darkBackdrop: Boolean = LocalUseDarkTheme.current,
    alpha: Float = 0.78f,
    tonalElevation: Dp = 6.dp,
    prismAccentBorder: Boolean = false,
    tintColor: Color? = null,
    tintFraction: Float = 0.22f,
    accentBorderColors: List<Color>? = null,
    content: @Composable () -> Unit
) {
    val baseColor = if (glassEnabled) {
        if (darkBackdrop) {
            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = alpha.coerceIn(0.35f, 0.92f))
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = (alpha + 0.08f).coerceIn(0.45f, 0.94f))
        }
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }

    val containerColor = if (tintColor != null) {
        lerp(baseColor, tintColor.copy(alpha = baseColor.alpha), tintFraction.coerceIn(0f, 0.55f))
    } else {
        baseColor
    }

    val border = when {
        !accentBorderColors.isNullOrEmpty() && accentBorderColors.size >= 2 -> {
            BorderStroke(
                width = 1.1.dp,
                brush = Brush.linearGradient(colors = accentBorderColors)
            )
        }
        prismAccentBorder && glassEnabled -> {
            BorderStroke(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0x663B82F6),
                        Color(0x668B5CF6),
                        Color(0x55EC4899),
                        Color(0x55FB923C)
                    )
                )
            )
        }
        else -> {
            BorderStroke(
                width = 1.dp,
                color = if (darkBackdrop) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
            )
        }
    }

    Surface(
        modifier = modifier,
        shape = shape,
        color = containerColor,
        border = border,
        tonalElevation = tonalElevation,
        content = content
    )
}
