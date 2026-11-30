package com.copper1249.cakoche.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp

/**
 * 5×7 点阵字模（与 iOS DotMatrixText.swift 逐字对齐）。
 * CAKOCHE 的识别符号：品牌字、数值、状态标签全部点阵化；中文走 Zpix 像素字。
 * 用 Compose Canvas 一次绘制，避免几百个 View 叠加导致滚动掉帧。
 */
object DotGlyph {
    const val ROWS = 7
    const val COLS = 5

    private val TABLE: Map<Char, List<String>> = mapOf(
        '0' to listOf("01110","10001","10011","10101","11001","10001","01110"),
        '1' to listOf("00100","01100","00100","00100","00100","00100","01110"),
        '2' to listOf("01110","10001","00001","00010","00100","01000","11111"),
        '3' to listOf("11111","00010","00100","00010","00001","10001","01110"),
        '4' to listOf("00010","00110","01010","10010","11111","00010","00010"),
        '5' to listOf("11111","10000","11110","00001","00001","10001","01110"),
        '6' to listOf("00110","01000","10000","11110","10001","10001","01110"),
        '7' to listOf("11111","00001","00010","00100","01000","01000","01000"),
        '8' to listOf("01110","10001","10001","01110","10001","10001","01110"),
        '9' to listOf("01110","10001","10001","01111","00001","00010","01100"),
        'A' to listOf("01110","10001","10001","11111","10001","10001","10001"),
        'B' to listOf("11110","10001","10001","11110","10001","10001","11110"),
        'C' to listOf("01111","10000","10000","10000","10000","10000","01111"),
        'D' to listOf("11110","10001","10001","10001","10001","10001","11110"),
        'E' to listOf("11111","10000","10000","11110","10000","10000","11111"),
        'F' to listOf("11111","10000","10000","11110","10000","10000","10000"),
        'G' to listOf("01111","10000","10000","10111","10001","10001","01111"),
        'H' to listOf("10001","10001","10001","11111","10001","10001","10001"),
        'I' to listOf("01110","00100","00100","00100","00100","00100","01110"),
        'J' to listOf("00111","00010","00010","00010","00010","10010","01100"),
        'K' to listOf("10001","10010","10100","11000","10100","10010","10001"),
        'L' to listOf("10000","10000","10000","10000","10000","10000","11111"),
        'M' to listOf("10001","11011","10101","10101","10001","10001","10001"),
        'N' to listOf("10001","11001","10101","10011","10001","10001","10001"),
        'O' to listOf("01110","10001","10001","10001","10001","10001","01110"),
        'P' to listOf("11110","10001","10001","11110","10000","10000","10000"),
        'Q' to listOf("01110","10001","10001","10001","10101","10010","01101"),
        'R' to listOf("11110","10001","10001","11110","10100","10010","10001"),
        'S' to listOf("01111","10000","10000","01110","00001","00001","11110"),
        'T' to listOf("11111","00100","00100","00100","00100","00100","00100"),
        'U' to listOf("10001","10001","10001","10001","10001","10001","01110"),
        'V' to listOf("10001","10001","10001","10001","10001","01010","00100"),
        'W' to listOf("10001","10001","10001","10101","10101","11011","10001"),
        'X' to listOf("10001","10001","01010","00100","01010","10001","10001"),
        'Y' to listOf("10001","10001","01010","00100","00100","00100","00100"),
        'Z' to listOf("11111","00001","00010","00100","01000","10000","11111"),
        '-' to listOf("00000","00000","00000","11111","00000","00000","00000"),
        '.' to listOf("00000","00000","00000","00000","00000","01100","01100"),
        ':' to listOf("00000","01100","01100","00000","01100","01100","00000"),
        '/' to listOf("00001","00010","00010","00100","01000","01000","10000"),
        '%' to listOf("11001","11010","00010","00100","01000","01011","10011"),
        '+' to listOf("00000","00100","00100","11111","00100","00100","00000"),
        ' ' to listOf("00000","00000","00000","00000","00000","00000","00000")
    )

    fun glyph(ch: Char): List<String> =
        TABLE[ch] ?: TABLE[ch.uppercaseChar()] ?: TABLE[' ']!!
}

/**
 * 点阵文本视图。`size` 为字高（dp），点边长与间距按比例推导。
 * 对齐 iOS DotMatrixText：unit = size/7，step = unit*(1+gapRatio)，
 * dot = unit*(1-gapRatio*0.45)，最后一行的点不再被裁切。
 */
@Composable
fun DotMatrixText(
    text: String,
    size: Dp,
    color: Color = androidx.compose.ui.graphics.Color.Black,
    gapRatio: Float = 0.22f,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val unit = with(density) { (size / DotGlyph.ROWS).toPx() }
    val step = unit * (1 + gapRatio)
    val dot = unit * (1 - gapRatio * 0.45f)
    val charWidth = DotGlyph.COLS * step
    val charGap = step * 1.1f

    val chars = text.uppercase().toList()
    val totalWidth = chars.size * charWidth + maxOf(0, chars.size - 1) * charGap
    val totalHeight = DotGlyph.ROWS * step

    Canvas(
        modifier = modifier
            .requiredWidth(with(density) { totalWidth.toDp() })
            .requiredHeight(with(density) { totalHeight.toDp() })
            .semantics { contentDescription = text }
    ) {
        chars.forEachIndexed { idx, ch ->
            val glyph = DotGlyph.glyph(ch)
            val baseX = idx * (charWidth + charGap)
            glyph.forEachIndexed { row, line ->
                line.forEachIndexed { col, bit ->
                    if (bit == '1') {
                        val x = baseX + col * step
                        val y = row * step
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(x, y),
                            size = Size(dot, dot),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(dot * 0.16f)
                        )
                    }
                }
            }
        }
    }
}
