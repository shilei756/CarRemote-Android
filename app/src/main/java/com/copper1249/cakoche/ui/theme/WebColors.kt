package com.copper1249.cakoche.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * 网页彩色主题色板（对标 iOS CarRemote/WebTheme.swift）。
 * 默认 = 网页版控制台浅色 CSS 变量；漫画 = 亮黄网点 + 粗黑描边 + 漫画红。
 * 所有 UI 组件从这里取色，切换主题只需改 current。
 */
object WebColors {
    // ---- 主题标识 ----
    enum class Kind { LIGHT, DARK, COMIC }
    var kind: Kind = Kind.LIGHT

    // ---- 浅色（网页版默认）----
    private val L = Theme(
        bg0 = Color(0xFFEDF0F4), card = Color(0xFFFFFFFF), card2 = Color(0xFFF1F4F8),
        border = Color(0xFFE4E9F0), track = Color(0xFFE8EDF3),
        txt = Color(0xFF1E293B), muted = Color(0xFF64748B), faint = Color(0xFF94A3B8),
        blue = Color(0xFF3B82F6), green = Color(0xFF22C55E), amber = Color(0xFFF59E0B),
        red = Color(0xFFEF4444), purple = Color(0xFF7C3AED)
    )
    // ---- 深色（跟随手机深色）----
    private val D = Theme(
        bg0 = Color(0xFF101318), card = Color(0xFF181C23), card2 = Color(0xFF20252E),
        border = Color(0xFF2A3038), track = Color(0xFF2A3038),
        txt = Color(0xFFE7EAEF), muted = Color(0xFF9AA3B2), faint = Color(0xFF64748B),
        blue = Color(0xFF3B82F6), green = Color(0xFF22C55E), amber = Color(0xFFF59E0B),
        red = Color(0xFFEF4444), purple = Color(0xFF7C3AED)
    )
    // ---- 漫画主题 ----
    private val C = Theme(
        bg0 = Color(0xFFFFF6CC), card = Color(0xFFFFFDF3), card2 = Color(0xFFFFE066),
        border = Color(0xFF1A1A1A), track = Color(0xFFFFE066),
        txt = Color(0xFF1A1A1A), muted = Color(0xFF4A4A4A), faint = Color(0xFF777777),
        blue = Color(0xFFE63329), green = Color(0xFF22A05A), amber = Color(0xFFFFC800),
        red = Color(0xFFE63329), purple = Color(0xFFE63329)
    )

    data class Theme(
        val bg0: Color, val card: Color, val card2: Color, val border: Color, val track: Color,
        val txt: Color, val muted: Color, val faint: Color,
        val blue: Color, val green: Color, val amber: Color, val red: Color, val purple: Color
    )

    val t: Theme get() = when (kind) {
        Kind.LIGHT -> L
        Kind.DARK -> D
        Kind.COMIC -> C
    }

    val isComic: Boolean get() = kind == Kind.COMIC

    // 便捷取色
    val bg0 get() = t.bg0
    val card get() = t.card
    val card2 get() = t.card2
    val border get() = t.border
    val track get() = t.track
    val txt get() = t.txt
    val muted get() = t.muted
    val faint get() = t.faint
    val blue get() = t.blue
    val green get() = t.green
    val amber get() = t.amber
    val red get() = t.red
    val purple get() = t.purple
}
