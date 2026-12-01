package com.copper1249.cakoche.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.copper1249.cakoche.AppState
import com.copper1249.cakoche.data.model.CarCommand
import com.copper1249.cakoche.ui.CarStage
import com.copper1249.cakoche.ui.components.FuelDotBar
import com.copper1249.cakoche.ui.components.MaterialIcon
import com.copper1249.cakoche.ui.theme.WebColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 控车页 —— 对标 iOS CarRemote DashboardView 1.14.6 网页彩色版（一比一顺序与样式）。
 * 车名+刷新 → 浮动3D车模(椭圆阴影/状态徽章/车辆-座舱切换) → 车况卡 → 快捷控车 →
 * 更多控车 → 定位入口 → 更多功能。
 */
@Composable
fun ControlTab(appState: AppState) {
    val s = appState.status
    val scroll = rememberScrollState()
    var isCockpit by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxSize().background(WebColors.bg0)
            .verticalScroll(scroll)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(2.dp))
        // 顶部行：车名胶囊 + 圆形刷新钮（对齐 iOS 顶部 HStack）
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text("我的爱车", color = WebColors.txt, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(6.dp))
                MaterialIcon(name = "pencil", tint = WebColors.faint, modifier = Modifier.size(10.dp))
            }
            Box(
                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(50))
                    .border(1.dp, WebColors.border, RoundedCornerShape(50))
                    .clickable { appState.refreshStatus() },
                contentAlignment = Alignment.Center
            ) {
                MaterialIcon(name = "arrow.clockwise", tint = WebColors.txt, modifier = Modifier.size(14.dp))
            }
        }

        if (s != null) {
            // ① 浮动 3D 车模（iOS carStage）：车模 + 椭圆阴影 + 状态徽章 + 车辆/座舱切换
            Spacer(Modifier.height(6.dp))
            CarStageBlock(appState, s, isCockpit, onCockpitChange = { isCockpit = it })

            // ② 车况卡（iOS vehicleInfoCard）
            Spacer(Modifier.height(12.dp))
            VehicleInfoCard(appState)

            // ③ 快捷控车（iOS quickControlsCard：描边大钮）
            Spacer(Modifier.height(14.dp))
            QuickControls(appState)

            // ④ 更多控车（iOS moreControlsCard：5 列网格）
            Spacer(Modifier.height(14.dp))
            SectionTitle("更多控车")
            Spacer(Modifier.height(8.dp))
            MoreControls(appState)

            // ⑤ 车辆位置入口（iOS locationEntryCard：点击才查询）
            Spacer(Modifier.height(14.dp))
            LocationEntryCard(appState)

            // ⑥ 更多功能（iOS moreToolsCard）
            Spacer(Modifier.height(14.dp))
            SectionTitle("更多功能")
            Spacer(Modifier.height(8.dp))
            MoreTools(appState)
        } else {
            Box(Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(16.dp))
                .background(WebColors.card), contentAlignment = Alignment.Center) {
                Text("正在获取车况…", color = WebColors.muted, fontSize = 13.sp)
            }
        }

        Spacer(Modifier.height(80.dp))
    }
}

/** iOS carStage：3D 车模舞台 + 椭圆呼吸阴影 + 绿色状态徽章 + 车辆/座舱胶囊切换。 */
@Composable
private fun CarStageBlock(
    appState: AppState,
    s: com.copper1249.cakoche.data.model.CarStatus,
    isCockpit: Boolean,
    onCockpitChange: (Boolean) -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(16.dp))
                .background(WebColors.bg0),
            contentAlignment = Alignment.Center
        ) {
            CarStage(
                modelName = modelGlbFor(s.seriesCode),
                isCockpit = isCockpit,
                status = s,
                modifier = Modifier.fillMaxSize()
            )
        }
        // 椭圆阴影（iOS car-shadow：径向渐变椭圆）
        if (!isCockpit) {
            Box(
                modifier = Modifier.width(190.dp).height(12.dp).clip(RoundedCornerShape(50))
                    .background(Color(0x550F172A))
            )
        }
        // 车况状态徽章（iOS carStateTags）
        Spacer(Modifier.height(12.dp))
        val badgeColor = badgeColor(s)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clip(RoundedCornerShape(50))
                .background(badgeColor.copy(alpha = 0.09f))
                .border(1.dp, badgeColor.copy(alpha = 0.28f), RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Box(Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(badgeColor))
            Spacer(Modifier.width(6.dp))
            Text(statusBadge(s), color = badgeColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        // 车辆 / 座舱 切换胶囊（iOS cockpitSegment）
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.clip(RoundedCornerShape(50))
                .background(WebColors.card2)
                .border(1.dp, WebColors.border, RoundedCornerShape(50))
                .padding(3.dp)
        ) {
            CapsuleSeg("车辆", !isCockpit) { onCockpitChange(false) }
            CapsuleSeg("座舱", isCockpit) { onCockpitChange(true) }
        }
    }
}

@Composable
private fun CapsuleSeg(title: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier.clip(RoundedCornerShape(50))
            .background(if (selected) WebColors.blue else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(title, color = if (selected) Color.White else WebColors.muted,
            fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

private fun badgeColor(s: com.copper1249.cakoche.data.model.CarStatus): Color {
    val f = s.stateFlags
    return when {
        f.doorUnlocked || f.windowOpen || f.sunroofOpen || f.engineRunning -> WebColors.amber
        else -> WebColors.green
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
        // 油量 + 续航（iOS 第一行：油量 L + 百分比 + 续航 km）
        Row(verticalAlignment = Alignment.Bottom) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(s?.fuelLeftLiters?.let { "%.1f".format(it) } ?: "--",
                        color = WebColors.txt, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(2.dp))
                    Text("L", color = WebColors.faint, fontSize = 11.sp, modifier = Modifier.padding(bottom = 2.dp))
                }
                Spacer(Modifier.height(2.dp))
                Text("油量", color = WebColors.muted, fontSize = 10.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(s?.remainingRangeKm?.let { "%.0f".format(it) } ?: "--",
                        color = WebColors.txt, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(2.dp))
                    Text("km", color = WebColors.faint, fontSize = 11.sp, modifier = Modifier.padding(bottom = 2.dp))
                }
                Spacer(Modifier.height(2.dp))
                Text("续航", color = WebColors.muted, fontSize = 10.sp)
            }
        }
        // 油量点阵（iOS WebDotMatrix 2 行）
        val liters = s?.fuelLeftLiters
        FuelDotBar(
            progress = if (liters == null) 0.0 else (liters / 53.0).coerceIn(0.0, 1.0),
            color = WebColors.green, dim = WebColors.track, rows = 2, height = 15.dp,
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
        )
        // 总里程
        Spacer(Modifier.height(8.dp))
        Row {
            Text("总里程", color = WebColors.muted, fontSize = 11.sp)
            Spacer(Modifier.weight(1f))
            Text(s?.totalOdometerKm?.let { "%.0f km".format(it) } ?: "--",
                color = WebColors.txt, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
        // 上次行程（iOS：igniteCumulativeMileage / igniteCumulativeOil）
        if (s?.lastTripKm != null || s?.lastTripOilLiters != null) {
            Spacer(Modifier.height(5.dp))
            Row {
                Text("上次行程", color = WebColors.muted, fontSize = 11.sp)
                Spacer(Modifier.weight(1f))
                Text((s?.lastTripKm?.let { "%.0f km".format(it) } ?: "--") + " · 油耗 " +
                    (s?.lastTripOilLiters?.let { "%.1f L".format(it) } ?: "--"),
                    color = WebColors.txt, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(10.dp))
        androidx.compose.material3.Divider(color = WebColors.border)
        Spacer(Modifier.height(10.dp))
        // 车外温度 + 电瓶电压
        Row(modifier = Modifier.fillMaxWidth()) {
            InfoCell("车外温度", s?.vehicleTempC?.let { "%.0f°C".format(it) } ?: "--", false, Modifier.weight(1f))
            InfoCell("电瓶电压", s?.batteryVoltage?.let { "%.1f V".format(it) } ?: "--",
                alarm = (s?.batteryVoltage ?: 12.0) < 11.8 || (s?.batteryVoltage ?: 12.0) > 14.8,
                modifier = Modifier.weight(1f))
        }
        // 电压点阵（iOS 电压条 WebDotMatrix）
        val volt = s?.batteryVoltage
        FuelDotBar(
            progress = if (volt == null) 0.0 else ((volt - 10.5) / 4.5).coerceIn(0.0, 1.0),
            color = WebColors.blue, dim = WebColors.track, rows = 2, height = 15.dp,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        )
        // 空调设定 + 更新时间齐平（iOS 1.14.2 紧凑贴片）
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("空调设定", color = WebColors.muted, fontSize = 11.sp)
            Spacer(Modifier.width(4.dp))
            Text(s?.acTempC?.let { "%.0f°C".format(it) } ?: "--",
                color = WebColors.txt, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text("更新于 " + SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date()),
                color = WebColors.faint, fontSize = 9.sp)
        }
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
    // iOS quickCard：一整条胶囊，primary（开锁/一键闭锁/闭锁）为描边大钮
    Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
        .background(WebColors.card)
        .border(1.dp, WebColors.border, RoundedCornerShape(16.dp))
        .padding(vertical = 14.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly) {
        cmds.forEach { cmd ->
            ControlTile(cmd, appState, primary = cmd == CarCommand.UnLockDoor ||
                cmd == CarCommand.OneKeyLock || cmd == CarCommand.LockDoor)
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
                    row.forEach { cmd -> ControlTile(cmd, appState, primary = false) }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun ControlTile(cmd: CarCommand, appState: AppState, primary: Boolean) {
    val busy = appState.executing == cmd
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .width(56.dp)
            .clip(shape)
            .background(if (primary) WebColors.blue.copy(alpha = 0.10f) else Color.Transparent)
            .border(1.dp, if (primary) WebColors.blue else Color.Transparent, shape)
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
private fun LocationEntryCard(appState: AppState) {
    Card {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { /* 查询位置 */ }) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(WebColors.card2),
                contentAlignment = Alignment.Center) {
                MaterialIcon(name = "location.fill", tint = WebColors.blue, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("车辆位置", color = WebColors.txt, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text("点击查询车辆当前位置", color = WebColors.faint, fontSize = 10.sp,
                    modifier = Modifier.padding(top = 2.dp))
            }
            MaterialIcon(name = "chevron.right", tint = WebColors.faint, modifier = Modifier.size(16.dp))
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
