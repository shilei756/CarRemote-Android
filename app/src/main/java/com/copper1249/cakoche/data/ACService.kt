package com.copper1249.cakoche.data

import com.copper1249.cakoche.data.model.ACMode
import com.copper1249.cakoche.data.model.ACQRCode
import com.copper1249.cakoche.data.model.ACQRStatus
import com.copper1249.cakoche.data.model.CarCommand
import com.copper1249.cakoche.data.model.CarInfo
import com.copper1249.cakoche.data.model.CommandResult
import com.copper1249.cakoche.data.model.Credentials
import com.copper1249.cakoche.storage.SharedStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.util.Date

/**
 * 空调官方正版链路（与网页版 newAC 完全一致）：
 * 1. 站内 /api/open/token 换取开放平台 refresh_token
 * 2. 开放平台 /oauth/token 刷新 access_token
 * 3. open.car-control/{cmd} 下发指令
 * 与 iOS CarCore/Services/ACService.swift 对齐。
 */
object ACService {

    private const val OPEN_CLIENT_ID = "b235afd313004785bfde580c188c47bb"
    private const val OPEN_CLIENT_SECRET = "YjIzNWFmZDMxMzAwNDc4NQ=="

    /** 空调指令是否走「新版空调通道」（CAKOCHE 恒走新版）。 */
    fun useNewChannel(): Boolean {
        return SharedStore.loadACMode() == ACMode.NEW || true // CAKOCHE 恒定新版
    }

    fun isCakoche(): Boolean =
        ApiConfig.packageName == "app.copper1249.cakoche"

    // ---- 扫码开通 ----

    /** 申请开通二维码。 */
    suspend fun requestQRCode(phone: String, force: Boolean = false): ACQRCode = withContext(Dispatchers.IO) {
        val url = URL(ApiConfig.siteBaseURL() + "/api/ac/qrcode")
        val obj = ApiClient.postJSON(url, mapOf("phone" to phone, "force" to force))
        val dict = obj.asObject() ?: throw ApiError.Server("二维码生成失败")
        if (dict.bool("success") != true)
            throw ApiError.Server(dict.string("message") ?: "二维码生成失败")
        var imageData: ByteArray? = null
        var imageURL: String? = null
        val qr = dict.string("qrcode") ?: ""
        when {
            qr.startsWith("data:image") -> {
                val base64 = qr.substringAfter(",")
                imageData = android.util.Base64.decode(base64, android.util.Base64.DEFAULT)
            }
            qr.startsWith("http") -> imageURL = qr
            else -> imageData = runCatching { android.util.Base64.decode(qr, android.util.Base64.DEFAULT) }.getOrNull()
        }
        val id = dict.string("qrcode_id") ?: throw ApiError.Server("二维码数据异常")
        return@withContext ACQRCode(
            imageData = imageData, imageURL = imageURL, id = id,
            ttl = dict.int("ttl") ?: 180,
            hasExisting = dict.bool("has_existing") ?: false
        )
    }

    /** 轮询扫码状态。 */
    suspend fun pollStatus(qrcodeId: String): ACQRStatus = withContext(Dispatchers.IO) {
        val url = buildUrl(ApiConfig.siteBaseURL() + "/api/ac/status", mapOf("qrcode_id" to qrcodeId))
        val obj = ApiClient.getJSON(url)
        val dict = obj.asObject() ?: throw ApiError.Server("二维码已失效")
        if (dict.bool("success") != true)
            throw ApiError.Server(dict.string("message") ?: "二维码已失效")
        val result = ACQRStatus.from(dict.string("result") ?: "unauthorized")
        return@withContext ACQRStatus(result, dict.string("refresh_token"))
    }

    // ---- 网站授权通道（CAKOCHE 空调授权统一入口） ----

    /** 直接调用站主网站的授权通道：同步网站已保存的凭证到本机。 */
    suspend fun syncWebsiteAuthorization(credentials: Credentials): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val valid = AuthService.validAccessToken(credentials)
        val authorizeToken = valid.first
        SharedStore.saveCredentials(valid.second)
        val url = URL(ApiConfig.siteBaseURL() + "/api/open/token")
        val obj = ApiClient.postJSON(url, mapOf("phone" to credentials.phone, "authorize_token" to authorizeToken))
        val dict = obj.asObject() ?: return@withContext false to "网站授权响应异常"
        val refreshToken = dict.string("refresh_token")
        if (dict.bool("success") != true || refreshToken.isNullOrEmpty()) {
            val hint = dict.string("message") ?: "该账号尚未在网站开通新版空调授权，请先扫码开通"
            return@withContext false to hint
        }
        SharedStore.saveACOpenRefreshToken(refreshToken)
        return@withContext try {
            val (_, rotated, _) = renewOpenToken(refreshToken)
            if (!rotated.isNullOrEmpty()) SharedStore.saveACOpenRefreshToken(rotated)
            val days = SharedStore.loadACActivationExpire()?.let {
                maxOf(0, ((it.time - Date().time) / 86_400_000).toInt())
            }
            true to (days?.let { "已同步网站授权 · 剩余 $it 天" } ?: "已同步网站授权")
        } catch (e: Exception) {
            true to "已同步网站授权（校验稍后自动完成）"
        }
    }

    /** 当前网站授权状态文案。 */
    fun websiteAuthorizationText(): String {
        val expire = SharedStore.loadACActivationExpire()
        return if (expire != null && expire.time > Date().time)
            "已授权 · 剩余 ${maxOf(0, ((expire.time - Date().time) / 86_400_000).toInt())} 天"
        else "未开通 / 未同步"
    }

    // ---- 开放平台令牌刷新 ----

    /** 用 refresh_token 向长安开放平台换取 access_token，并自动保存轮换后的新 refresh_token。 */
    suspend fun renewOpenToken(refreshToken: String): Triple<String, String?, String?> = withContext(Dispatchers.IO) {
        val form = ApiClient.formData(
            listOf(
                "redict_uri" to "", "refresh_token" to refreshToken,
                "grant_type" to "refresh_token", "client_secret" to OPEN_CLIENT_SECRET,
                "client_id" to OPEN_CLIENT_ID
            )
        )
        val obj = ApiClient.request(
            URL(ApiConfig.changanOpenOAuthURL), method = "POST",
            headers = mapOf("Content-Type" to "application/x-www-form-urlencoded"),
            body = form.toByteArray(Charsets.UTF_8)
        )
        val dict = obj.asObject()
            ?: throw ApiError.Server("刷新失败")
        val token = dict.string("access_token")
            ?: throw ApiError.Server(dict.string("error") ?: "刷新失败")
        val rotated = dict.string("refresh_token")
        if (!rotated.isNullOrEmpty()) SharedStore.saveACOpenRefreshToken(rotated)
        if (dict.int("refresh_token_expire_in") != null) {
            val expireIn = dict.int("refresh_token_expire_in")!!
            SharedStore.saveACActivationExpire(Date(System.currentTimeMillis() + expireIn * 1000L))
        }
        return@withContext Triple(token, rotated, dict.string("scope"))
    }

    /** 新版空调到期自动续期。 */
    suspend fun tryAutoRenew(credentials: Credentials, thresholdDays: Int = 7) = withContext(Dispatchers.IO) {
        val remaining = activationRemainingDays(credentials) ?: return@withContext
        if (remaining > thresholdDays) return@withContext
        val refreshToken = SharedStore.loadACOpenRefreshToken() ?: return@withContext
        try {
            renewOpenToken(refreshToken)
        } catch (e: Exception) {
            SharedStore.saveACOpenRefreshToken(null)
        }
    }

    /** 新版空调开通剩余天数。 */
    suspend fun activationRemainingDays(credentials: Credentials): Int? = withContext(Dispatchers.IO) {
        SharedStore.loadACActivationExpire()?.let { cached ->
            if (cached.time > Date().time)
                return@withContext maxOf(0, ((cached.time - Date().time) / 86_400_000).toInt())
        }
        val (authorizeToken, updated) = AuthService.validAccessToken(credentials)
        SharedStore.saveCredentials(updated)
        val tokenURL = URL(ApiConfig.siteBaseURL() + "/api/open/token")
        val tokenObj = ApiClient.postJSON(tokenURL, mapOf("phone" to credentials.phone, "authorize_token" to authorizeToken))
        val tokenDict = tokenObj.asObject() ?: return@withContext null
        if (tokenDict.bool("success") != true) return@withContext null
        val refreshToken = tokenDict.string("refresh_token") ?: return@withContext null
        val (_, _, _) = renewOpenToken(refreshToken)
        val expire = SharedStore.loadACActivationExpire() ?: return@withContext null
        return@withContext maxOf(0, ((expire.time - Date().time) / 86_400_000).toInt())
    }

    // ---- 指令下发（新版空调通道） ----

    /**
     * 通过长安开放平台执行空调指令（网页版 newAC）。
     * 每个 token × 每个 carId 依次尝试，40001（服务未注册）换下一个组合。
     */
    suspend fun executeOfficial(
        command: CarCommand, credentials: Credentials, temperature: Int? = null
    ): CommandResult = withContext(Dispatchers.IO) {
        val (authorizeToken, updated) = AuthService.validAccessToken(credentials)
        SharedStore.saveCredentials(updated)

        var diag = ""
        var cars = CarService.fetchCars(authorizeToken)
        try {
            val siriObj = ApiClient.postJSON(
                URL(ApiConfig.siteBaseURL() + "/api/siri/cars"),
                mapOf("phone" to credentials.phone, "pin" to credentials.pin)
            )
            val siriDict = siriObj.asObject()
            if (siriDict?.bool("success") == true) {
                val array = siriDict["cars"] as? List<*>
                val serverCars = array?.mapNotNull { item ->
                    val m = (item as? Map<*, *>)?.mapKeys { it.key.toString() } ?: return@mapNotNull null
                    val id = m.string("carId") ?: return@mapNotNull null
                    CarInfo(id, m.string("name") ?: "")
                }
                if (!serverCars.isNullOrEmpty()) {
                    diag += "serverCars=${serverCars.joinToString(",") { it.carId }}; "
                    val clientIds = cars.map { it.carId }.toSet()
                    cars = serverCars + cars.filter { it.carId !in clientIds }
                }
            }
        } catch (e: Exception) {
            diag += "siriCars.err=${e.message}; "
        }
        if (cars.isEmpty()) throw ApiError.Server("未获取到车辆信息")

        val tokenCandidates = mutableListOf<Pair<String, String>>()

        // A0. 本地最新轮换 token
        SharedStore.loadACOpenRefreshToken()?.let { localRT ->
            try {
                val (token, _, scope) = renewOpenToken(localRT)
                tokenCandidates.add("localtoken" to token)
                diag += "A0.scope=${scope ?: "?"}; "
            } catch (e: Exception) {
                diag += "A0.err=${e.message}; "
                SharedStore.saveACOpenRefreshToken(null)
            }
        }

        // A. 网页版同款链路
        try {
            val tokenObj = ApiClient.postJSON(
                URL(ApiConfig.siteBaseURL() + "/api/open/token"),
                mapOf("phone" to credentials.phone, "authorize_token" to authorizeToken)
            )
            val rawText = (tokenObj as? org.json.JSONObject)?.toString() ?: "?"
            val tokenDict = tokenObj.asObject()
            if (tokenDict?.bool("success") == true) {
                val rt = tokenDict.string("refresh_token")
                if (!rt.isNullOrEmpty()) {
                    val (token, _, scope) = renewOpenToken(rt)
                    tokenCandidates.add("webtoken" to token)
                    diag += "A.scope=${scope ?: "?"}; "
                }
            } else {
                diag += "A.fail=${rawText.take(80)}; "
            }
        } catch (e: Exception) { diag += "A.err=${e.message}; " }

        // B. 登录链
        try {
            val loginObj = ApiClient.postJSON(
                URL(ApiConfig.siteBaseURL() + "/api/open/login"),
                mapOf("phone" to credentials.phone, "authorize_token" to authorizeToken)
            )
            val loginDict = loginObj.asObject()
            if (loginDict?.bool("success") == true) {
                val rt = loginDict.string("refresh_token")
                if (!rt.isNullOrEmpty()) {
                    val (token, _, scope) = renewOpenToken(rt)
                    tokenCandidates.add("logintoken" to token)
                    diag += "B.scope=${scope ?: "?"}; "
                }
            }
        } catch (e: Exception) { diag += "B.err=${e.message}; " }

        // C. inCall 授权码直用
        tokenCandidates.add("authorizetoken" to authorizeToken)

        val openCmd = command.openPlatformCmd
        val executeURL = URL("${ApiConfig.changanOpenControlURL}/$openCmd")
        var lastCode = ""
        var lastMessage = "车辆未接受指令"
        var ok = false
        val attemptLog = StringBuilder()

        outer@ for ((label, token) in tokenCandidates) {
            for (car in cars) {
                val mapArgs: String = if (command == CarCommand.OpenAir &&
                    temperature != null && temperature in 16..32) {
                    JSONObject(mapOf("temperature" to temperature.toString())).toString()
                } else "{}"
                val body = JSONObject(mapOf(
                    "mapArgsJson" to mapArgs, "senderType" to "APP",
                    "cmd" to openCmd, "carId" to car.carId
                )).toString().toByteArray(Charsets.UTF_8)
                val headers = mapOf(
                    "x-vcs-nonce" to "WYYL",
                    "x-vcs-user-access-token" to token,
                    "x-vcs-timestamp" to (System.currentTimeMillis()).toString(),
                    "Content-Type" to "application/json; charset=utf-8",
                    "User-Agent" to "okhttp/3.10.0"
                )
                val (_, dataText) = ApiClient.requestRaw(executeURL, "POST", headers, body)
                val dict = runCatching { org.json.JSONObject(dataText) }.getOrNull()?.toMap() ?: emptyMap()
                val code = dict["code"]?.toString() ?: "-"
                ok = dict.bool("success") == true
                lastMessage = dict.string("msg") ?: dict.string("message")
                    ?: (if (ok) "指令已发送" else "车辆未接受指令")
                lastCode = code
                attemptLog.append("$label/${car.carId.takeLast(6)}=$code;")
                if (ok) break@outer
                if (code != "40001") break
            }
        }
        if (!ok) {
            val carIds = cars.joinToString(",") { it.carId }
            diag += "cars=$carIds; tries=${attemptLog}; "
            lastMessage = "$lastMessage [code=$lastCode $diag]"
        }
        return@withContext CommandResult(ok, lastMessage)
    }
}
