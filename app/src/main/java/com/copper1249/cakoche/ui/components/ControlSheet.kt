package com.copper1249.cakoche.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.copper1249.cakoche.ui.theme.Mono

/**
 * 控车抽屉（反相黑底）。与 iOS CakocheControlSheet 对齐：
 * 指令网格 + 车况状态条 + 二次确认弹窗 + 刷新。
 */
@Composable
fun CakocheControlSheet(appState: AppState, onDismiss: () -> Unit) {
    var confirmTarget by remember { mutableStateOf<CarCommand?>(null) }

    val commands = listOf(
        CarCommand.UnLockDoor, CarCommand.LockDoor, CarCommand.OneKeyLock, CarCommand.CloseWindow,
        CarCommand.OpenWindow, CarCommand.OpenEngine, CarCommand.CloseEngine, CarCommand.CloseDormer,
        CarCommand.FlashLight, CarCommand.Whistle, CarCommand.RemoteSearchCar
    )

    val flags = appState.status?.stateFlags
    val abnormalItems = buildList {
        if (flags?.doorUnlocked == true) add("车门已解锁")
        if (flags?.windowOpen == true) add("车窗未关")
        if (flags?.sunroofOpen == true) add("天窗未关")
        if (flags?.engineRunning == true) add("发动机运行中")
        if (appState.status?.tirePressures?.any { it.isLow } == true) add("胎压偏低")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Mono.night)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 26.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column {
                DotCnText(text = "控 车", size = 16.dp, color = Mono.nightInk)
                DotCnText(text = "指令直接下发至车辆 · 点击后二次确认", size = 8.dp, color = Mono.nightDim,
                    modifier = Modifier.padding(top = 8.dp))
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Filled.Close, contentDescription = "关闭控车面板",
                    tint = Mono.nightDim, modifier = Modifier.size(18.dp))
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(top = 14.dp)
        ) {
            if (abnormalItems.isEmpty()) {
                DotCnText(text = "一切正常", size = 10.dp, color = Mono.nightInk)
            } else {
                DotCnText(text = abnormalItems.joinToString(" · "), size = 10.dp, color = Mono.red,
                    align = androidx.compose.ui.text.style.TextAlign.Start)
            }
        }

        Hairline(color = Mono.nightHair, modifier = Modifier.padding(top = 16.dp))

        // 指令网格（普通布局，外层可滚动）
        commands.chunked(2).forEach { rowCommands ->
            Row(modifier = Modifier.fillMaxWidth()) {
                rowCommands.forEach { command ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(Mono.night)
                            .clickable(enabled = appState.executing == null) { confirmTarget = command }
                            .padding(16.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                MaterialIcon(name = command.materialIcon, tint = Mono.nightInk,
                                    modifier = Modifier.size(20.dp))
                                Spacer(Modifier.weight(1f))
                                if (appState.executing == command) {
                                    androidx.compose.material3.CircularProgressIndicator(
                                        color = Mono.nightInk, strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp).scale(0.7f)
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            DotCnText(text = command.displayName, size = 11.dp, color = Mono.nightInk)
                        }
                    }
                }
                if (rowCommands.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        appState.receipt?.let { r ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp)
            ) {
                DotCnText(text = if (r.ok) "执行成功" else "执行失败", size = 11.dp,
                    color = if (r.ok) Mono.nightInk else Mono.red)
                DotCnText(text = r.detail, size = 11.dp,
                    color = Mono.nightInk, wrapWidth = 320.dp, modifier = Modifier.padding(top = 7.dp))
                DotCnText(text = "${r.command} · ${r.timeText}", size = 9.dp,
                    color = Mono.nightDim, wrapWidth = 320.dp, modifier = Modifier.padding(top = 5.dp))
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    appState.refreshStatus()
                }
                .padding(horizontal = 22.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DotCnText(text = "刷 新 车 况", size = 10.dp, color = Mono.nightDim)
            Spacer(Modifier.weight(1f))
            Icon(Icons.Filled.Refresh, contentDescription = null, tint = Mono.nightDim,
                modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.navigationBarsPadding())

        DotCnText(
            text = "所有按钮为真实指令，点击后需二次确认下发。",
            size = 8.dp, color = Mono.nightDim, wrapWidth = 320.dp,
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp)
        )
    }

    // 二次确认弹窗
    if (confirmTarget != null) {
        AlertDialog(
            onDismissRequest = { confirmTarget = null },
            confirmButton = {
                TextButton(onClick = {
                    val cmd = confirmTarget!!
                    confirmTarget = null
                    appState.runCommand(cmd)
                }) { Text("确认下发", color = Mono.red) }
            },
            dismissButton = {
                TextButton(onClick = { confirmTarget = null }) { Text("取消", color = Mono.nightDim) }
            },
            title = { Text("确认执行", color = Mono.nightInk) },
            text = { Text("确认要执行「${confirmTarget?.displayName ?: ""}」吗？该指令将直接下发至车辆。",
                color = Mono.nightInk) },
            containerColor = Mono.night,
            textContentColor = Mono.nightInk,
            titleContentColor = Mono.nightInk
        )
    }
}
