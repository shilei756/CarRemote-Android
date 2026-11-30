package com.copper1249.cakoche.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.copper1249.cakoche.AppState
import com.copper1249.cakoche.ui.components.MaterialIcon
import com.copper1249.cakoche.ui.theme.WebColors

/**
 * 我的页（对标 iOS SettingsView）：个人卡片 + 主题切换 + 设置列表 + 退出登录。
 */
@Composable
fun ProfileTab(appState: AppState, onRequireLogin: () -> Unit) {
    var comic by remember { mutableStateOf(WebColors.isComic) }
    var confirmLogout by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    val scroll = rememberScrollState()

    Column(modifier = Modifier.fillMaxSize().background(WebColors.bg0)
        .verticalScroll(scroll).statusBarsPadding().padding(horizontal = 14.dp)) {
        Spacer(Modifier.height(14.dp))
        Text("我的", color = WebColors.txt, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))

        // 个人卡片
        Column(modifier = Modifier.fillMaxWidth().background(WebColors.card, shape)
            .border(1.dp, WebColors.border, shape).padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).background(WebColors.blue, RoundedCornerShape(50)),
                    contentAlignment = Alignment.Center) {
                    MaterialIcon(name = "person", tint = androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(maskPhone(appState.credentials?.phone), color = WebColors.txt,
                        fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("长安账号已绑定 · 在线", color = WebColors.green, fontSize = 11.sp,
                        modifier = Modifier.padding(top = 3.dp))
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        // 主题切换
        Text("外观主题", color = WebColors.txt, fontSize = 14.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 2.dp))
        Spacer(Modifier.height(8.dp))
        Column(modifier = Modifier.fillMaxWidth().background(WebColors.card, shape)
            .border(1.dp, WebColors.border, shape)) {
            ThemeRow("网页彩色", "经典网页版配色", !comic) {
                comic = false; WebColors.kind = WebColors.Kind.LIGHT
            }
            androidx.compose.material3.Divider(color = WebColors.border)
            ThemeRow("漫画主题", "网点纸 + 粗黑描边 + 漫画红（含车模）", comic) {
                comic = true; WebColors.kind = WebColors.Kind.COMIC
            }
        }
        Spacer(Modifier.height(14.dp))

        // 设置列表
        Text("设置", color = WebColors.txt, fontSize = 14.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 2.dp))
        Spacer(Modifier.height(8.dp))
        Column(modifier = Modifier.fillMaxWidth().background(WebColors.card, shape)
            .border(1.dp, WebColors.border, shape)) {
            SettingRow("info.circle", "关于", "版本 1.14.6 · 长安控车")
            androidx.compose.material3.Divider(color = WebColors.border)
            SettingRow("history", "操作说明", "控车指令均由站主网站授权校验")
            androidx.compose.material3.Divider(color = WebColors.border)
            SettingRow("location.fill", "服务器", "站主自有后端 · 已配置")
        }
        Spacer(Modifier.height(20.dp))

        Box(modifier = Modifier.fillMaxWidth().height(48.dp)
            .background(WebColors.red.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
            .border(1.dp, WebColors.red, RoundedCornerShape(12.dp))
            .clickable { confirmLogout = true }, contentAlignment = Alignment.Center) {
            Text("退出登录", color = WebColors.red, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(70.dp))
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text("退出登录") },
            text = { Text("确定要退出当前账号吗？") },
            confirmButton = {
                TextButton(onClick = { confirmLogout = false; onRequireLogin() }) {
                    Text("确定", color = WebColors.red)
                }
            },
            dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text("取消") } }
        )
    }
}

private fun maskPhone(phone: String?): String {
    if (phone == null || phone.length < 7) return "未登录"
    return phone.take(3) + "****" + phone.takeLast(4)
}

@Composable
private fun ThemeRow(title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(14.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = WebColors.txt, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = WebColors.muted, fontSize = 10.sp, modifier = Modifier.padding(top = 2.dp))
        }
        if (selected) MaterialIcon(name = "checkmark", tint = WebColors.blue, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SettingRow(icon: String, title: String, subtitle: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        MaterialIcon(name = icon, tint = WebColors.blue, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, color = WebColors.txt, fontSize = 14.sp)
            Text(subtitle, color = WebColors.muted, fontSize = 10.sp, modifier = Modifier.padding(top = 2.dp))
        }
    }
}
