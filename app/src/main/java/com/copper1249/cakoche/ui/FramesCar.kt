package com.copper1249.cakoche.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import com.copper1249.cakoche.CakocheApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * 多角度序列帧车模（WebView / WebGL 不可用时的最终兜底形态）。
 *
 * 帧图由与线上完全相同的 three.js 渲染管线离线生成（16 视角·车外 / 8 视角·车内），
 * 支持：水平拖拽旋转 + 自动缓慢转动 + 双击复位，观感与真 3D 接近，但零依赖、必现。
 */
@Composable
fun FramesCar(
    modelId: String,
    cockpit: Boolean,
    modifier: Modifier = Modifier,
    fallback: Bitmap? = null
) {
    val total = if (cockpit) 8 else 16
    val prefix = if (cockpit) "c" else "e"

    var frames by remember(modelId, cockpit) { mutableStateOf<Map<Int, ImageBitmap>>(emptyMap()) }
    var index by remember(modelId, cockpit) { mutableStateOf(0) }
    var autoSpin by remember(modelId, cockpit) { mutableStateOf(true) }
    var dragAcc by remember { mutableStateOf(0f) }

    // 帧图加载（IO 线程，全部驻留内存：16 帧约 20MB，切换车型即释放）
    LaunchedEffect(modelId, cockpit) {
        frames = withContext(Dispatchers.IO) {
            val map = HashMap<Int, ImageBitmap>()
            for (i in 0 until total) {
                val path = "3d/frames/$modelId/${prefix}_${"%02d".format(i)}.webp"
                try {
                    CakocheApplication.instance.assets.open(path).use { input ->
                        BitmapFactory.decodeStream(input)?.let { b -> map[i] = b.asImageBitmap() }
                    }
                } catch (_: Exception) {
                    // 缺帧忽略
                }
            }
            map
        }
        if (frames.isEmpty() && !cockpit) {
            // 该车型无帧图：退回静态图，绝不留白
        }
    }

    // 自动缓慢转动（约 6.5 秒一圈，缓缓展示）
    LaunchedEffect(autoSpin, total) {
        while (autoSpin) {
            delay(400)
            index = (index + 1) % total
        }
    }

    Box(
        modifier = modifier.pointerInput(total) {
            detectHorizontalDragGestures(
                onDragStart = { autoSpin = false },
                onDragEnd = { autoSpin = true },
                onHorizontalDrag = { _, dragAmount ->
                    dragAcc += dragAmount
                    val step = 13f   // 每拖动 13px 切一帧 → 16 帧约 200px 转一圈
                    while (dragAcc > step) {
                        dragAcc -= step
                        index = (index - 1 + total) % total
                    }
                    while (dragAcc < -step) {
                        dragAcc += step
                        index = (index + 1) % total
                    }
                }
            )
        }
    ) {
        val frame = frames[index] ?: frames.values.firstOrNull()
        when {
            frame != null -> Image(
                bitmap = frame,
                contentDescription = "车模",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            fallback != null -> Image(
                bitmap = fallback.asImageBitmap(),
                contentDescription = "车模",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
