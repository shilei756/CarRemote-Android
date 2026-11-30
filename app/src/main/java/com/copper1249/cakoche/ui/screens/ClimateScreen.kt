package com.copper1249.cakoche.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.copper1249.cakoche.AppState
import com.copper1249.cakoche.data.model.CarCommand
import com.copper1249.cakoche.ui.components.DotCnText
import com.copper1249.cakoche.ui.components.DotMatrixText
import com.copper1249.cakoche.ui.components.Hairline
import com.copper1249.cakoche.ui.components.MaterialIcon
import com.copper1249.cakoche.ui.theme.Mono
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 空调页：座舱气流示意 + 0.5℃ 步进 + 制冷 / 关闭 / 制热 三段。
 * 指令是真下发，恒定走网站「新版空调通道」。对齐 iOS CakocheClimatePage。
 */
@Composable
fun ClimateScreen(appState: AppState, onOpenACAuth: () -> Unit) {
    var temp by remember { mutableStateOf(22.0) }
    var mode by remember { mutableStateOf(0) }      // 0 制冷 / 1 关闭 / 2 制热
    var confirmMode by remember { mutableStateOf<Int?>(null) }
    val modeNames = listOf("制冷", "关闭", "制热")
    val modeSymbols = listOf("snowflake", "power", "flame")

    val infinite = rememberInfiniteTransition(label = "pulse")
    val pulse by infinite.animateFloat(
        initialValue = 0.95f, targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "pulse"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Mono.paper)
            .verticalScroll(rememberScrollState())
    ) {
        Column(modifier = Modifier.padding(horizontal = 22.dp).padding(top = 20.dp)) {
            DotCnText(text = "空 调", size = 16.dp, color = Mono.paperInk)
            DotCnText(text = "新版空调通道 · 授权由网站统一校验", size = 8.dp, color = Mono.paperDim,
                modifier = Modifier.padding(top = 8.dp))
        }

        // 座舱俯视 + 气流波纹
        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(width = 186.dp, height = 236.dp)
                        .border(1.dp, Mono.paperHair, RoundedCornerShape(90.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    for (i in 0..2) {
                        val color = when (mode) {
                            1 -> Mono.paperHair
                            0 -> Mono.paperInk
                            else -> Mono.red
                        }
                        Box(
                            modifier = Modifier
                                .size(width = (44 + i * 44).dp, height = (110 + i * 44).dp)
                                .border(1.dp, color.copy(alpha = 0.32f), CircleShape)
                                .scale(pulse)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        MaterialIcon(name = modeSymbols[mode], tint = if (mode == 1) Mono.paperDim else Mono.paperInk,
                            modifier = Modifier.size(26.dp))
                        Spacer(Modifier.height(10.dp))
                        DotCnText(text = modeNames[mode], size = 10.dp, color = Mono.paperDim)
                    }
                }
            }
        }

        // 温度显示 + 步进
        Row(
            modifier = Modifier.padding(horizontal = 22.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            DotMatrixText(text = String.format("%.1f", temp), size = 46.dp, color = Mono.paperInk)
            Column(modifier = Modifier.padding(bottom = 6.dp).padding(start = 14.dp)) {
                DotCnText(text = "摄氏度", size = 9.dp, color = Mono.paperDim)
                DotCnText(text = "0.5℃ 步进", size = 8.dp, color = Mono.paperDim, modifier = Modifier.padding(top = 4.dp))
            }
            Spacer(Modifier.weight(1f))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StepButton("plus") { temp = minOf(32.0, temp + 0.5) }
                StepButton("minus") { temp = maxOf(16.0, temp - 0.5) }
            }
        }

        // 三段选择
        Row(modifier = Modifier.padding(horizontal = 22.dp).padding(top = 22.dp)) {
            for (i in 0..2) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(if (mode == i) Mono.paperInk else Color.Transparent)
                        .clickable {
                            mode = i
                            confirmMode = i
                        }
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        DotCnText(text = modeNames[i], size = 10.dp,
                            color = if (mode == i) Mono.paper else Mono.paperDim)
                        Spacer(Modifier.height(7.dp))
                        Box(
                            modifier = Modifier
                                .width(16.dp).height(2.dp)
                                .background(if (mode == i) Mono.red else Color.Transparent)
                        )
                    }
                }
            }
        }

        appState.receipt?.let { r ->
            Row(
                modifier = Modifier.padding(horizontal = 22.dp).padding(top = 18.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(if (r.ok) "✓" else "✕", color = if (r.ok) Mono.paperInk else Mono.red)
                Spacer(Modifier.width(8.dp))
                DotCnText(text = "${r.command} · ${r.detail} · ${r.timeText}", size = 8.dp,
                    color = Mono.paperDim, wrapWidth = 300.dp)
            }
        }

        DotCnText(
            text = "车机空调以 1℃ 为单位设定；界面支持 0.5℃ 微调，下发时自动取整（16~32）。",
            size = 8.dp, color = Mono.paperDim, wrapWidth = 320.dp,
            modifier = Modifier.padding(horizontal = 22.dp).padding(top = 16.dp)
        )

        // 新版空调授权入口
        Box(
            modifier = Modifier
                .padding(horizontal = 22.dp).padding(top = 18.dp)
                .border(1.dp, Mono.paperHair, RoundedCornerShape(2.dp))
                .clickable { onOpenACAuth() }
                .padding(horizontal = 14.dp, vertical = 13.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MaterialIcon(name = "checkmark.seal", tint = Mono.paperInk, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(9.dp))
                DotCnText(text = "新版空调授权 · 扫码开通 / 同步网站凭证", size = 9.dp,
                    color = Mono.paperInk, wrapWidth = 240.dp, modifier = Modifier.weight(1f))
                MaterialIcon(name = "chevron.right", tint = Mono.paperHair, modifier = Modifier.size(12.dp))
            }
        }

        Spacer(Modifier.height(24.dp))
    }

    // 二次确认
    if (confirmMode != null) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmMode = null },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    val selected = confirmMode!!
                    confirmMode = null
                    val rounded = temp.toInt()
                    when (selected) {
                        0, 2 -> appState.runCommand(CarCommand.OpenAir, rounded)
                        1 -> appState.runCommand(CarCommand.CloseAir)
                    }
                }) { Text("确认下发", color = Mono.red) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { confirmMode = null }) {
                    Text("取消", color = Mono.paperDim)
                }
            },
            title = { Text("确认下发空调指令", color = Mono.paperInk) },
            text = { Text("将下发「${confirmMode?.let { modeNames[it] } ?: ""}」（${temp.toInt()}℃）到车机空调。",
                color = Mono.paperInk) },
            containerColor = Mono.paper,
            textContentColor = Mono.paperInk,
            titleContentColor = Mono.paperInk
        )
    }
}

@Composable
private fun StepButton(symbol: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .border(1.dp, Mono.paperHair, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        MaterialIcon(name = symbol, tint = Mono.paperInk, modifier = Modifier.size(13.dp))
    }
}
