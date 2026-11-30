package com.copper1249.cakoche.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Divider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.copper1249.cakoche.AppState
import com.copper1249.cakoche.ui.theme.WebColors

/**
 * 车况页（对标 iOS VehicleStatusPage）：双列卡片展示车况全部字段。
 */
@Composable
fun StatusTab(appState: AppState) {
    val s = appState.status
    val scroll = rememberScrollState()
    Column(modifier = Modifier.fillMaxSize().background(WebColors.bg0)
        .verticalScroll(scroll).statusBarsPadding().padding(horizontal = 14.dp)) {
        Spacer(Modifier.height(14.dp))
        Text("车况", color = WebColors.txt, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("实时车辆状态", color = WebColors.muted, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
        Spacer(Modifier.height(14.dp))

        if (s == null) {
            EmptyHint(appState)
        } else {
            val groups = buildGroups(s)
            groups.forEach { (title, rows) ->
                StatusGroup(title, rows)
                Spacer(Modifier.height(12.dp))
            }
        }
        Spacer(Modifier.height(70.dp))
    }
}

@Composable
private fun EmptyHint(appState: AppState) {
    val shape = RoundedCornerShape(16.dp)
    Column(modifier = Modifier.fillMaxWidth().background(WebColors.card, shape)
        .border(1.dp, WebColors.border, shape).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text("暂无车况数据", color = WebColors.txt, fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))
        Text("下拉或点击刷新以获取车辆状态", color = WebColors.muted, fontSize = 11.sp)
        Spacer(Modifier.height(14.dp))
        Text("刷新车况", color = WebColors.blue, fontSize = 13.sp,
            modifier = Modifier.clickable { appState.refreshStatus() })
    }
}

@Composable
private fun StatusGroup(title: String, rows: List<Pair<String, String>>) {
    val shape = RoundedCornerShape(16.dp)
    Column(modifier = Modifier.fillMaxWidth().background(WebColors.card, shape)
        .border(1.dp, WebColors.border, shape).padding(14.dp)) {
        Text(title, color = WebColors.blue, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        for (row in rows.chunked(2)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                row.forEach { (k, v) ->
                    Column(modifier = Modifier.weight(1f).padding(vertical = 6.dp)) {
                        Text(k, color = WebColors.muted, fontSize = 10.sp)
                        Text(v, color = WebColors.txt, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

private fun buildGroups(s: com.copper1249.cakoche.data.model.CarStatus): List<Pair<String, List<Pair<String, String>>>> {
    val f = s.stateFlags
    return listOf(
        "动力与行驶" to listOf(
            "发动机" to if (f.engineRunning) "运行中" else "熄火",
            "总里程" to (s.totalOdometerKm?.let { "%.0f km".format(it) } ?: "--"),
            "剩余续航" to (s.remainingRangeKm?.let { "%.0f km".format(it) } ?: "--"),
            "平均油耗" to (s.avgOil?.let { "%.1f L/100km".format(it) } ?: "--")
        ),
        "门窗状态" to listOf(
            "车门" to if (f.doorUnlocked) "已解锁" else "已上锁",
            "车窗" to if (f.windowOpen) "开启" else "关闭",
            "天窗" to if (f.sunroofOpen) "开启" else "关闭",
            "后备箱" to (if (s.doorsAndWindows.trunkUnlocked) "开启" else "关闭")
        ),
        "空调与温度" to listOf(
            "车外温度" to (s.vehicleTempC?.let { "%.0f°C".format(it) } ?: "--"),
            "车内温度" to (s.cabinTempC?.let { "%.0f°C".format(it) } ?: "--"),
            "空调设定" to (s.acTempC?.let { "%.0f°C".format(it) } ?: "--")
        ),
        "能耗与电气" to listOf(
            "剩余油量" to (s.fuelLeftLiters?.let { "%.1f L".format(it) } ?: "--"),
            "电瓶电压" to (s.batteryVoltage?.let { "%.2f V".format(it) } ?: "--"),
            "上次行程" to (s.lastTripKm?.let { "%.1f km".format(it) } ?: "--")
        ),
        "胎压" to s.tirePressures.map { it.label to "%.0f kPa".format(it.valueKPa) }
    )
}
