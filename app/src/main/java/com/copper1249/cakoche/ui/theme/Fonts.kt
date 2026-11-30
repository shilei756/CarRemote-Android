package com.copper1249.cakoche.ui.theme

import android.content.Context
import android.graphics.Typeface
import androidx.compose.ui.text.font.FontFamily

/**
 * 像素点阵字体 Zpix（SIL OFL，为 12px 低分辨率逐像素设计）。
 * 等价 iOS 的 UIAppFonts 注册：中文字走 Zpix，数字/品牌字走 DotMatrixText 5×7 字模。
 *
 * 字体加载失败时自动退回系统默认字体，绝不让整个界面起不来。
 */
object CakocheFonts {
    /** 原始 Typeface（如加载失败为 Typeface.DEFAULT）。 */
    var Zpix: Typeface = Typeface.DEFAULT
        private set

    /** Compose 字体族（如加载失败为系统默认）。 */
    var ZpixFamily: FontFamily = FontFamily.Default
        private set

    private var loaded = false

    fun init(context: Context) {
        if (loaded) return
        loaded = true
        try {
            val tf = Typeface.createFromAsset(context.assets, "fonts/Zpix.ttf")
            Zpix = tf
            ZpixFamily = FontFamily(tf)
        } catch (t: Throwable) {
            Zpix = Typeface.DEFAULT
            ZpixFamily = FontFamily.Default
        }
    }

    /**
     * 把 iOS 的「点阵字高 size」映射到 Zpix 的 sp 字号。
     * 与 iOS CakocheFont.pointSize 对齐：适度放大并按 0.5pt 规整，保证渲染锐利。
     */
    fun pointSize(dotHeight: Float): Float =
        ((maxOf(11f, dotHeight * 1.25f) * 2).toInt()) / 2f
}
