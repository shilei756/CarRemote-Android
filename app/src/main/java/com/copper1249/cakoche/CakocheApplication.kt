package com.copper1249.cakoche

import android.app.Application
import android.os.Build
import android.util.Log
import com.copper1249.cakoche.storage.SharedStore
import com.copper1249.cakoche.ui.theme.CakocheFonts
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 应用入口：初始化存储与 Zpix 像素字体（等价 iOS AppDelegate 的 UIAppFonts 注册）。
 *
 * 关键约束：**onCreate 中绝不能抛出未捕获异常**。
 * 一旦这里抛异常，进程在启动瞬间就死，桌面图标会被系统判定为无效应用而消失，
 * 用户看到的现象就是「装完打不开、还没图标」。
 */
class CakocheApplication : Application() {

    companion object {
        /** 全局 Application 引用（供无 Context 的层更新小组件等场景使用）。 */
        @Volatile
        lateinit var instance: CakocheApplication
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        installCrashLogger()

        safely("SharedStore.init") { SharedStore.init(this) }
        safely("CakocheFonts.init") { CakocheFonts.init(this) }
    }

    private inline fun safely(stage: String, block: () -> Unit) {
        try {
            block()
        } catch (t: Throwable) {
            BootLog.record(this, stage, t)
        }
    }

    /** 记录未捕获异常到文件，便于用户回传定位（不改变系统默认崩溃行为）。 */
    private fun installCrashLogger() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                val sw = StringWriter()
                PrintWriter(sw).use { error.printStackTrace(it) }
                val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                val text = buildString {
                    append("time: ").append(time).append('\n')
                    append("thread: ").append(thread.name).append('\n')
                    append("device: ").append(Build.MANUFACTURER).append(' ')
                        .append(Build.MODEL).append(" / Android ").append(Build.VERSION.RELEASE)
                        .append(" (API ").append(Build.VERSION.SDK_INT).append(")\n\n")
                    append(sw.toString())
                }
                File(filesDir, "last_crash.txt").writeText(text)
                Log.e("CAKOCHE_CRASH", text)
            } catch (ignored: Throwable) {
            }
            previous?.uncaughtException(thread, error)
        }
    }
}
