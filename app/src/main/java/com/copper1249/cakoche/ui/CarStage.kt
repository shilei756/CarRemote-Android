package com.copper1249.cakoche.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.util.Log
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.RenderProcessGoneDetail
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.copper1249.cakoche.CakocheApplication
import com.copper1249.cakoche.data.model.CarStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayInputStream

/**
 * 3D 真车模舞台（WebView + three.js，复用 12 款 GLB）。
 *
 * 1.2.12 最终方案（显示权反转）：
 * - **默认显示 Compose 序列帧车模**（车外 16 视角/车内 8 视角，可拖拽旋转、自动转动）
 *   ——它是纯 Compose 绘制，不经过 WebView 合成，在任何 ROM 上都必然可见；
 * - WebView 在底层持续加载真 3D；只有当「JS 帧缓冲自检通过」且
 *   「PixelCopy 屏幕级截屏确认内容真的上了屏」时，才隐藏序列帧、露出真 3D；
 * - 任何环节不确定 → 保持序列帧。宁可少一层 3D 特效，绝不给用户留白。
 */
@Composable
fun CarStage(
    modelName: String,
    isCockpit: Boolean,
    status: CarStatus?,
    modifier: Modifier = Modifier
) {
    val controller = remember { CarStageController() }
    val baseName = modelName.substringBeforeLast(".glb", modelName)

    // 兜底静态图（序列帧尚未解码完成时显示）
    var fallback by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(baseName) {
        fallback = withContext(Dispatchers.IO) { controller.loadFallback(baseName) }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // 底层：WebView 真 3D（只有屏幕级验证通过后才会被看见）
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val view = controller.create(ctx)
                (view as? WebView)?.loadUrl("https://appassets.local/3d/car.html")
                view
            },
            update = { _ ->
                controller.loadModel(modelName)
                controller.setCockpit(isCockpit)
                status?.let { controller.setStatus(it) }
            }
        )
        // 顶层：序列帧车模（默认可见；探测期间与真 3D 转正后隐藏）
        if (!controller.screenVerified.value && !controller.probe.value) {
            FramesCar(
                modelId = baseName,
                cockpit = isCockpit,
                modifier = Modifier.fillMaxSize(),
                fallback = fallback
            )
        }
        // 诊断文字（仅异常时出现）
        controller.uiStatus.value?.let { msg ->
            Text(
                text = msg,
                color = Color(0x99282828),
                fontSize = 11.sp,
                lineHeight = 15.sp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp)
            )
        }
    }
}

class CarStageController {

    /** 诊断信息（Compose 可观察；null = 隐藏）。 */
    val uiStatus = mutableStateOf<String?>(null)

    /**
     * 屏幕级验证通过：JS 帧缓冲自检 + PixelCopy 屏幕截屏双重确认，
     * 真 3D 确实显示在屏幕上了。此前任何单靠 JS/截屏一环的判定都被证明会误判。
     */
    val screenVerified = mutableStateOf(false)

    /**
     * 探测中：暂时隐藏序列帧，让 PixelCopy 截到 WebView 的真实画面。
     * 1.2.12 的漏洞：截屏时序列帧还叠在上面，截到自己画的车，误判 WebView 上屏。
     * 探测期间舞台短暂为空（约 1 秒），探测结束立即恢复序列帧或转正真 3D。
     */
    val probe = mutableStateOf(false)

    private var webView: WebView? = null

    /** 页面是否已就绪（window.CakocheCar 可用）。 */
    @Volatile private var pageReady = false

    /** 期望的模型 / 座舱态 / 车况（页面未就绪时先缓存）。 */
    @Volatile private var wantedModel: String = ""
    @Volatile private var wantedCockpit: Boolean = false
    @Volatile private var wantedStatusJson: String? = null

    /** 已成功下发到页面的值（避免重复下发）。 */
    @Volatile private var sentModel: String? = null
    @Volatile private var sentCockpit: Boolean? = null
    @Volatile private var sentStatusJson: String? = null

    /** 读取兜底车模图（assets/3d/fallback/<id>.png，与 WebView 同一渲染管线离线生成）。 */
    fun loadFallback(modelId: String): Bitmap? = try {
        CakocheApplication.instance.assets.open("3d/fallback/$modelId.png")
            .use { BitmapFactory.decodeStream(it) }
    } catch (e: Exception) {
        null
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun create(context: Context): android.view.View {
        val wv = try {
            WebView(context)
        } catch (e: Throwable) {
            // WebView 不可用（ROM 未启用 Android System WebView 等）：序列帧继续显示
            Log.e("CAKOCHE_3D", "WebView 创建失败", e)
            uiStatus.value = null
            return NoWebWebView(context)
        }
        wv.settings.javaScriptEnabled = true
        wv.settings.domStorageEnabled = true
        wv.settings.allowFileAccess = true
        wv.settings.allowFileAccessFromFileURLs = true
        wv.settings.allowUniversalAccessFromFileURLs = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            wv.settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        }
        // 实底背景：透明 WebView 在部分 ROM 上整块不合成
        wv.setBackgroundColor(0xFFFFFFFF.toInt())
        // 注意：绝不给 WebView 设 LAYER_TYPE_HARDWARE——GPU functor 内容在硬件层上
        // 会整块丢失，这正是此前真机 3D 全白的元凶。保持默认 NONE。
        wv.addJavascriptInterface(Bridge(this), "CakocheBridge")

        wv.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                onPageReady()
            }

            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val url = request?.url?.toString() ?: return null
                // 1.2.8b：页面与全部资源走 appassets.local 假域名（部分 ROM 对 file:// 页面不渲染）
                if (request.url?.host == "appassets.local") {
                    val path = request.url?.path?.removePrefix("/") ?: return null
                    if (path.isNotEmpty()) return serveAsset(view, path)
                }
                // 兼容：file:// 页面下的 GLB XHR 也直读 assets
                if (url.endsWith(".glb", ignoreCase = true)) {
                    return serveAsset(view, "3d/models/${url.substringAfterLast("/")}")
                }
                return null
            }

            override fun onReceivedError(
                view: WebView?, request: WebResourceRequest?, error: android.webkit.WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame == true) {
                    uiStatus.value = "页面加载失败: ${error?.description ?: "未知错误"}"
                }
            }

            override fun onReceivedHttpError(
                view: WebView?, request: WebResourceRequest?, errorResponse: WebResourceResponse?
            ) {
                super.onReceivedHttpError(view, request, errorResponse)
                if (request?.isForMainFrame == true) {
                    uiStatus.value = "页面 HTTP 错误: ${errorResponse?.statusCode ?: "?"}"
                }
            }

            override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                Log.e("CAKOCHE_3D", "WebView 渲染进程崩溃 didCrash=${detail?.didCrash()}")
                uiStatus.value = null
                screenVerified.value = false
                probe.value = false   // 序列帧顶上
                return true
            }
        }

        wv.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (newProgress < 100 && uiStatus.value == null) {
                    uiStatus.value = "3D 页面加载中 $newProgress%"
                } else if (newProgress >= 100 && uiStatus.value?.startsWith("3D 页面加载中") == true) {
                    uiStatus.value = null
                }
            }

            override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                val m = consoleMessage ?: return super.onConsoleMessage(consoleMessage)
                if (m.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                    Log.e("CAKOCHE_3D", "JS: ${m.message()} @${m.sourceId()?.substringAfterLast("/")}:${m.lineNumber()}")
                    // three.js 的渲染报错多为 ERROR 级 console 输出
                    if (uiStatus.value == null || uiStatus.value?.startsWith("3D 页面") == true) {
                        uiStatus.value = "JS 错误: ${m.message().take(90)}"
                    }
                }
                return super.onConsoleMessage(consoleMessage)
            }
        }

        webView = wv
        return wv
    }

    /** WebView 不可用时的占位视图（不承载任何内容，兜底图由 Compose 层显示）。 */
    private class NoWebWebView(context: Context) : android.view.View(context)

    /** 把 assets/<path> 作为 HTTP 响应回给 WebView（假域名资源映射）。 */
    private fun serveAsset(view: WebView?, path: String): WebResourceResponse? = try {
        val stream = view?.context?.assets?.open(path)
        val (mime, encoding) = when {
            path.endsWith(".html") || path.endsWith(".htm") -> "text/html" to "utf-8"
            path.endsWith(".js") -> "application/javascript" to "utf-8"
            path.endsWith(".glb") -> "model/gltf-binary" to null
            path.endsWith(".png") -> "image/png" to null
            path.endsWith(".ttf") -> "font/ttf" to null
            else -> "application/octet-stream" to null
        }
        WebResourceResponse(mime, encoding, stream)
    } catch (e: Exception) {
        Log.w("CAKOCHE_3D", "资源拦截失败: $path", e)
        if (path.endsWith(".glb")) uiStatus.value = "车模文件缺失: ${path.substringAfterLast("/")}"
        null
    }

    /** 页面就绪：轮询确认 window.CakocheCar 存在后重放所有缓存调用。 */
    fun onPageReady() {
        pageReady = true
        verifyAndFlush(retries = 20)
    }

    /** onPageFinished 时脚本可能尚未执行完，主动轮询确认桥对象已就绪（最多 10 秒）。 */
    private fun verifyAndFlush(retries: Int) {
        val wv = webView ?: return
        wv.post {
            if (!pageReady) return@post
            wv.evaluateJavascript("(function(){return !!window.CakocheCar})()") { r ->
                if (r?.contains("true") == true) {
                    wv.post { flushAll() }
                } else if (retries > 0) {
                    android.os.Handler(android.os.Looper.getMainLooper())
                        .postDelayed({ verifyAndFlush(retries - 1) }, 500)
                } else if (uiStatus.value == null) {
                    uiStatus.value = "页面脚本未执行（CakocheCar 未定义）"
                }
            }
        }
    }

    private fun flushAll() {
        flushModel()
        flushCockpit()
        flushStatus()
    }

    fun loadModel(name: String) {
        // 兼容传入 "c589.glb" / "c211_Int_P.glb" 等带后缀文件名：
        // 页面会自己补 .glb，这里必须剥掉，否则请求 models/xxx.glb.glb 必然 404
        val clean = name.substringBeforeLast(".glb", name).substringBeforeLast(".GLB", name)
        if (clean == wantedModel) return
        wantedModel = clean
        flushModel()
    }

    fun setCockpit(on: Boolean) {
        wantedCockpit = on
        flushCockpit()
    }

    fun setStatus(status: CarStatus) {
        val dw = status.doorsAndWindows
        wantedStatusJson = JSONObject().apply {
            put("doorsAndWindows", JSONObject().apply {
                put("leftFrontDoorUnlocked", dw.leftFrontDoorUnlocked)
                put("rightFrontDoorUnlocked", dw.rightFrontDoorUnlocked)
                put("leftRearDoorUnlocked", dw.leftRearDoorUnlocked)
                put("rightRearDoorUnlocked", dw.rightRearDoorUnlocked)
                put("trunkUnlocked", dw.trunkUnlocked)
                put("hoodUnlocked", dw.hoodUnlocked)
                put("leftFrontWindowOpen", dw.leftFrontWindowOpen)
                put("rightFrontWindowOpen", dw.rightFrontWindowOpen)
                put("leftRearWindowOpen", dw.leftRearWindowOpen)
                put("rightRearWindowOpen", dw.rightRearWindowOpen)
                put("sunroofOpen", dw.sunroofOpen)
            })
        }.toString()
        flushStatus()
    }

    private fun flushModel() {
        val wv = webView ?: return
        val model = wantedModel
        if (model.isEmpty() || model == sentModel) return
        if (!pageReady) return
        sentModel = model
        wv.post {
            wv.evaluateJavascript(
                "if(window.CakocheCar) CakocheCar.loadModel('$model'); else console.warn('CakocheCar missing');"
            ) {}
        }
    }

    private fun flushCockpit() {
        val wv = webView ?: return
        val on = wantedCockpit
        if (on == sentCockpit) return
        if (!pageReady) return
        sentCockpit = on
        wv.post {
            wv.evaluateJavascript("if(window.CakocheCar) CakocheCar.setCockpit($on);") {}
        }
    }

    private fun flushStatus() {
        val wv = webView ?: return
        val json = wantedStatusJson ?: return
        if (json == sentStatusJson) return
        if (!pageReady) return
        sentStatusJson = json
        wv.post {
            wv.evaluateJavascript("if(window.CakocheCar) CakocheCar.setStatus($json);") {}
        }
    }

    /** JS 桥：接收页面就绪 / 加载结果信号。 */
    private class Bridge(private val owner: CarStageController) {
        @JavascriptInterface
        fun onReady() {
            owner.onPageReady()
        }

        @JavascriptInterface
        fun onModelLoaded(name: String?) {
            Log.d("CAKOCHE_3D", "车模已加载: $name")
            owner.onJsModelLoaded()
        }

        @JavascriptInterface
        fun onModelLoadedInfo(name: String?, meshes: Int) {
            Log.d("CAKOCHE_3D", "车模已加载: $name, meshes=$meshes")
            owner.onJsModelLoaded()
        }

        @JavascriptInterface
        fun onModelError(msg: String?) {
            Log.e("CAKOCHE_3D", "车模加载失败: $msg")
            owner.onJsModelFailed()
        }

        /** JS 端 gl.readPixels 真实渲染自检结果。 */
        @JavascriptInterface
        fun onRenderVerified(ok: Boolean, ratio: Float, info: String?) {
            owner.onRenderVerified(ok, ratio, info)
        }
    }

    /**
     * JS 回报车模加载成功：等页面 0.7 秒后的 gl.readPixels 自检回调。
     * 6 秒还没等到回调 → 结束探测，序列帧恢复显示。
     */
    fun onJsModelLoaded() {
        val wv = webView ?: return
        wv.postDelayed({
            if (!screenVerified.value && probe.value) {
                Log.w("CAKOCHE_3D", "等待自检超时：恢复序列帧车模")
                probe.value = false
            }
        }, 6000)
    }

    /**
     * JS 帧缓冲自检结果。注意：这里通过 ≠ 屏幕上真的有内容——
     * 该机型的 WebView 能渲染进 GPU 缓冲却不合成上屏（1.2.11 全白的根因）。
     * 所以自检通过后：先隐藏序列帧（进入探测态，让截屏截到 WebView 的真实画面，
     * 而不是截到自己叠上去的序列帧车——1.2.12 的漏洞），再 PixelCopy 屏幕级确认。
     */
    fun onRenderVerified(ok: Boolean, ratio: Float, info: String?) {
        Log.d("CAKOCHE_3D", "渲染自检: ok=$ok ratio=$ratio% info=$info")
        if (ok) {
            val wv = webView ?: return
            probe.value = true
            // 等 Compose 完成隐藏序列帧的重组与合成，再截屏
            wv.postDelayed({ pixelVerify() }, 900)
        } else {
            Log.w("CAKOCHE_3D", "WebGL 帧缓冲为空：保持序列帧车模")
        }
    }

    /** JS 回报加载失败：结束探测，序列帧保持显示。 */
    fun onJsModelFailed() {
        Log.w("CAKOCHE_3D", "车模加载失败：保持序列帧车模")
        probe.value = false
    }

    /** 从 Context 链里找 Activity（PixelCopy 需要窗口）。 */
    private fun findActivity(ctx: android.content.Context?): android.app.Activity? {
        var c = ctx
        while (c != null) {
            if (c is android.app.Activity) return c
            c = (c as? android.content.ContextWrapper)?.baseContext
        }
        return null
    }

    /**
     * PixelCopy 屏幕级验证：截取**整个窗口**（窗口坐标系，杜绝 1.2.10 的
     * 屏幕坐标/窗口坐标换算错误），再按 WebView 在窗口内的位置裁剪分析。
     * 与底下的序列帧车模不同（序列帧已被隐藏不可能，此时序列帧仍在显示）——
     * 若截到的区域与纸白底色几乎无差异，说明 WebView 内容根本没上屏，维持序列帧。
     */
    private fun pixelVerify() {
        val wv = webView ?: return
        if (Build.VERSION.SDK_INT < 26) { probe.value = false; return }   // 低版本：恢复序列帧
        val activity = findActivity(wv.context) ?: run { probe.value = false; return }
        if (!wv.isAttachedToWindow) { probe.value = false; return }
        wv.post {
            try {
                val decor = activity.window.decorView
                val winW = decor.width
                val winH = decor.height
                if (winW <= 0 || winH <= 0 || wv.width <= 0 || wv.height <= 0) {
                    probe.value = false   // 任何异常退出都必须恢复序列帧
                    return@post
                }
                val full = Bitmap.createBitmap(winW, winH, Bitmap.Config.ARGB_8888)
                android.view.PixelCopy.request(
                    activity.window, full,
                    { result ->
                        try {
                            if (result != android.view.PixelCopy.SUCCESS) {
                                Log.w("CAKOCHE_3D", "PixelCopy 失败 code=$result：恢复序列帧车模")
                                probe.value = false
                                return@request
                            }
                            val loc = IntArray(2)
                            wv.getLocationInWindow(loc)   // 窗口坐标（与截取坐标系一致）
                            val x = loc[0].coerceIn(0, winW - 1)
                            val y = loc[1].coerceIn(0, winH - 1)
                            val w = minOf(wv.width, winW - x)
                            val h = minOf(wv.height, winH - y)
                            if (w < 20 || h < 20) { probe.value = false; return@request }
                            val crop = Bitmap.createBitmap(full, x, y, w, h)
                            analyzeScreen(crop)
                        } catch (e: Throwable) {
                            Log.w("CAKOCHE_3D", "截屏分析异常：恢复序列帧车模", e)
                            probe.value = false
                        } finally {
                            full.recycle()
                        }
                    },
                    android.os.Handler(android.os.Looper.getMainLooper())
                )
            } catch (e: Throwable) {
                Log.w("CAKOCHE_3D", "PixelCopy 校验异常：恢复序列帧车模", e)
                probe.value = false
            }
        }
    }

    /** 分析屏幕截到的 WebView 区域：确有内容才转正真 3D，否则恢复序列帧。 */
    private fun analyzeScreen(bmp: Bitmap) {
        try {
            val w = bmp.width
            val h = bmp.height
            var diff = 0
            var sampled = 0
            val stepX = maxOf(1, w / 150)
            val stepY = maxOf(1, h / 150)
            var y = h / 10
            while (y < h * 9 / 10) {
                var x = w / 10
                while (x < w * 9 / 10) {
                    val p = bmp.getPixel(x, y)
                    val r = (p shr 16) and 0xFF
                    val g = (p shr 8) and 0xFF
                    val b = p and 0xFF
                    sampled++
                    if (kotlin.math.abs(r - 250) > 26 || kotlin.math.abs(g - 250) > 26
                        || kotlin.math.abs(b - 248) > 26) diff++
                    x += stepX
                }
                y += stepY
            }
            bmp.recycle()
            val ratio = if (sampled == 0) 0f else diff.toFloat() / sampled
            Log.d("CAKOCHE_3D", "屏幕级校验: diff=$diff/$sampled (${ratio * 100}%)")
            if (ratio >= 0.02f) {
                Log.d("CAKOCHE_3D", "真 3D 已确认上屏，隐藏序列帧")
                uiStatus.value = null
                screenVerified.value = true
                probe.value = false
            } else {
                Log.w("CAKOCHE_3D", "WebView 内容未上屏（合成异常）：恢复序列帧车模")
                probe.value = false
            }
        } catch (e: Throwable) {
            Log.w("CAKOCHE_3D", "屏幕校验异常：恢复序列帧车模", e)
            probe.value = false
        }
    }
}
