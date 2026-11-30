package com.copper1249.cakoche.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.copper1249.cakoche.AppState
import com.copper1249.cakoche.ui.CakocheModels
import com.copper1249.cakoche.ui.CarStage
import com.copper1249.cakoche.ui.components.CakocheControlSheet
import com.copper1249.cakoche.ui.components.DotCnText
import com.copper1249.cakoche.ui.components.DotMatrixText
import com.copper1249.cakoche.ui.components.FuelDotBar
import com.copper1249.cakoche.ui.components.Hairline
import com.copper1249.cakoche.ui.components.MaterialIcon
import com.copper1249.cakoche.ui.theme.Mono
import kotlinx.coroutines.launch

/**
 * 主界面：三屏左右滑（车 3D / 空调 / 我的）+ 底部控车抽屉。
 * 对齐 iOS CakocheHome：Web 点阵视觉、车模铺满、续航/油量点阵、状态网格、
 * 上滑/点按唤出控车抽屉、回执常驻。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CakocheHome(appState: AppState) {
    var selectedID by remember { mutableStateOf(CakocheModels.selectedID) }
    var showControl by remember { mutableStateOf(false) }
    var showACAuth by remember { mutableStateOf(false) }

    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val model = CakocheModels.all.first { it.id == selectedID }
    val density = androidx.compose.ui.platform.LocalDensity.current

    // 3D 舞台占位框（页面根坐标）：WebView 从 Pager 内提到根布局，
    // 避免部分 ROM 上 interop 视图在 Pager 页内整块不渲染（1.2.8 真机确认）
    var stageBounds by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }

    val controlSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val acSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Mono.paper)
            .statusBarsPadding()
    ) {
        val stageHeight = maxOf(210.dp, this.maxHeight * 0.42f)
        Column(modifier = Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                userScrollEnabled = true
            ) { page ->
                when (page) {
                    0 -> CarPage(
                        appState = appState,
                        model = model,
                        stageHeight = stageHeight,
                        onStageBounds = { stageBounds = it },
                        onSwipeUp = { showControl = true }
                    )
                    1 -> ClimateScreen(appState = appState, onOpenACAuth = { showACAuth = true })
                    2 -> SettingsScreen(appState = appState, onOpenACAuth = { showACAuth = true })
                }
            }

            // 回执 + 控车把手
            Column(modifier = Modifier.fillMaxWidth().background(Mono.paper).navigationBarsPadding()) {
                appState.receipt?.let { r ->
                    Row(modifier = Modifier.padding(horizontal = 22.dp).padding(vertical = 9.dp),
                        verticalAlignment = Alignment.Top) {
                        MaterialIcon(name = if (r.ok) "checkmark" else "xmark",
                            tint = if (r.ok) Mono.paperInk else Mono.red, modifier = Modifier.size(12.dp).padding(top = 3.dp))
                        Spacer(Modifier.width(8.dp))
                        DotCnText(text = "${r.command} · ${r.detail}", size = 9.dp, color = Mono.paperInk,
                            wrapWidth = 280.dp, modifier = Modifier.weight(1f))
                        DotCnText(text = r.timeText, size = 10.dp, color = Mono.paperDim)
                    }
                }
                Hairline(color = Mono.paperHair)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showControl = true }
                        .padding(horizontal = 22.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MaterialIcon(name = "arrow.up", tint = Mono.paperInk, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(10.dp))
                    DotCnText(text = "控 车", size = 12.dp, color = Mono.paperInk)
                    Spacer(Modifier.weight(1f))
                    DotCnText(text = "点按或上滑", size = 8.dp, color = Mono.paperDim)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    for (i in 0..2) {
                        val selected = pagerState.currentPage == i
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .height(3.dp)
                                .width(if (selected) 16.dp else 5.dp)
                                .clip(CircleShape)
                                .background(if (selected) Mono.paperInk else Mono.paperHair)
                        )
                    }
                }
            }
        }

        // 3D 舞台：置于根布局（Pager 之外），按占位框坐标精确对齐。
        // 部分 ROM 的 WebView 在 HorizontalPager 页内会整块不渲染。
        if (pagerState.currentPage == 0 && stageBounds.width > 0f) {
            with(density) {
                val stageX = stageBounds.left.toDp()
                val stageY = stageBounds.top.toDp()
                val stageW = stageBounds.width.toDp()
                val stageH = stageBounds.height.toDp()
                Box(
                    modifier = Modifier
                        .absoluteOffset(x = stageX, y = stageY)
                        .size(stageW, stageH)
                ) {
                    CarStage(
                        modelName = model.glb,
                        isCockpit = false,
                        status = appState.status,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    if (showControl) {
        ModalBottomSheet(
            onDismissRequest = { showControl = false },
            sheetState = controlSheetState,
            containerColor = Mono.night,
            dragHandle = null
        ) {
            CakocheControlSheet(appState = appState, onDismiss = { showControl = false })
        }
    }

    if (showACAuth) {
        ModalBottomSheet(
            onDismissRequest = { showACAuth = false },
            sheetState = acSheetState,
            containerColor = Mono.paper,
            dragHandle = null
        ) {
            ACAuthDialog(onDismiss = { showACAuth = false })
        }
    }
}

@Composable
private fun CarPage(
    appState: AppState,
    model: com.copper1249.cakoche.ui.CakocheModel,
    stageHeight: androidx.compose.ui.unit.Dp,
    onStageBounds: (androidx.compose.ui.geometry.Rect) -> Unit,
    onSwipeUp: () -> Unit
) {
    val status = appState.status

    Column(modifier = Modifier.fillMaxSize()) {
        // 顶部标题
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(top = 16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column {
                DotMatrixText(text = "CAKOCHE", size = 15.dp, color = Mono.paperInk)
                DotCnText(text = model.name, size = 11.dp, color = Mono.paperDim, modifier = Modifier.padding(top = 7.dp))
            }
        }

        // 3D 车模占位框：真实 WebView 提升到根布局（Pager 外），这里只占位并对齐
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(stageHeight)
                .onGloballyPositioned { onStageBounds(it.boundsInRoot()) }
        )

        // 续航 + 油量 + 状态网格（共享纵向上滑手势，唤出控车抽屉）
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    var startX = 0f
                    var startY = 0f
                    var decided = false
                    detectVerticalDragGestures(
                        onDragStart = { startX = it.x; startY = it.y; decided = false },
                        onDragEnd = { },
                        onDragCancel = { }
                    ) { change, _ ->
                        if (!decided) {
                            val dx = kotlin.math.abs(change.position.x - startX)
                            val dy = change.position.y - startY
                            if (kotlin.math.abs(dy) > 30f && dy < -dx * 1.4f) {
                                decided = true
                                onSwipeUp()
                            }
                        }
                    }
                }
        ) {
        // 续航 + 油量（点阵）
        Column(modifier = Modifier.padding(horizontal = 22.dp).padding(top = 4.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                val rangeText = status?.remainingRangeKm?.let { "%.0f".format(it) } ?: "---"
                DotMatrixText(text = rangeText, size = 56.dp, color = Mono.paperInk)
                Column(modifier = Modifier.padding(bottom = 6.dp).padding(start = 12.dp)) {
                    DotCnText(text = "KM", size = 11.dp, color = Mono.paperDim)
                    DotCnText(text = "剩余续航", size = 9.dp, color = Mono.paperDim, modifier = Modifier.padding(top = 3.dp))
                }
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(bottom = 6.dp)) {
                    DotCnText(text = "总里程", size = 8.dp, color = Mono.paperDim)
                    DotCnText(text = appState.status?.totalOdometerKm?.let { "%.0f km".format(it) } ?: "--", size = 14.dp,
                        color = Mono.paperInk, modifier = Modifier.padding(top = 3.dp))
                }
            }
            FuelDotBar(
                progress = run {
                    val liters = status?.fuelLeftLiters
                    if (liters == null) 0.0 else (liters / model.tankL).coerceIn(0.0, 1.0)
                },
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
            )
            Row(modifier = Modifier.fillMaxWidth().padding(top = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                DotCnText(text = "油量", size = 8.dp, color = Mono.paperDim)
                Spacer(Modifier.weight(1f))
                DotCnText(
                    text = status?.fuelLeftLiters?.let { "%.1f / %.0f L".format(it, model.tankL) }
                        ?: "-- / %.0f L".format(model.tankL),
                    size = 10.dp, color = Mono.paperDim)
            }
        }

        Spacer(Modifier.height(8.dp))

        // 状态网格
        val flags = status?.stateFlags
        val lowTire = status?.tirePressures?.any { it.isLow } ?: false
        val items = listOf(
            Triple("车门", if (flags?.doorUnlocked == true) "已解锁" else "已上锁", flags?.doorUnlocked == true),
            Triple("车窗", if (flags?.windowOpen == true) "开启" else "关闭", flags?.windowOpen == true),
            Triple("发动机", if (flags?.engineRunning == true) "运行中" else "熄火", false),
            Triple("胎压", if (lowTire) "偏低" else "正常", lowTire),
            Triple("电压", status?.batteryVoltage?.let { "%.1f V".format(it) } ?: "--", false),
            Triple("车内温度", status?.vehicleTempC?.let { "%.0f℃".format(it) } ?: "--", false)
        )
        Column(modifier = Modifier.fillMaxWidth()) {
            Hairline(color = Mono.paperHair)
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                userScrollEnabled = false
            ) {
                items(items.size) { i ->
                    val (key, value, alarm) = items[i]
                    Column {
                        DotCnText(text = key, size = 8.dp, color = Mono.paperDim)
                        DotCnText(text = value, size = 11.dp,
                            color = if (alarm) Mono.red else Mono.paperInk, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))
    }
}

}
