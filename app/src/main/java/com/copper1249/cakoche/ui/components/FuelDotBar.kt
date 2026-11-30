package com.copper1249.cakoche.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.copper1249.cakoche.ui.theme.Mono
import kotlin.math.abs

/**
 * 跃动油量条（对齐 iOS FuelDotBar）：密集小方块网格，点亮比例 = 油量，
 * 点亮区每列高度随机波动、密度随机闪烁，呈现均衡器式上下跃动效果。
 */
@Composable
fun FuelDotBar(
    progress: Double,
    modifier: Modifier = Modifier,
    rows: Int = 7,
    color: Color = Mono.paperInk,
    dim: Color = Mono.paperHair,
    height: Dp = 34.dp,
    tickInterval: Long = 140L
) {
    val frame by rememberTicker(tickInterval)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val sizePx = size
        val cellRaw = (sizePx.height / rows).toInt()
        val cell = cellRaw.toFloat().coerceAtLeast(1f)
        val gap = 1f
        val advance = cell + gap
        val cols = maxOf(8, ((sizePx.width + gap) / advance).toInt())
        val p = progress.coerceIn(0.0, 1.0)
        val litCols = (cols * p).toInt()
        for (c in 0 until cols) {
            val lit = c < litCols
            var jitter = 0
            if (lit) {
                val near = hash(c, 7, frame / 3) % 100
                if (near < 14) jitter = 1
                if (near < 4) jitter = 2
                if (litCols - c <= 2) jitter += hash(c, 11, frame) % 2
            }
            val litRows = maxOf(0, rows - jitter)
            for (r in 0 until rows) {
                val on: Boolean = if (!lit) {
                    false
                } else if (r >= litRows) {
                    hash(c, r, frame) % 100 < 22
                } else {
                    hash(c, r, frame) % 100 < 86
                }
                drawRoundRect(
                    color = if (on) color else dim,
                    topLeft = Offset(c * advance, r * advance),
                    size = Size(cell, cell),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(cell * 0.22f)
                )
            }
        }
    }
}

private fun hash(a: Int, b: Int, c: Int): Int {
    var h = (a.toLong() * 2654435761L + b * 40503 + c * 97).toInt()
    h = h xor (h.ushr(13))
    h = (h * 1274126177).toInt()
    h = h xor (h.ushr(16))
    return abs(h)
}
