package com.copper1249.cakoche.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.copper1249.cakoche.data.ACService
import com.copper1249.cakoche.data.model.Credentials
import com.copper1249.cakoche.storage.SharedStore
import com.copper1249.cakoche.ui.components.DotCnText
import com.copper1249.cakoche.ui.components.Hairline
import com.copper1249.cakoche.ui.components.MaterialIcon
import com.copper1249.cakoche.ui.theme.Mono
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Date

/**
 * 新版空调授权页（对齐 iOS CakocheACAuthSheet）。
 * 两条路径：① 直接同步网站凭证；② 网站扫码开通（轮询）。
 * 授权由站主网站统一判定，App 不自建授权体系。
 */
@Composable
fun ACAuthDialog(onDismiss: () -> Unit) {
    var statusText by remember { mutableStateOf(ACService.websiteAuthorizationText()) }
    var busySync by remember { mutableStateOf(false) }
    var showQR by remember { mutableStateOf(false) }
    var qrBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var qrStatus by remember { mutableStateOf("") }
    var qrError by remember { mutableStateOf<String?>(null) }
    var qrId by remember { mutableStateOf("") }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    // 轮询任务句柄
    var pollJob by remember { mutableStateOf<Job?>(null) }

    suspend fun pollLoop() {
        pollJob?.cancel()
        pollJob = CoroutineScope(Dispatchers.Main).launch {
            while (isActive) {
                delay(2_000)
                if (qrId.isEmpty()) break
                try {
                    val s = ACService.pollStatus(qrId)
                    when (s.result) {
                        com.copper1249.cakoche.data.model.ACQRStatus.Result.UNAUTHORIZED ->
                            qrStatus = "请用长安汽车 App 扫码"
                        com.copper1249.cakoche.data.model.ACQRStatus.Result.SCANNED ->
                            qrStatus = "已扫码，请在手机上点「确认授权」"
                        com.copper1249.cakoche.data.model.ACQRStatus.Result.AUTHORIZED -> {
                            s.refreshToken?.takeIf { it.isNotEmpty() }?.let {
                                SharedStore.saveACOpenRefreshToken(it)
                            }
                            qrStatus = "开通成功 · 空调已可用"
                            qrError = null
                            statusText = ACService.websiteAuthorizationText()
                            showQR = false
                            pollJob?.cancel()
                            return@launch
                        }
                    }
                } catch (e: Exception) {
                    qrStatus = "二维码已失效"
                    qrError = e.localizedMessage ?: "二维码已失效"
                    pollJob?.cancel()
                    return@launch
                }
            }
        }
    }

    suspend fun startQR(force: Boolean) {
        qrError = null
        qrBitmap = null
        qrId = ""
        qrStatus = "正在向网站申请授权二维码…"
        val phone = SharedStore.loadCredentials()?.phone ?: run {
            qrStatus = ""
            qrError = "未登录，请先登录 CAKOCHE"
            return
        }
        try {
            val qr = ACService.requestQRCode(phone, force)
            qrId = qr.id
            qrBitmap = qr.imageData?.let { bytes ->
                withContext(Dispatchers.IO) {
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                }
            }
            qrStatus = if (qr.hasExisting) "网站已有授权记录 · 请扫码重新确认" else "请用长安汽车 App 扫码"
            pollLoop()
        } catch (e: Exception) {
            qrStatus = "生成失败"
            qrError = e.localizedMessage ?: "二维码生成失败"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Mono.paper)
            .padding(bottom = 40.dp)
    ) {
        Row(modifier = Modifier.padding(horizontal = 22.dp).padding(top = 24.dp).padding(bottom = 18.dp),
            verticalAlignment = Alignment.Top) {
            Column {
                DotCnText(text = "新 版 空 调 授 权", size = 15.dp, color = Mono.paperInk)
                DotCnText(text = "空 调 通 道 · 网 站 统 一 授 权", size = 8.dp, color = Mono.paperDim,
                    modifier = Modifier.padding(top = 8.dp))
            }
            Spacer(Modifier.weight(1f))
            Box(modifier = Modifier.size(32.dp)
                .border(1.dp, Mono.paperHair, RoundedCornerShape(50))
                .clickable { onDismiss() }, contentAlignment = Alignment.Center) {
                MaterialIcon(name = "xmark", tint = Mono.paperDim, modifier = Modifier.size(16.dp))
            }
        }
        Hairline(color = Mono.paperHair)

        DotCnText(
            text = "空调指令统一走网站的新版空调通道。授权由站主网站校验，App 不另建账号或凭证体系。",
            size = 9.dp, color = Mono.paperDim, wrapWidth = 320.dp,
            modifier = Modifier.padding(horizontal = 22.dp).padding(top = 20.dp)
        )

        Column(modifier = Modifier.padding(horizontal = 22.dp).padding(top = 20.dp)) {
            DotCnText(text = "当 前 状 态", size = 8.dp, color = Mono.paperDim)
            Row(modifier = Modifier.padding(top = 8.dp), verticalAlignment = Alignment.Top) {
                Box(modifier = Modifier.size(6.dp).clip(RoundedCornerShape(50)).background(
                    if (statusText.contains("已授权") || statusText.contains("已同步")) Mono.ok else Mono.red
                ).padding(top = 4.dp))
                Spacer(Modifier.width(9.dp))
                DotCnText(text = statusText, size = 10.dp, color = Mono.paperInk, wrapWidth = 280.dp)
            }
        }
        Hairline(color = Mono.paperHair, modifier = Modifier.padding(top = 20.dp))

        // 路径 1
        DotCnText(text = "直 接 调 用 网 站 授 权", size = 9.dp, color = Mono.paperInk,
            modifier = Modifier.padding(horizontal = 22.dp).padding(top = 20.dp))
        DotCnText(
            text = "若已在网站开通新版空调，一键同步网站保存的凭证到本机，无需再次扫码。",
            size = 8.dp, color = Mono.paperDim, wrapWidth = 320.dp,
            modifier = Modifier.padding(horizontal = 22.dp).padding(top = 8.dp)
        )
        Box(
            modifier = Modifier.padding(horizontal = 22.dp).padding(top = 14.dp)
                .border(1.dp, Mono.paperHair, RoundedCornerShape(2.dp))
                .clickable(enabled = !busySync) {
                    busySync = true
                    scope.launch {
                        val creds = SharedStore.loadCredentials()
                        if (creds == null) {
                            statusText = "未登录，请先登录 CAKOCHE"
                        } else {
                            val result = ACService.syncWebsiteAuthorization(creds)
                            statusText = if (result.first) result.second else "未同步 · ${result.second}"
                            qrError = if (result.first) null else result.second
                        }
                        busySync = false
                    }
                }
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DotCnText(text = if (busySync) "同 步 中" else "从 网 站 同 步 授 权", size = 10.dp, color = Mono.paperInk)
                Spacer(Modifier.weight(1f))
                MaterialIcon(name = "arrow.right", tint = Mono.paperDim, modifier = Modifier.size(14.dp))
            }
        }
        Hairline(color = Mono.paperHair, modifier = Modifier.padding(top = 22.dp))

        // 路径 2
        DotCnText(text = "网 站 授 权 通 道 · 扫 码 开 通", size = 9.dp, color = Mono.paperInk,
            modifier = Modifier.padding(horizontal = 22.dp).padding(top = 20.dp))
        DotCnText(
            text = "首次使用或凭证已过期时，由网站生成二维码，用长安汽车 App 扫码确认开通。",
            size = 8.dp, color = Mono.paperDim, wrapWidth = 320.dp,
            modifier = Modifier.padding(horizontal = 22.dp).padding(top = 8.dp)
        )
        Box(
            modifier = Modifier.padding(horizontal = 22.dp).padding(top = 14.dp)
                .border(1.dp, Mono.paperHair, RoundedCornerShape(2.dp))
                .clickable {
                    if (showQR) {
                        pollJob?.cancel()
                        showQR = false
                    } else {
                        showQR = true
                        scope.launch { startQR(false) }
                    }
                }
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DotCnText(text = if (showQR) "收 起 二 维 码" else "扫 码 开 通 / 刷 新 二 维 码", size = 10.dp, color = Mono.paperInk)
                Spacer(Modifier.weight(1f))
                MaterialIcon(name = "arrow.right", tint = Mono.paperDim, modifier = Modifier.size(14.dp))
            }
        }

        if (showQR) {
            Column(modifier = Modifier.padding(horizontal = 22.dp).padding(top = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier.size(212.dp)
                        .background(Color.White)
                        .border(1.dp, Mono.paperHair, RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    qrBitmap?.let { bmp ->
                        Image(painter = BitmapPainter(bmp), contentDescription = "授权二维码",
                            modifier = Modifier.size(184.dp), contentScale = ContentScale.Fit)
                    } ?: run {
                        Text("加载中…", color = Mono.paperDim)
                    }
                }
                DotCnText(text = qrStatus, size = 9.dp, color = Mono.paperInk,
                    wrapWidth = 240.dp, align = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.padding(top = 14.dp))
            }
        }

        qrError?.let {
            Row(modifier = Modifier.padding(horizontal = 22.dp).padding(top = 14.dp), verticalAlignment = Alignment.Top) {
                Box(modifier = Modifier.width(2.dp).height(34.dp).background(Mono.red))
                Spacer(Modifier.width(9.dp))
                DotCnText(text = it, size = 8.dp, color = Mono.paperInk, wrapWidth = 290.dp)
            }
        }

        Hairline(color = Mono.paperHair, modifier = Modifier.padding(top = 24.dp))
        DotCnText(
            text = "开通后网站会保存凭证，后续空调指令自动使用；到期前 App 会自动续期。",
            size = 8.dp, color = Mono.paperDim, wrapWidth = 320.dp,
            modifier = Modifier.padding(horizontal = 22.dp).padding(top = 18.dp)
        )
    }
}
