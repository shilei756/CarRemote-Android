package com.copper1249.cakoche.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.copper1249.cakoche.AppState
import com.copper1249.cakoche.data.ACService
import com.copper1249.cakoche.data.ApiConfig
import com.copper1249.cakoche.data.model.CarCommand
import com.copper1249.cakoche.storage.SharedStore
import com.copper1249.cakoche.ui.CakocheModels
import com.copper1249.cakoche.ui.components.DotCnText
import com.copper1249.cakoche.ui.components.Hairline
import com.copper1249.cakoche.ui.components.MaterialIcon
import com.copper1249.cakoche.ui.theme.Mono

/**
 * 我的页（对齐 iOS CakocheSettingsPage）：车模折叠选择、小组件 5 按钮自定义、
 * 网站授权信息、车辆位置、退出登录。
 */
@Composable
fun SettingsScreen(appState: AppState, onOpenACAuth: () -> Unit) {
    val context = LocalContext.current
    var selectedID by remember { mutableStateOf(CakocheModels.selectedID) }
    var modelsExpanded by remember { mutableStateOf(false) }
    var editingSlot by remember { mutableStateOf<Int?>(null) }
    var widgetCommands by remember { mutableStateOf(SharedStore.loadSettings().widgetCommands) }
    var acAuthText by remember { mutableStateOf(ACService.websiteAuthorizationText()) }
    val model = CakocheModels.all.first { it.id == selectedID }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Mono.paper)
            .verticalScroll(rememberScrollState())
    ) {
        Column(modifier = Modifier.padding(horizontal = 22.dp).padding(top = 20.dp).padding(bottom = 10.dp)) {
            DotCnText(text = "我 的", size = 16.dp, color = Mono.paperInk)
            DotCnText(text = "车辆 · 车型 · 小组件 · 授权", size = 8.dp, color = Mono.paperDim,
                modifier = Modifier.padding(top = 8.dp))
        }

        // 3D 车模折叠
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { modelsExpanded = !modelsExpanded }
                .padding(horizontal = 22.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DotCnText(text = "3D 车模", size = 10.dp, color = Mono.paperInk)
            DotCnText(text = "全系 12 款", size = 8.dp, color = Mono.paperDim, modifier = Modifier.padding(start = 8.dp))
            Spacer(Modifier.weight(1f))
            MaterialIcon(name = "chevron.down",
                tint = Mono.paperDim,
                modifier = Modifier.size(14.dp).run { this })
        }
        if (modelsExpanded) {
            CakocheModels.all.forEach { m ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedID = m.id
                            CakocheModels.selectedID = m.id
                        }
                        .padding(horizontal = 22.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        DotCnText(text = m.name, size = 10.dp, color = Mono.paperInk)
                        DotCnText(text = "${m.group} · ${m.id.uppercase()} · ${m.tankL.toInt()}L", size = 7.dp,
                            color = Mono.paperDim, modifier = Modifier.padding(top = 4.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    if (selectedID == m.id) {
                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Mono.red))
                    }
                }
                Hairline(color = Mono.paperHair, modifier = Modifier.padding(start = 22.dp))
            }
        }
        Hairline(color = Mono.paperHair)

        // 小组件按钮
        Section(title = "小组件按钮", subtitle = "桌面小组件的 5 个控车按钮，点按更换指令")
        Column {
            for (slot in 0..4) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { editingSlot = slot }
                        .padding(horizontal = 22.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DotCnText(text = "按钮 ${slot + 1}", size = 8.dp, color = Mono.paperDim,
                        modifier = Modifier.width(70.dp))
                    val raw = widgetCommands.getOrNull(slot)
                    DotCnText(text = raw?.let { CarCommand.from(it)?.displayName } ?: "未设置", size = 10.dp, color = Mono.paperInk)
                    Spacer(Modifier.weight(1f))
                    MaterialIcon(name = "chevron.right", tint = Mono.paperHair, modifier = Modifier.size(12.dp))
                }
                Hairline(color = Mono.paperHair, modifier = Modifier.padding(start = 22.dp))
            }
        }

        // 账号授权
        Section(title = "账号授权", subtitle = "手机号与控车码由站主网站校验")
        Column(modifier = Modifier.padding(horizontal = 22.dp).padding(top = 6.dp)) {
            KeyRow("手机号", appState.credentials?.phone?.masked() ?: "--")
            KeyRow("授权状态", "已授权 · 白名单")
            KeyRow("授权站点", hostOf(ApiConfig.siteBaseURL()))
        }

        // 新版空调授权入口
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    onOpenACAuth()
                    acAuthText = ACService.websiteAuthorizationText()
                }
                .padding(horizontal = 22.dp, vertical = 14.dp),
            verticalAlignment = Alignment.Top
        ) {
            MaterialIcon(name = "snowflake", tint = Mono.paperInk, modifier = Modifier.size(16.dp))
            Column(modifier = Modifier.padding(start = 10.dp).weight(1f)) {
                DotCnText(text = "新版空调授权", size = 10.dp, color = Mono.paperInk)
                DotCnText(text = "空调走新版通道 · 授权由网站统一校验", size = 8.dp, color = Mono.paperDim,
                    wrapWidth = 240.dp, modifier = Modifier.padding(top = 5.dp))
                DotCnText(text = acAuthText, size = 8.dp, color = Mono.red, wrapWidth = 240.dp,
                    modifier = Modifier.padding(top = 5.dp))
            }
            MaterialIcon(name = "chevron.right", tint = Mono.paperHair, modifier = Modifier.size(12.dp).padding(top = 3.dp))
        }
        Hairline(color = Mono.paperHair)

        // 车辆
        Section(title = "车辆", subtitle = "位置与退出")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    appState.status?.location?.let { (lat, lon) ->
                        val url = "https://uri.amap.com/marker?position=$lon,$lat"
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    }
                }
                .padding(horizontal = 22.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DotCnText(text = "在地图中查看车辆位置", size = 10.dp, color = Mono.paperInk)
            Spacer(Modifier.weight(1f))
            MaterialIcon(name = "arrow.up.right", tint = Mono.paperDim, modifier = Modifier.size(14.dp))
        }
        Hairline(color = Mono.paperHair, modifier = Modifier.padding(start = 22.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { appState.logout() }
                .padding(horizontal = 22.dp, vertical = 22.dp)
        ) {
            DotCnText(text = "退 出 登 录", size = 10.dp, color = Mono.red)
        }

        DotCnText(text = "CAKOCHE 1.2.4 · 空调新版通道 · 网站统一授权", size = 8.dp, color = Mono.paperDim,
            modifier = Modifier.padding(horizontal = 22.dp).padding(bottom = 44.dp, top = 8.dp))
    }

    // 指令选择弹层
    if (editingSlot != null) {
        CommandPickerDialog(
            current = widgetCommands.getOrNull(editingSlot!!)?.let { CarCommand.from(it) },
            onPick = { cmd ->
                val list = widgetCommands.toMutableList()
                while (list.size < 5) list.add(CarCommand.FlashLight.rawValue)
                list[editingSlot!!] = cmd.rawValue
                widgetCommands = list
                val settings = SharedStore.loadSettings().copy(widgetCommands = list)
                SharedStore.saveSettings(settings)
                editingSlot = null
            },
            onDismiss = { editingSlot = null }
        )
    }
}

@Composable
private fun Section(title: String, subtitle: String) {
    Column(modifier = Modifier.padding(horizontal = 22.dp).padding(top = 22.dp).padding(bottom = 8.dp)) {
        DotCnText(text = title, size = 10.dp, color = Mono.paperInk)
        DotCnText(text = subtitle, size = 8.dp, color = Mono.paperDim, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun KeyRow(key: String, value: String) {
    Row(modifier = Modifier.padding(vertical = 5.5.dp), verticalAlignment = Alignment.Top) {
        DotCnText(text = key, size = 8.dp, color = Mono.paperDim, modifier = Modifier.width(78.dp))
        DotCnText(text = value, size = 9.dp, color = Mono.paperInk)
    }
}

@Composable
private fun CommandPickerDialog(
    current: CarCommand?,
    onPick: (CarCommand) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { },
        title = { Text("选择指令", color = Mono.paperInk) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                CarCommand.entries.forEach { command ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(command) }
                            .padding(vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MaterialIcon(name = command.materialIcon, tint = Mono.paperInk, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(12.dp))
                        DotCnText(text = command.displayName, size = 10.dp, color = Mono.paperInk)
                        Spacer(Modifier.weight(1f))
                        if (current == command) {
                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Mono.red))
                        }
                    }
                    Hairline(color = Mono.paperHair, modifier = Modifier.padding(start = 22.dp))
                }
            }
        },
        containerColor = Mono.paper,
        textContentColor = Mono.paperInk,
        titleContentColor = Mono.paperInk
    )
}

private fun String.masked(): String =
    if (length == 11) take(3) + "****" + takeLast(4) else this

private fun hostOf(url: String): String =
    runCatching { Uri.parse(url).host }.getOrNull() ?: url
