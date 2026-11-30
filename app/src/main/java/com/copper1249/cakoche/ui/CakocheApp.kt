package com.copper1249.cakoche.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.copper1249.cakoche.AppState
import com.copper1249.cakoche.BootLog
import com.copper1249.cakoche.R
import com.copper1249.cakoche.ui.screens.CakocheLoginScreen
import com.copper1249.cakoche.ui.screens.CakocheSplash
import com.copper1249.cakoche.ui.screens.ControlTab
import com.copper1249.cakoche.ui.screens.StatusTab
import com.copper1249.cakoche.ui.screens.FuelTab
import com.copper1249.cakoche.ui.screens.MaintenanceTab
import com.copper1249.cakoche.ui.screens.ProfileTab
import com.copper1249.cakoche.ui.theme.WebColors
import androidx.compose.ui.platform.LocalContext

/**
 * 长安控车（安卓）根视图 · 对标 iOS CarRemote MainTabView（1.14.6 网页彩色版）。
 * 加载 → 白名单校验 → 5 Tab 主界面 / 登录。
 */
@Composable
fun CakocheApp(appState: AppState) {
    val context = LocalContext.current
    var bootError by remember { mutableStateOf(BootLog.read(context)) }

    // 跟随系统深浅 / 漫画主题（漫画优先）
    val night = androidx.compose.foundation.isSystemInDarkTheme()
    WebColors.kind = if (WebColors.isComic) WebColors.Kind.COMIC
    else if (night) WebColors.Kind.DARK else WebColors.Kind.LIGHT

    Box(modifier = Modifier.fillMaxSize().background(WebColors.bg0)) {
        when (appState.phase) {
            AppState.Phase.LOADING -> CakocheSplash()
            AppState.Phase.READY -> MainTabs(appState)
            AppState.Phase.LOGGED_OUT, AppState.Phase.NEEDS_CARD -> CakocheLoginScreen(appState)
        }
        bootError?.takeIf { it.isNotBlank() }?.let { err ->
            BootErrorPanel(text = err, modifier = Modifier.align(Alignment.BottomCenter),
                onDismiss = { BootLog.clear(context); bootError = null })
        }
    }
}

@Composable
private fun MainTabs(appState: AppState) {
    var tab by remember { mutableIntStateOf(0) }
    // 每 12 秒轮询车况（对齐 iOS 首页定时刷新）
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(12_000)
            appState.refreshStatus()
        }
    }
    BackHandler(enabled = tab != 0) { tab = 0 }

    val tabs = listOf(
        Triple("控车", R.drawable.ic_tab_control, 0),
        Triple("车况", R.drawable.ic_tab_status, 1),
        Triple("油耗", R.drawable.ic_tab_fuel, 2),
        Triple("维保", R.drawable.ic_tab_service, 3),
        Triple("我的", R.drawable.ic_tab_profile, 4)
    )
    Scaffold(
        containerColor = WebColors.bg0,
        bottomBar = {
            NavigationBar(containerColor = WebColors.card, tonalElevation = 0.dp) {
                tabs.forEach { (label, icon, idx) ->
                    NavigationBarItem(
                        selected = tab == idx,
                        onClick = { tab = idx },
                        icon = { Icon(painterResource(icon), contentDescription = label,
                            modifier = Modifier.size(22.dp)) },
                        label = { Text(label, fontSize = 10.sp, fontWeight = if (tab == idx) FontWeight.Bold else FontWeight.Normal) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = WebColors.blue, selectedTextColor = WebColors.blue,
                            unselectedIconColor = WebColors.faint, unselectedTextColor = WebColors.faint,
                            indicatorColor = Color.Transparent
                        )
                    )
                }
            }
        }
    ) { pad ->
        Box(modifier = Modifier.fillMaxSize().padding(pad)) {
            when (tab) {
                0 -> ControlTab(appState)
                1 -> StatusTab(appState)
                2 -> FuelTab(appState)
                3 -> MaintenanceTab(appState)
                4 -> ProfileTab(appState, onRequireLogin = { appState.logout() })
            }
        }
    }
}

@Composable
private fun BootErrorPanel(text: String, modifier: Modifier, onDismiss: () -> Unit) {
    Column(modifier = modifier.fillMaxWidth().heightIn(max = 240.dp)
        .background(Color(0xF21A1A1A)).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Text("启动提示（可截图反馈）", color = Color(0xFFFF8A80), fontSize = 12.sp,
            fontFamily = FontFamily.Monospace)
        Text(text, color = Color(0xFFEDEDED), fontSize = 9.5.sp, lineHeight = 13.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.heightIn(max = 170.dp).verticalScroll(rememberScrollState()).padding(vertical = 6.dp))
        androidx.compose.material3.TextButton(onClick = onDismiss) {
            Text("关闭", color = Color.White, fontSize = 12.sp)
        }
    }
}
