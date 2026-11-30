package com.copper1249.cakoche.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember

/**
 * 周期性自增的帧计数器，用于驱动 Canvas 动画（如跃动油量条）。
 * 与 iOS TimelineView(.periodic) 等价：每隔 intervalMs 触发一次重组。
 */
@Composable
fun rememberTicker(intervalMs: Long): State<Int> {
    val frame = remember { mutableIntStateOf(0) }
    LaunchedEffect(intervalMs) {
        while (true) {
            kotlinx.coroutines.delay(intervalMs)
            frame.value++
        }
    }
    return frame
}
