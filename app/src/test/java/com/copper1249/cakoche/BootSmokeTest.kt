package com.copper1249.cakoche

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.copper1249.cakoche.data.ApiError
import com.copper1249.cakoche.data.model.Credentials
import com.copper1249.cakoche.storage.SharedStore
import com.copper1249.cakoche.ui.theme.CakocheFonts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 启动链路冒烟测试：验证在「AndroidKeyStore 不可用」的最坏环境下，
 * Application 初始化、存储降级、状态机构造都不会抛异常。
 *
 * 这正是「装完打不开」要排除的路径。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], manifest = Config.NONE)
class BootSmokeTest {

    @Test
    fun application_onCreate_doesNotThrow() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        // 手动重放一遍初始化，模拟真实 Application.onCreate
        SharedStore.init(app)
        CakocheFonts.init(app)
        assertNotNull(app)
        assertNotNull("字体族必须有值（失败也要有默认值）", CakocheFonts.ZpixFamily)
    }

    @Test
    fun sharedStore_roundTrip_works_without_keystore() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        SharedStore.init(app)

        SharedStore.saveCredentials(
            Credentials("13800000000", "123456", "ref-token-abc", "access-xyz", null)
        )
        val loaded = SharedStore.loadCredentials()
        assertNotNull("凭据应能读回（明文降级路径）", loaded)
        assertEquals("13800000000", loaded!!.phone)
        assertEquals("123456", loaded.pin)
        assertEquals("ref-token-abc", loaded.refToken)

        SharedStore.saveCredentials(null)
        assertEquals(null, SharedStore.loadCredentials())
    }

    @Test
    fun sharedStore_settings_and_model_have_defaults() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        SharedStore.init(app)

        val settings = SharedStore.loadSettings()
        assertTrue("小组件按钮必须有默认值", settings.widgetCommands.isNotEmpty())

        val model = SharedStore.loadSelectedModel()
        assertEquals("c211", model)
    }

    @Test
    fun appState_constructs_and_falls_back_to_login() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        SharedStore.init(app)
        SharedStore.saveCredentials(null)

        val state = AppState()
        assertEquals(
            "无凭据时必须进入登录态而不是崩溃",
            AppState.Phase.LOGGED_OUT,
            state.phase
        )
    }

    @Test
    fun apiError_isCaughtByStandardExceptionHandler() {
        // 回归测试：业务兜底普遍写 catch (e: Exception)。
        // 曾经 ApiError 继承 Throwable，导致「未绑定车辆」这类业务错误穿透兜底、
        // 直接崩掉进程（登录后刷新车况即闪退的真实原因）。
        var caught = false
        var message = ""
        try {
            throw ApiError.Server("未获取到车辆信息，请确认账号已绑定车辆")
        } catch (e: Exception) {
            caught = true
            message = e.message ?: ""
        }
        assertTrue("ApiError 必须能被 catch (e: Exception) 捕获", caught)
        assertEquals("未获取到车辆信息，请确认账号已绑定车辆", message)
    }

    @Test
    fun apiError_subclasses_areAllExceptions() {
        val errors = listOf(
            ApiError.InvalidURL,
            ApiError.Network("timeout"),
            ApiError.Http(500, "boom"),
            ApiError.Server("bad"),
            ApiError.Decode("json"),
            ApiError.NotLoggedIn
        )
        errors.forEach { assertTrue("${it.javaClass.simpleName} 必须是 Exception", it is Exception) }
    }
}
