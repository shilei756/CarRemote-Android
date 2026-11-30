package com.copper1249.cakoche.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.copper1249.cakoche.AppState
import com.copper1249.cakoche.data.model.CarCommand
import com.copper1249.cakoche.ui.components.FuelDotBar
import com.copper1249.cakoche.ui.components.MaterialIcon
import com.copper1249.cakoche.ui.theme.WebColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 控车页（对标 iOS CarRemote DashboardView 1.14.6 网页彩色版）。
 * 车况贴片 → 快捷控车 → 更多控车 → 车模 → 车辆位置 → 更多功能。
 */
@Composable
fun ControlTab(appState: AppState) {
    val s = appState.status
    val scroll = rememberScrollState()
    Column(
        modifier = Modifier.fillMaxSize().background(WebColors.bg0)
            .verticalScroll(scroll)
            .statusBarsPadding()
            .padding(horizontal = 14.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        // 顶部：车名 + 刷新
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text("我的爱车", color = WebColors.txt, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 3.dp)) {
                    Box(Modifier.size(7.dp).clip(RoundedCornerShape(50))
                        .background(if (s?.doorUnlocked == true || s?.windowOpen == true) WebColors.amber else WebColors.green))
                    Spacer(Modifier.width(6.dp))
                    Text(statusBadge(s), color = WebColors.muted, fontSize = 11.sp)
                }
            }
            Box(
                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(50))
                    .background(WebColors.card).border(1.dp, WebColors.border, RoundedCornerShape(50))
                    .clickable { appState.refreshStatus() },
                contentAlignment = Alignment.Center
            ) {
                MaterialIcon(name = "arrow.clockwise", tint = WebColors.blue, modifier = Modifier.size(18.dp))
            }
        }

        Spacer(Modifier.height(12.dp))
        VehicleInfoCard(appState)

        Spacer(Modifier.height(12.dp))
        SectionTitle("快捷控车")
        Spacer(Modifier.height(8.dp))
        QuickControls(appState)

        Spacer(Modifier.height(14.dp))
        SectionTitle("更多控车")
        Spacer(Modifier.height(8.dp))
        MoreControls(appState)

        Spacer(Modifier.height(14.dp))
        SectionTitle("车辆")
        Spacer(Modifier.height(8.dp))
        CarPreview(appState)

        Spacer(Modifier.height(14.dp))
        SectionTitle("更多功能")
        Spacer(Modifier.height(8.dp))
        MoreTools(appState)

        Spacer(Modifier.height(80.dp))
    }
}

private fun statusBadge(s: com.copper1249.cakoche.data.model.CarStatus?): String {
    if (s == null) return "车辆正常"
    val f = s.stateFlags
    return when {
        f.doorUnlocked -> "车辆已开锁"
        f.windowOpen -> "车窗未关"
        f.sunroofOpen -> "天窗未关"
        f.engineRunning -> "发动机已启动"
        else -> "车辆正常"
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, color = WebColors.txt, fontSize = 14.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 2.dp))
}

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier.fillMaxWidth()
            .background(WebColors.card, shape)
            .then(if (WebColors.isComic) Modifier.border(2.dp, WebColors.border, shape) else Modifier.border(1.dp, WebColors.border, shape))
            .padding(14.dp),
        content = content
    )
}

@Composable
private fun VehicleInfoCard(appState: AppState) {
    val s = appState.status
    Card {
        // 油量 + 续航
        Row(verticalAlignment = Alignment.Bottom) {
            Column(modifier = Modifier.weight(1f)) {
                Text("剩余续航", color = WebColors.muted, fontSize = 10.sp)
                Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 2.dp)) {
                    Text(s?.remainingRangeKm?.let { "%.0f".format(it) } ?: "--",
                        color = WebColors.txt, fontSize = 34.sp, fontWeight = FontWeight.Bold, lineHeight = 38.sp)
                    Text("km", color = WebColors.muted, fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp, start = 4.dp))
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("总里程", color = WebColors.muted, fontSize = 10.sp)
                Text(s?.totalOdometerKm?.let { "%.0f km".format(it) } ?: "--",
                    color = WebColors.txt, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 3.dp))
            }
        }
        // 油量点阵
        val liters = s?.fuelLeftLiters
        FuelDotBar(
            progress = if (liters == null) 0.0 else (liters / 53.0).coerceIn(0.0, 1.0),
            color = WebColors.green, dim = WebColors.track, rows = 2, height = 15.dp,
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
        )
        Row(modifier = Modifier.fillMaxWidth().padding(top = 3.dp)) {
            Text("油量", color = WebColors.muted, fontSize = 10.sp)
            Spacer(Modifier.weight(1f))
            Text(liters?.let { "%.1f L".format(it) } ?: "-- L", color = WebColors.txt, fontSize = 11.sp)
        }
        Spacer(Modifier.height(10.dp))
        androidx.compose.material3.Divider(color = WebColors.border)
        Spacer(Modifier.height(10.dp))
        // 电压 + 温度 + 空调
        Row(modifier = Modifier.fillMaxWidth()) {
            InfoCell("电瓶电压", s?.batteryVoltage?.let { "%.1f V".format(it) } ?: "--",
                alarm = (s?.batteryVoltage ?: 12.0) < 11.8 || (s?.batteryVoltage ?: 12.0) > 14.8,
                modifier = Modifier.weight(1f))
            InfoCell("车外温度", s?.vehicleTempC?.let { "%.0f°C".format(it) } ?: "--", false, Modifier.weight(1f))
            InfoCell("空调设定", s?.acTempC?.let { "%.0f°C".format(it) } ?: "--", false, Modifier.weight(1f))
        }
        // 更新时间（与空调行齐平）
        Text(
            "更新于 " + (appState.status?.let { SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date()) } ?: "--"),
            color = WebColors.faint, fontSize = 9.sp, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        )
    }
}

@Composable
private fun InfoCell(label: String, value: String, alarm: Boolean, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, color = WebColors.muted, fontSize = 10.sp)
        Text(value, color = if (alarm) WebColors.red else WebColors.txt, fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun QuickControls(appState: AppState) {
    val cmds = listOf(
        CarCommand.FlashLight, CarCommand.UnLockDoor, CarCommand.OneKeyLock,
        CarCommand.LockDoor, CarCommand.Whistle
    )
    Card {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            cmds.forEach { cmd ->
                ControlTile(cmd, appState, compact = true)
            }
        }
    }
}

@Composable
private fun MoreControls(appState: AppState) {
    val cmds = listOf(
        CarCommand.RemoteSearchCar, CarCommand.OpenEngine, CarCommand.CloseEngine,
        CarCommand.OpenWindow, CarCommand.CloseWindow, CarCommand.CloseDormer,
        CarCommand.SkyWindowLiftUp, CarCommand.WindowSlit, CarCommand.OpenAir, CarCommand.CloseAir
    )
    Card {
        Column {
            for (row in cmds.chunked(5)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    row.forEach { cmd -> ControlTile(cmd, appState, compact = true) }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun ControlTile(cmd: CarCommand, appState: AppState, compact: Boolean) {
    val primary = cmd == CarCommand.UnLockDoor || cmd == CarCommand.LockDoor || cmd == CarCommand.OneKeyLock
    val busy = appState.executing == cmd
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .width(if (compact) 58.dp else 64.dp)
            .clip(shape)
            .background(if (primary) WebColors.blue.copy(alpha = 0.12f) else WebColors.card2)
            .border(1.dp, if (primary) WebColors.blue else WebColors.border, shape)
            .clickable(enabled = !busy) { appState.runCommand(cmd) }
            .padding(vertical = 9.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        MaterialIcon(name = cmd.materialIcon, tint = if (primary) WebColors.blue else WebColors.txt,
            modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(5.dp))
        Text(cmd.displayName, color = WebColors.muted, fontSize = 9.sp, maxLines = 1)
    }
}

@Composable
private fun CarPreview(appState: AppState) {
    Card {
        val glb = modelGlbFor(appState.status?.seriesCode)
        val modelName = appState.status?.seriesName ?: "我的爱车"
        Column {
            Box(
                modifier = Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(12.dp))
                    .background(WebColors.bg0)
            ) {
                // 真 3D 车模（WebView + three.js + 序列帧兜底，复用 iOS 同款 GLB）
                com.copper1249.cakoche.ui.CarStage(
                    modelName = glb,
                    isCockpit = false,
                    status = appState.status,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Text(modelName, color = WebColors.faint, fontSize = 11.sp,
                modifier = Modifier.padding(top = 8.dp).align(Alignment.CenterHorizontally))
        }
    }
}

/** 车系码 → GLB 文件名（对齐 iOS CarModelStyle.from(seriesCode:) 的前缀匹配）。 */
private fun modelGlbFor(seriesCode: String?): String {
    val code = (seriesCode ?: "").lowercase().replace("-", "_")
    return when {
        code.startsWith("c211") -> "c211.glb"
        code.startsWith("c281") -> "c281.glb"
        code.startsWith("c589") -> "c589.glb"
        code.startsWith("s311mca1") -> "s311mca1phev.glb"
        code.startsWith("s311mca") -> "s311mca.glb"
        code.startsWith("s311") -> "s311.glb"
        code.startsWith("cd569") -> "cd569.glb"
        code.startsWith("s203") -> "s203.glb"
        code.startsWith("s202") -> "s202.glb"
        code.startsWith("c236") -> "c236.glb"
        else -> "c211.glb"
    }
}

@Composable
private fun MoreTools(appState: AppState) {
    val tools = listOf(
        "查询车况" to "arrow.triangle.2.circlepath",
        "车辆状态" to "car.circle",
        "车辆位置" to "location.fill",
        "背景壁纸" to "paintbrush.fill",
        "行程统计" to "chart.line.uptrend.xyaxis",
        "关于" to "info.circle"
    )
    Card {
        Column {
            for (row in tools.chunked(3)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    row.forEach { (label, icon) ->
                        Column(modifier = Modifier.width(90.dp).clip(RoundedCornerShape(10.dp))
                            .background(WebColors.card2).clickable { /* 占位：具体跳转 */ }
                            .padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            MaterialIcon(name = icon, tint = WebColors.blue, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.height(6.dp))
                            Text(label, color = WebColors.txt, fontSize = 10.sp)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
