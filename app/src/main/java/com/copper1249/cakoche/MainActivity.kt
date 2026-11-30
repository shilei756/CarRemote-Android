package com.copper1249.cakoche

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.util.TypedValue
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.copper1249.cakoche.data.model.CarCommand
import com.copper1249.cakoche.ui.CakocheApp
import java.io.File

class MainActivity : ComponentActivity() {

    private var appState: AppState? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 上次启动若在渲染阶段崩溃（同步 try/catch 抓不到的），这里先把原因显示出来
        if (savedInstanceState == null) {
            val crash = readRecentCrash()
            if (crash != null) {
                showCrashReport(crash)
                return
            }
        }

        try {
            enableEdgeToEdge()
        } catch (t: Throwable) {
            Log.w("CAKOCHE", "enableEdgeToEdge 失败，忽略", t)
        }

        try {
            val state = ViewModelProvider(this)[AppState::class.java]
            appState = state
            setContent {
                CakocheApp(appState = state)
            }
        } catch (t: Throwable) {
            Log.e("CAKOCHE", "界面初始化失败", t)
            BootLog.record(this, "MainActivity.setContent", t)
            showFatalText("CAKOCHE 启动失败", Log.getStackTraceString(t)) {
                // 无重试按钮：让用户直接截图反馈
            }
        }

        try {
            handleIntent(intent)
        } catch (t: Throwable) {
            Log.w("CAKOCHE", "处理启动 Intent 失败，忽略", t)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        try {
            handleIntent(intent)
        } catch (t: Throwable) {
            Log.w("CAKOCHE", "处理新 Intent 失败，忽略", t)
        }
    }

    override fun onResume() {
        super.onResume()
        try {
            appState?.handleForeground()
        } catch (t: Throwable) {
            Log.w("CAKOCHE", "回前台处理失败，忽略", t)
        }
    }

    /** 处理桌面小组件深链：携带 widget_cmd 时直接下发对应控车指令。 */
    private fun handleIntent(intent: Intent?) {
        val cmdRaw = intent?.getStringExtra("widget_cmd") ?: return
        val command = CarCommand.from(cmdRaw) ?: return
        val state = appState ?: return
        if (state.phase == AppState.Phase.READY) {
            state.runCommand(command)
        }
    }

    /** 读取 10 分钟内的崩溃记录（超过则视为历史残留，忽略）。 */
    private fun readRecentCrash(): String? = try {
        val f = File(filesDir, "last_crash.txt")
        if (!f.exists()) null
        else if (System.currentTimeMillis() - f.lastModified() > 10 * 60_000L) null
        else f.readText()
    } catch (t: Throwable) {
        null
    }

    /**
     * 上次崩溃回显页（纯 Android View，不依赖 Compose）。
     * 提供「仍然启动」按钮：清掉记录后重新走正常流程。
     */
    private fun showCrashReport(report: String) {
        val density = resources.displayMetrics.density
        val pad = (18 * density).toInt()

        val tv = TextView(this).apply {
            setTextColor(Color.parseColor("#EDEDED"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            setPadding(pad, pad, pad, pad)
            setTextIsSelectable(true)
            text = "上次启动崩溃了，下面是原因：\n\n$report"
        }
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(tv)
        }
        val retry = Button(this).apply {
            text = "仍然尝试启动"
            setOnClickListener {
                try {
                    File(filesDir, "last_crash.txt").delete()
                } catch (t: Throwable) {
                }
                recreate()
            }
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            addView(
                scroll,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
                )
            )
            addView(
                retry,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }
        setContentView(root)
    }

    /** 通用纯文本错误页（不依赖 Compose）。 */
    private fun showFatalText(title: String, detail: String, onRetry: (() -> Unit)?) {
        try {
            val density = resources.displayMetrics.density
            val pad = (18 * density).toInt()
            val tv = TextView(this).apply {
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.BLACK)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
                setPadding(pad, pad * 2, pad, pad)
                setTextIsSelectable(true)
                text = "$title\n\n$detail"
            }
            val scroll = ScrollView(this).apply {
                setBackgroundColor(Color.BLACK)
                addView(tv)
            }
            val root = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.BLACK)
                addView(
                    scroll,
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
                    )
                )
                if (onRetry != null) {
                    addView(
                        Button(this@MainActivity).apply {
                            text = "重试"
                            setOnClickListener { onRetry() }
                        },
                        LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        )
                    )
                }
            }
            setContentView(root)
        } catch (ignored: Throwable) {
        }
    }

    companion object {
        /** 小组件按钮点击 → 深链回 App 执行指令。 */
        fun widgetCommandIntent(cmd: String): Intent =
            Intent("app.copper1249.cakoche.WIDGET_COMMAND").apply {
                setPackage("app.copper1249.cakoche")
                putExtra("widget_cmd", cmd)
            }

        fun start(context: Context): Intent =
            Intent(context, MainActivity::class.java)
    }
}
