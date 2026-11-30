package com.copper1249.cakoche

import android.content.Context
import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 启动期错误记录：把初始化阶段的异常写入独立 SharedPreferences，
 * 下次进界面时可直接显示出来 —— 用户截图即可定位问题，不必连电脑抓 logcat。
 */
object BootLog {
    private const val PREF = "cakoche_boot_log"
    private const val KEY = "last_boot_error"
    private const val TAG = "CAKOCHE_BOOT"

    fun record(context: Context, stage: String, t: Throwable) {
        Log.e(TAG, "启动阶段失败: $stage", t)
        try {
            val sp = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            val time = SimpleDateFormat("MM-dd HH:mm:ss", Locale.US).format(Date())
            val entry = "[$time] $stage\n${Log.getStackTraceString(t)}"
            val prev = sp.getString(KEY, null)
            val next = if (prev.isNullOrEmpty()) entry else "$prev\n\n$entry"
            // 只保留最后一万字符，避免无限增长
            sp.edit().putString(KEY, if (next.length > 10_000) next.takeLast(10_000) else next).apply()
        } catch (ignored: Throwable) {
        }
    }

    fun read(context: Context): String? = try {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY, null)
    } catch (t: Throwable) {
        null
    }

    fun clear(context: Context) {
        try {
            context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().remove(KEY).apply()
        } catch (ignored: Throwable) {
        }
    }
}
