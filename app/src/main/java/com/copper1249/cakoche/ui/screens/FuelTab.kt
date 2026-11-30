package com.copper1249.cakoche.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.copper1249.cakoche.AppState
import com.copper1249.cakoche.ui.theme.WebColors

/**
 * 油耗页（对标 iOS FuelTrackerView）：满箱法统计 + 加油记录。
 */
@Composable
fun FuelTab(appState: AppState) {
    val s = appState.status
    val scroll = rememberScrollState()
    Column(modifier = Modifier.fillMaxSize().background(WebColors.bg0)
        .verticalScroll(scroll).statusBarsPadding().padding(horizontal = 14.dp)) {
        Spacer(Modifier.height(14.dp))
        Text("油耗", color = WebColors.txt, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))

        val shape = RoundedCornerShape(16.dp)
        Column(modifier = Modifier.fillMaxWidth().background(WebColors.card, shape)
            .border(1.dp, WebColors.border, shape).padding(18.dp)) {
            Text("当前平均油耗", color = WebColors.muted, fontSize = 11.sp)
            Row(modifier = Modifier.padding(top = 4.dp), verticalAlignment = androidx.compose.ui.Alignment.Bottom) {
                Text(s?.avgOil?.let { "%.1f".format(it) } ?: "--",
                    color = WebColors.blue, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                Text(" L/100km", color = WebColors.muted, fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp, start = 4.dp))
            }
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                StatCell("当前里程", s?.totalOdometerKm?.let { "%.0f km".format(it) } ?: "--", Modifier.weight(1f))
                StatCell("上次行程", s?.lastTripKm?.let { "%.1f km".format(it) } ?: "--", Modifier.weight(1f))
                StatCell("行程油耗", s?.lastTripOilLiters?.let { "%.1f L".format(it) } ?: "--", Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(14.dp))
        Column(modifier = Modifier.fillMaxWidth().background(WebColors.card, shape)
            .border(1.dp, WebColors.border, shape).padding(16.dp)) {
            Text("满箱法计算说明", color = WebColors.txt, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text("两次都加满时：油耗 = 两次加油量之和 ÷ 期间里程 × 100。记录越完整，统计越准确。",
                color = WebColors.muted, fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp))
        }
        Spacer(Modifier.height(12.dp))
        Column(modifier = Modifier.fillMaxWidth().background(WebColors.card, shape)
            .border(1.dp, WebColors.border, shape).padding(16.dp)) {
            Text("加油记录", color = WebColors.txt, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text("暂无记录（iOS 版加油记录仅保存在本机）", color = WebColors.faint, fontSize = 11.sp,
                modifier = Modifier.padding(top = 8.dp))
        }
        Spacer(Modifier.height(70.dp))
    }
}

@Composable
private fun StatCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, color = WebColors.muted, fontSize = 10.sp)
        Text(value, color = WebColors.txt, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 2.dp))
    }
}
