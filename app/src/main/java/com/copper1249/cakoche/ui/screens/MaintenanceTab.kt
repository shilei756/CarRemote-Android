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
 * 维保页（对标 iOS MaintenanceView）：零部件保养周期提醒。
 */
@Composable
fun MaintenanceTab(appState: AppState) {
    val odometer = appState.status?.totalOdometerKm
    val scroll = rememberScrollState()
    val shape = RoundedCornerShape(16.dp)
    Column(modifier = Modifier.fillMaxSize().background(WebColors.bg0)
        .verticalScroll(scroll).statusBarsPadding().padding(horizontal = 14.dp)) {
        Spacer(Modifier.height(14.dp))
        Text("维保", color = WebColors.txt, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))

        Column(modifier = Modifier.fillMaxWidth().background(WebColors.card, shape)
            .border(1.dp, WebColors.border, shape).padding(18.dp)) {
            Text("当前总里程", color = WebColors.muted, fontSize = 11.sp)
            Text(odometer?.let { "%.0f km".format(it) } ?: "--",
                color = WebColors.blue, fontSize = 32.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 2.dp))
        }
        Spacer(Modifier.height(14.dp))

        Text("保养周期参考", color = WebColors.txt, fontSize = 14.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 2.dp))
        Spacer(Modifier.height(8.dp))
        val items = listOf(
            "机油" to 5000, "机油滤芯" to 10000, "空气滤芯" to 20000,
            "空调滤芯" to 20000, "燃油滤芯" to 40000, "刹车油" to 40000,
            "火花塞" to 60000, "自动变速箱油" to 60000
        )
        Column(modifier = Modifier.fillMaxWidth().background(WebColors.card, shape)
            .border(1.dp, WebColors.border, shape).padding(6.dp)) {
            items.forEachIndexed { idx, (name, interval) ->
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text(name, color = WebColors.txt, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Text("每 $interval km", color = WebColors.muted, fontSize = 11.sp)
                }
                if (idx < items.lastIndex) androidx.compose.material3.Divider(color = WebColors.border)
            }
        }
        Spacer(Modifier.height(70.dp))
    }
}
