package com.copper1249.cakoche.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.copper1249.cakoche.ui.theme.CakocheFonts

/**
 * 中文点阵文本：Zpix 像素字体 + Compose 原生布局（自动换行、自适应宽度）。
 * 对齐 iOS DotCnText：字号按 CakocheFont.pointSize 映射，长句绝不截断。
 *
 * @param size iOS 语义的「点阵字高」，内部自动映射到 Zpix 的 sp 字号。
 * @param wrapWidth 提供时作为最大宽度上限（长句折行用）；null 时宽度由父容器决定。
 */
@Composable
fun DotCnText(
    text: String,
    size: Dp,
    color: Color = androidx.compose.ui.graphics.Color.Black,
    gapRatio: Float = 0.10f,
    wrapWidth: Dp? = null,
    align: TextAlign = TextAlign.Start,
    modifier: Modifier = Modifier
) {
    val fontSizeSp: TextUnit = CakocheFonts.pointSize(size.value).sp
    val textModifier = if (wrapWidth != null) {
        modifier
            .widthIn(max = wrapWidth)
            .semantics { contentDescription = text }
    } else {
        modifier.semantics { contentDescription = text }
    }

    Text(
        text = text,
        fontFamily = CakocheFonts.ZpixFamily,
        fontSize = fontSizeSp,
        color = color,
        textAlign = align,
        lineHeight = (fontSizeSp.value * 1.25f).sp,
        modifier = textModifier
    )
}
