package com.copper1249.cakoche.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import kotlin.math.ceil
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.copper1249.cakoche.MainActivity
import com.copper1249.cakoche.R
import com.copper1249.cakoche.data.model.CarCommand
import com.copper1249.cakoche.storage.SharedStore

/**
 * 桌面小组件（对标 iOS WidgetKit 同款设计）：
 * 深色圆角卡片 = 「我的爱车」状态行 + 大点阵续航 + 油/电压 + 5 个控车按钮。
 * 按钮深链回 App 下发真实指令；车况摘要由 App 刷新后写入快照。
 */
class CakocheGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { WidgetBody() }
    }

    companion object {
        /** 车况变化 / 登录登出后刷新所有小组件实例。 */
        suspend fun refresh(context: Context) {
            try {
                val manager = GlanceAppWidgetManager(context)
                manager.getGlanceIds(CakocheGlanceWidget::class.java).forEach { id ->
                    CakocheGlanceWidget().update(context, id)
                }
            } catch (t: Throwable) {
                android.util.Log.w("CAKOCHE_WIDGET", "小组件刷新失败", t)
            }
        }
    }
}

/** 与 iOS 版一致的固定五键：开锁 / 闭锁 / 点火 / 空调开 / 熄火。 */
private val widgetButtons = listOf(
    Triple(CarCommand.UnLockDoor, R.drawable.ic_w_unlock, "开锁"),
    Triple(CarCommand.LockDoor, R.drawable.ic_w_lock, "闭锁"),
    Triple(CarCommand.OpenEngine, R.drawable.ic_w_ignite, "点火"),
    Triple(CarCommand.OpenAir, R.drawable.ic_w_ac, "空调开"),
    Triple(CarCommand.CloseEngine, R.drawable.ic_w_off, "熄火")
)

@Composable
private fun WidgetBody() {
    val snap = SharedStore.loadWidgetSnapshot()
    val logged = SharedStore.loadCredentials() != null

    Box(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(ColorProvider(Color(0xF20B0B0B)))
            .cornerRadius(22.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Column(modifier = GlanceModifier.fillMaxWidth()) {
            // ---- 顶行：我的爱车 · 车辆状态 · 相对时间 ----
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Text(
                    "我的爱车",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFF6F6F6)),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
                Spacer(GlanceModifier.width(6.dp))
                if (logged && snap.updatedAt != null) {
                    val dotColor = if (snap.running == true) Color(0xFFE0242E) else Color(0xFF8BE28B)
                    val statusText = if (snap.running == true) "车辆已开动" else "车辆已熄火"
                    Text("●", style = TextStyle(color = ColorProvider(dotColor), fontSize = 9.sp))
                    Spacer(GlanceModifier.width(3.dp))
                    Text(
                        statusText,
                        style = TextStyle(color = ColorProvider(dotColor), fontSize = 11.sp)
                    )
                }
                Spacer(GlanceModifier.defaultWeight())
                Text(
                    relativeTime(snap.updatedAt),
                    style = TextStyle(color = ColorProvider(Color(0xFF9E9E9E)), fontSize = 10.sp)
                )
            }

            Spacer(GlanceModifier.height(2.dp))

            // ---- 中行：大点阵续航 + 剩余续航 / 油·电压 ----
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                val rangeText = if (logged) {
                    snap.rangeKm?.let { "%.0f".format(it) } ?: "--"
                } else "--"
                val ctx = LocalContext.current
                val rangeBitmap = remember(rangeText) { dotMatrixBitmap(ctx, rangeText) }
                if (rangeBitmap != null) {
                    Image(
                        provider = ImageProvider(rangeBitmap),
                        contentDescription = "剩余续航 $rangeText 公里",
                        modifier = GlanceModifier.width(104.dp).height(38.dp)
                    )
                } else {
                    Text(
                        rangeText,
                        style = TextStyle(
                            color = ColorProvider(Color(0xFFF6F6F6)),
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
                Spacer(GlanceModifier.width(10.dp))
                Column {
                    Text(
                        "剩余续航",
                        style = TextStyle(color = ColorProvider(Color(0xFF9E9E9E)), fontSize = 10.sp)
                    )
                    val detail = if (!logged) "打开 App 登录"
                    else {
                        val fuel = snap.fuelL?.let { "%.0f L".format(it) } ?: "-- L"
                        val volt = snap.voltage?.let { "%.1f V".format(it) } ?: "-- V"
                        "油 $fuel · $volt"
                    }
                    Text(
                        detail,
                        style = TextStyle(color = ColorProvider(Color(0xFF9E9E9E)), fontSize = 10.sp)
                    )
                }
                Spacer(GlanceModifier.defaultWeight())
            }

            Spacer(GlanceModifier.height(6.dp))

            // ---- 底行：5 个控车按钮 ----
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                widgetButtons.forEachIndexed { index, (command, iconRes, label) ->
                    Box(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .padding(horizontal = 3.dp)
                            .background(ColorProvider(Color(0xFF232323)))
                            .cornerRadius(12.dp)
                            .clickable(
                                actionStartActivity(
                                    MainActivity.widgetCommandIntent(command.rawValue)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
                            modifier = GlanceModifier.padding(vertical = 6.dp)
                        ) {
                            Image(
                                provider = ImageProvider(iconRes),
                                contentDescription = label,
                                modifier = GlanceModifier.width(16.dp).height(16.dp)
                            )
                            Spacer(GlanceModifier.height(3.dp))
                            Text(
                                label,
                                style = TextStyle(
                                    color = ColorProvider(Color(0xFFEDEDED)),
                                    fontSize = 10.sp
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Zpix 像素字体缓存（与 App 内点阵观感一致；Glance 不支持自定义字体，画成位图）。 */
@Volatile private var zpixTypeface: Typeface? = null

private fun zpix(ctx: Context): Typeface? {
    zpixTypeface?.let { return it }
    return try {
        Typeface.createFromAsset(ctx.assets, "fonts/Zpix.ttf").also { zpixTypeface = it }
    } catch (t: Throwable) {
        null
    }
}

/** 用 Zpix 把文字画成点阵位图（透明底、白色字）；字体不可用时返回 null。 */
private fun dotMatrixBitmap(ctx: Context, text: String): Bitmap? {
    val tf = zpix(ctx) ?: return null
    return try {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = 96f
            color = 0xFFF6F6F6.toInt()
        }
        val fm = paint.fontMetrics
        val w = ceil(paint.measureText(text) + 8f).toInt().coerceAtLeast(1)
        val h = ceil(fm.descent - fm.ascent + 8f).toInt().coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawText(text, 4f, 4f - fm.ascent, paint)
        bmp
    } catch (t: Throwable) {
        null
    }
}

/** 相对时间：刚刚 / n 分钟前 / n 小时前 / n 天前。 */
private fun relativeTime(at: Long?): String {
    if (at == null || at <= 0) return ""
    val diff = System.currentTimeMillis() - at
    val minutes = diff / 60_000
    return when {
        minutes < 1 -> "刚刚"
        minutes < 60 -> "$minutes 分钟前"
        minutes < 60 * 24 -> "${minutes / 60} 小时前"
        else -> "${minutes / 60 / 24} 天前"
    }
}

class CakocheWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CakocheGlanceWidget()
}
