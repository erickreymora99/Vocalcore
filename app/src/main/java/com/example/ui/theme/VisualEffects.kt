package com.example.ui.theme

import android.graphics.Bitmap
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Genera una micro-textura de papel determinista de 128x128 px en memoria (coste mínimo, sin PNGs pesados)
 * y la proyecta en mosaico sutil detrás del lienzo editorial.
 */
@Composable
fun rememberPaperGrainBrush(isDark: Boolean): ShaderBrush {
    return remember(isDark) {
        val size = 128
        val pixels = IntArray(size * size)
        var seed = 0x564F4341L
        val rgb = if (isDark) 0x00F2ECE2 else 0x001D1A16
        for (i in pixels.indices) {
            seed = (seed * 1664525L + 1013904223L) and 0xFFFFFFFFL
            val n = ((seed shr 16) and 0xFFL).toInt()
            // ~2.5% - 3.5% de opacidad en granos dispersos para tacto de papel sin ensuciar lectura
            val alpha = when {
                n < 145 -> 0
                n < 215 -> if (isDark) 4 else 5
                else -> if (isDark) 7 else 9
            }
            pixels[i] = (alpha shl 24) or rgb
        }
        val bmp = Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
        ShaderBrush(ImageShader(bmp.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
    }
}

fun Modifier.paperGrainBackground(isDark: Boolean): Modifier = composed {
    val grainBrush = rememberPaperGrainBrush(isDark)
    drawBehind {
        drawRect(brush = grainBrush)
    }
}

/**
 * Borde con iluminación direccional sutil (luz cenital sobre superficie elevada).
 */
@Composable
fun directionalBorder(
    accentColor: Color? = null,
    width: Dp = 1.dp
): BorderStroke {
    val ext = LocalVocalCorColors.current
    val topHighlight = when {
        accentColor != null -> accentColor.copy(alpha = 0.85f)
        ext.isDark -> Color.White.copy(alpha = 0.13f)
        else -> Color.White.copy(alpha = 0.80f)
    }
    val bottomEdge = accentColor?.copy(alpha = 0.35f) ?: ext.lineSubtle
    return BorderStroke(
        width = width,
        brush = Brush.verticalGradient(listOf(topHighlight, bottomEdge))
    )
}

/**
 * Compresión elástica sutil al pulsar elementos interactivos sin interferir con clicks o long-clicks.
 */
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.96f
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tactilePressScale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")
