package com.copper1249.cakoche

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.copper1249.cakoche.data.ACService
import com.copper1249.cakoche.data.ApiConfig
import com.copper1249.cakoche.data.ApiError
import com.copper1249.cakoche.data.AuthService
import com.copper1249.cakoche.data.CardService
import com.copper1249.cakoche.data.CarService
import com.copper1249.cakoche.data.model.CarCommand
import com.copper1249.cakoche.data.model.CarStatus
import com.copper1249.cakoche.data.model.CommandResult
import com.copper1249.cakoche.data.model.Credentials
import com.copper1249.cakoche.storage.SharedStore
import com.copper1249.cakoche.widget.CakocheGlanceWidget
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 执行回执：每条指令常驻显示「指令 · 结果 · 时间」，控车有确定性反馈。
 * 与 iOS CakocheReceipt 对齐（全为真下发结果，非演示）。
 */
data class CakocheReceipt(
    val command: String,
    val ok: Boolean,
    val detail: String,
    val at: Date = Date()
) {
    val timeText: String
        get() = SimpleDateFormat("HH:mm:ss", Locale.US).format(at)
}

/**
 * 全局状态机：加载 → 白名单校验 → 主界面 / 登录。
 * 对齐 iOS AppState（CAKOCHE 分支）：严格白名单，非授权账号一律清凭据回登录页。
 * 控车回执与执行状态也集中在此，供车页 / 空调页共享。
 */
class AppState : ViewModel() {

    /** 最后防线：任何协程漏网异常只转为界面提示，绝不让进程崩溃。 */
    private val crashGuard = CoroutineExceptionHandler { _, e ->
        android.util.Log.e("CAKOCHE", "协程未捕获异常", e)
        errorMessage = e.message ?: "发生未知错误"
    }

    private fun launchSafely(block: suspend kotlinx.coroutines.CoroutineScope.() -> Unit) =
        viewModelScope.launch(crashGuard, block = block)

    enum class Phase { LOADING, LOGGED_OUT, NEEDS_CARD, READY }

    var phase by mutableStateOf(Phase.LOADING)
        private set
    var credentials by mutableStateOf<Credentials?>(null)
        private set
    var status by mutableStateOf<CarStatus?>(null)
        private set
    var isRefreshing by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set

    /** 供登录页设置错误提示（errorMessage 的 setter 仅内部可见）。 */
    fun showError(message: String?) { errorMessage = message }

    // 控车回执 / 执行中指令（车页底部与空调页共享）
    var receipt by mutableStateOf<CakocheReceipt?>(null)
        private set
    var executing by mutableStateOf<CarCommand?>(null)
        private set

    private var accessMonitor: Job? = null
    private var foregroundBeated = false

    init {
        // 会话恢复绝不允许拖垮进程：任何异常都退回登录页
        try {
            restore()
        } catch (t: Throwable) {
            phase = Phase.LOGGED_OUT
        }
    }

    // ---- 会话恢复 ----

    private fun restore() {
        val creds = try {
            SharedStore.loadCredentials()
        } catch (t: Throwable) {
            null
        } ?: run {
            phase = Phase.LOGGED_OUT
            return
        }
        credentials = creds
        try {
            SharedStore.saveCredentials(creds)
        } catch (t: Throwable) {
        }
        launchSafely { verifyAccess(creds, restoredSession = true) }
    }

    /**
     * 登录后 / 恢复会话后校验授权（严格白名单）。
     * CAKOCHE：只认网站 regular 正式用户；卡密体验 / 今日兑换 / 授权已撤销一律清凭据回登录页。
     */
    private suspend fun verifyAccess(credentials: Credentials, restoredSession: Boolean = false) {
        phase = Phase.LOADING
        try {
            val cardStatus = CardService.status(credentials.phone)
            if (!cardStatus.isRegular) {
                forceLogout("该账号未在网站白名单内。CAKOCHE 仅限授权用户使用，请联系站主开通。")
                return
            }
            phase = Phase.READY
        } catch (e: Throwable) {
            // 校验不到就不放行，避免断网 / 接口异常绕过白名单
            forceLogout("无法验证网站授权，请联网后重试。CAKOCHE 仅限白名单用户使用。")
            return
        }
        launchSafely {
            refreshStatus()
            startAccessMonitor()
        }
    }

    // ---- 登录 / 登出 ----

    fun loginCompleted(creds: Credentials) {
        errorMessage = null
        SharedStore.saveCredentials(creds)
        credentials = creds
        foregroundBeated = false
        launchSafely { verifyAccess(creds) }
    }

    fun logout() {
        SharedStore.saveCredentials(null)
        SharedStore.clearWidgetSnapshot()
        credentials = null
        status = null
        errorMessage = null
        stopAccessMonitor()
        phase = Phase.LOGGED_OUT
        launchSafely { CakocheGlanceWidget.refresh(CakocheApplication.instance) }
    }

    private fun forceLogout(message: String) {
        logout()
        errorMessage = message
    }

    // ---- 权限复查（每 60 秒 + 回前台各查一次）----

    private fun startAccessMonitor() {
        stopAccessMonitor()
        accessMonitor = launchSafely {
            while (isActive) {
                delay(60_000)
                recheckAccess()
            }
        }
    }

    private fun stopAccessMonitor() {
        accessMonitor?.cancel()
        accessMonitor = null
    }

    private suspend fun recheckAccess() {
        val creds = credentials ?: return
        if (phase != Phase.READY) return
        try {
            val cardStatus = CardService.status(creds.phone)
            if (!cardStatus.isRegular) {
                forceLogout("该账号已不在网站白名单内，已退出登录。")
                return
            }
            val ok = CardService.authStatus(creds.phone, creds.pin)
            if (ok == false) {
                forceLogout("账号授权已被撤销，请联系站主。")
            }
        } catch (_: Throwable) {
            // 复查接口异常不阻塞主流程
        }
    }

    // ---- 回前台 ----

    fun handleForeground() {
        if (phase != Phase.READY) return
        launchSafely {
            try {
                foregroundBeated = true
                refreshStatus()
                recheckAccess()
                credentials?.let { ACService.tryAutoRenew(it) }
            } catch (t: Throwable) {
                if (t is java.util.concurrent.CancellationException) throw t
                // 回前台刷新失败不影响使用
            }
        }
    }

    // ---- 车况刷新 ----

    fun refreshStatus() {
        val creds = credentials ?: return
        if (isRefreshing) return
        isRefreshing = true
        launchSafely {
            try {
                val (sts, _, updated) = CarService.refresh(creds)
                SharedStore.saveCredentials(updated)
                credentials = updated
                status = sts
                errorMessage = null
                // 同步桌面小组件快照（续航 / 油 / 电压 / 点火态 / 时间）
                SharedStore.saveWidgetSnapshot(
                    rangeKm = sts.remainingRangeKm,
                    fuelL = sts.fuelLeftLiters,
                    voltage = sts.batteryVoltage,
                    running = sts.engineRunning,
                    at = System.currentTimeMillis()
                )
                CakocheGlanceWidget.refresh(CakocheApplication.instance)
            } catch (e: Throwable) {
                if (e is java.util.concurrent.CancellationException) return@launchSafely
                errorMessage = e.localizedMessage ?: "刷新失败"
            } finally {
                isRefreshing = false
            }
        }
    }

    // ---- 控车指令下发 ----

    fun runCommand(command: CarCommand, temperature: Int? = null) {
        val creds = credentials ?: run {
            receipt = CakocheReceipt(command.displayName, false, "未登录", Date())
            return
        }
        if (executing != null) return
        executing = command
        launchSafely {
            val result: CommandResult = try {
                val isAC = command == CarCommand.OpenAir || command == CarCommand.CloseAir
                if (isAC && ACService.useNewChannel()) {
                    ACService.executeOfficial(command, creds, temperature)
                } else {
                    CarService.execute(command, creds)
                }
            } catch (e: Throwable) {
                val msg = e.localizedMessage ?: "指令下发失败"
                CommandResult(false, detailFor(command, isAC = e is ApiError, raw = msg))
            }
            val detail = if (result.ok) "已下发至车辆"
            else detailFor(command, isAC = result.message.contains("授权") || result.message.contains("40001"), raw = result.message)
            receipt = CakocheReceipt(command.displayName, result.ok, detail, Date())
            executing = null
        }
    }

    /**
     * 新版空调需要网站先开通授权。失败信息里的诊断串对用户无意义，
     * 命中「未开通 / 凭证 / 服务未注册」时给出可操作的引导。对齐 iOS CakocheControl.detail。
     */
    private fun detailFor(command: CarCommand, isAC: Boolean, raw: String): String {
        if (!isAC) return raw
        val needsAuth = listOf("开通", "凭证", "授权", "40001", "refresh", "未注册", "scope")
            .any { raw.contains(it, ignoreCase = true) }
        return if (needsAuth)
            "新版空调尚未在网站完成授权，请到「我的 → 新版空调授权」扫码开通或直接同步网站授权"
        else raw
    }
}
