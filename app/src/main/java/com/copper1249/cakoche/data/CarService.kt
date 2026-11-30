package com.copper1249.cakoche.data

import com.copper1249.cakoche.data.model.CarCommand
import com.copper1249.cakoche.data.model.CarInfo
import com.copper1249.cakoche.data.model.CarLocationInfo
import com.copper1249.cakoche.data.model.CarStatus
import com.copper1249.cakoche.data.model.CommandResult
import com.copper1249.cakoche.data.model.Credentials
import com.copper1249.cakoche.storage.SharedStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL

/**
 * 车辆数据与控车指令服务。指令下发链路（与网页版完全一致）：
 * 1. 初始化 PIN 校验 → 2. 获取安全公钥 → 3. 站内加密代理 → 4. 车联网执行。
 * 与 iOS CarCore/Services/CarService.swift 对齐。
 */
object CarService {

    /** 获取账号绑定车辆列表。 */
    suspend fun fetchCars(accessToken: String): List<CarInfo> = withContext(Dispatchers.IO) {
        val url = buildUrl(
            ApiConfig.iovBaseURL + "/user/cars",
            mapOf("type" to "0", "token" to accessToken)
        )
        val obj = ApiClient.getJSON(url, ApiClient.changanHeaders)
        val dict = obj.asObject()
        // data 经递归转换后是原生 List（1.2.8 的 org.json.JSONArray 强转会必然失败）
        val dataArray = dict?.get("data") as? List<*>
        if (dataArray != null) {
            val cars = CarInfo.parse(dataArray.filterNotNull())
            if (cars.isNotEmpty()) return@withContext cars
        }
        val topArray = obj as? List<*>
        if (topArray != null) {
            val cars = CarInfo.parse(topArray.filterNotNull())
            if (cars.isNotEmpty()) return@withContext cars
        }
        // 数据缺失：把服务器的真实错误抛出来（如 token 失效 / 服务未开通），
        // 绝不吞成空列表误导为「未绑定车辆」
        val code = dict?.get("code")?.toString()?.takeIf { it.isNotEmpty() && it != "null" }
        val msg = dict?.string("message") ?: dict?.string("msg")
        throw ApiError.Server(when {
            msg != null && code != null -> "$msg（code=$code）"
            msg != null -> msg
            code != null -> "车辆列表返回异常（code=$code）"
            else -> "未获取到车辆信息，请确认账号已绑定车辆"
        })
    }

    /** 获取整车车况（keys=* 全量字段）。 */
    suspend fun fetchStatus(carId: String, accessToken: String): CarStatus = withContext(Dispatchers.IO) {
        val url = buildUrl(
            ApiConfig.iovBaseURL + "/car/data",
            mapOf(
                "carId" to carId, "ErrorAutoProjectile" to "false", "toast" to "false",
                "keys" to "*", "isNev" to "0", "token" to accessToken
            )
        )
        val obj = ApiClient.postForm(url, emptyList(), ApiClient.changanHeaders)
        val dict = obj.asObject() ?: throw ApiError.Server("车况解析失败")
        val data = dict["data"] as? Map<*, *>
            ?: throw ApiError.Server(dict.string("message") ?: dict.string("msg") ?: "未获取到车况数据")
        return@withContext CarStatus(data.mapKeys { it.key.toString() })
    }

    /** 一键刷新：自动处理 token 与车辆选择。 */
    suspend fun refresh(credentials: Credentials): Triple<CarStatus, CarInfo, Credentials> = withContext(Dispatchers.IO) {
        val (token, updated) = AuthService.validAccessToken(credentials)
        val cars = fetchCars(token)
        val car = cars.firstOrNull()
            ?: throw ApiError.Server("未获取到车辆信息，请确认账号已绑定车辆")
        val status = fetchStatus(car.carId, token)
        return@withContext Triple(status, car, updated)
    }

    /** 获取车辆实时位置。 */
    suspend fun fetchLocation(carId: String, accessToken: String): CarLocationInfo = withContext(Dispatchers.IO) {
        val url = buildUrl(
            ApiConfig.iovBaseURL + "/car/location",
            mapOf(
                "carId" to carId, "mapType" to "GCJ02", "ErrorAutoProjectile" to "false",
                "toast" to "false", "token" to accessToken, "isNev" to "0",
                "deviceId" to "00000000-5768-bcb8-ffff-ffffef05ac4a"
            )
        )
        val obj = ApiClient.getJSON(url, ApiClient.changanHeaders)
        val dict = obj.asObject() ?: throw ApiError.Server("位置解析失败")
        val data = dict["data"] as? Map<*, *>
            ?: throw ApiError.Server(dict.string("message") ?: dict.string("msg") ?: "未获取到位置数据")
        val d = data.mapKeys { it.key.toString() }
        val lat = d.double("lat") ?: d.double("latitude") ?: 0.0
        val lng = d.double("lng") ?: d.double("longitude") ?: 0.0
        return@withContext CarLocationInfo(
            address = d.string("address") ?: "",
            city = d.string("city") ?: "",
            latitude = lat, longitude = lng,
            gpsTime = d.string("gpsTime") ?: "",
            speed = d.double("speed")
        )
    }

    /** 执行控车指令。 */
    suspend fun execute(command: CarCommand, credentials: Credentials): CommandResult = withContext(Dispatchers.IO) {
        if (command == CarCommand.OneKeyLock) return@withContext executeOneKeyLock(credentials)
        return@withContext performAction(command.rawValue, credentials)
    }

    /** 一键锁车（网页版 doLockAll）：先锁车门，间隔约 4.5 秒再关窗。 */
    private suspend fun executeOneKeyLock(credentials: Credentials): CommandResult {
        val lock = performAction(CarCommand.LockDoor.rawValue, credentials)
        if (!lock.ok) return CommandResult(false, "闭锁失败：${lock.message}")
        delay(4_500)
        val fresh = SharedStore.loadCredentials() ?: credentials
        val close = performAction(CarCommand.CloseWindow.rawValue, fresh)
        return if (close.ok) CommandResult(true, "车门已锁、车窗已关")
        else CommandResult(false, "车门已锁，但关窗失败：${close.message}")
    }

    /** 通用指令下发（含 360 全景 photograph），复用 PIN 校验 → 公钥 → 加密 → execute 链路。 */
    suspend fun performAction(action: String, credentials: Credentials): CommandResult = withContext(Dispatchers.IO) {
        val (token, updated) = AuthService.validAccessToken(credentials)
        SharedStore.saveCredentials(updated)

        val cars = fetchCars(token)
        val car = cars.firstOrNull() ?: throw ApiError.Server("未获取到车辆信息")

        val pinVerifyURL = URL(ApiConfig.iovBaseURL + "/control/createPinVerifyCode")
        val pinObj = ApiClient.postForm(pinVerifyURL, listOf("token" to token), ApiClient.changanHeaders)
        val pinDict = pinObj.asObject()
            ?: throw ApiError.Server("PIN 校验初始化失败")
        val pinVerifyCode = pinDict.string("data")
            ?: throw ApiError.Server("PIN 校验初始化失败")

        val keyURL = buildUrl(
            ApiConfig.iovBaseURL + "/v2/security/key",
            mapOf("carId" to car.carId, "token" to token)
        )
        val keyObj = ApiClient.getJSON(keyURL, ApiClient.changanHeaders)
        val keyDict = keyObj.asObject()
            ?: throw ApiError.Server("安全密钥获取失败")
        val publicKey = keyDict.string("data")
            ?: throw ApiError.Server("安全密钥获取失败")

        val encryptURL = URL(ApiConfig.siteBaseURL() + "/encrypt_data")
        val plaintextObject = mapOf(
            "pinVerifyCode" to pinVerifyCode,
            "cmd" to action,
            "type" to action,
            "pin" to credentials.pin,
            "wifiPassword" to ""
        )
        val plaintext = JSONObject(plaintextObject).toString()
        val encryptObj = ApiClient.postJSON(
            encryptURL, mapOf(
                "phone" to credentials.phone,
                "public_key" to publicKey,
                "plaintext" to plaintext
            )
        )
        val encryptDict = encryptObj.asObject()
            ?: throw ApiError.Server("指令加密失败")
        if (encryptDict.bool("success") != true)
            throw ApiError.Server(
                encryptDict.string("error") ?: encryptDict.string("message") ?: "指令加密失败"
            )
        val encrypted = encryptDict.string("encrypted_data")
            ?: throw ApiError.Server("指令加密失败")

        val executeURL = URL(ApiConfig.iovBaseURL + "/v3/control/execute")
        val executeObj = ApiClient.postForm(
            executeURL, listOf(
                "toast" to "false", "phoneType" to "a", "s" to encrypted,
                "phoneId" to "b", "isNev" to "0", "temperature" to "0",
                "loading" to "false", "carId" to car.carId, "token" to token
            ), ApiClient.changanHeaders
        )
        val dict = executeObj.asObject()
        if (dict == null) {
            // 响应不是 JSON（网关错误页 / 风控页等），必须让用户看到而非笼统失败
            val preview = when (val raw = executeObj) {
                is List<*> -> raw.toString().take(80)
                else -> raw.toString().take(80)
            }
            return@withContext CommandResult(false, "服务器响应异常：$preview")
        }
        // 成功判定：success=true 或 code∈{0,200}（int() 已兼容 Long/Double/String 数字）
        val ok = dict.bool("success") == true
                || dict.int("code") == 0 || dict.int("code") == 200
                || dict.string("code") == "0" || dict.string("code") == "200"
        var message = dict.string("msg") ?: dict.string("message") ?: ""
        if (message.isBlank()) message = if (ok) "指令已发送到车机" else "车辆未接受指令"
        // 失败时把服务器的 code 一并带上，方便定位（如 40001=服务未注册、403=无权限）
        val detail = if (!ok) {
            val code = dict["code"]?.toString()?.takeIf { it.isNotEmpty() && it != "null" }
            if (code != null) "$message（code=$code）" else message
        } else message
        val taskId = (dict["data"] as? Map<*, *>)?.let { (it as Map<*, *>).string("taskId") }
        return@withContext CommandResult(ok, detail, taskId)
    }
}
