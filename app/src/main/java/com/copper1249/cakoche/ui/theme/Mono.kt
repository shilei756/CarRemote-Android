package com.copper1249.cakoche.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * CAKOCHE 视觉语言：低饱和黑白灰 + 唯一红色强调，极致留白，无卡片无边框。
 * 与 iOS CAKOCHE/CakocheTheme.swift 的 Mono 配色逐值对齐（ARGB 十六进制）。
 */
object Mono {
    // 首页 / 空调页纸白底
    val paper = Color(0xFFF4F4F1)
    val paperInk = Color(0xFF121212)
    val paperDim = Color(0xFF4C4C4C)
    val paperHair = Color(0xFFD6D6D6)

    // 控车抽屉反相黑底
    val night = Color(0xFF0B0B0B)
    val nightInk = Color(0xFFF6F6F6)
    val nightDim = Color(0xFF9E9E9E)
    val nightHair = Color(0xFF303030)

    // 唯一强调色
    val red = Color(0xFFE0242E)
    val ok = Color(0xFF474747)
}
