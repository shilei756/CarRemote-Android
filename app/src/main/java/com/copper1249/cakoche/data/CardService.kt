package com.copper1249.cakoche.data

import com.copper1249.cakoche.data.model.CardStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL

/**
 * 卡密体验系统（站主后台生成 CH-XXXX-XXXX 卡密，兑换当天体验权限）。
 * 与 iOS CarCore/Services/CardService.swift 对齐。
 */
object CardService {

    /** 查询手机号的授权状态。 */
    suspend fun status(phone: String): CardStatus = withContext(Dispatchers.IO) {
        val url = URL(ApiConfig.siteBaseURL() + "/api/card/status")
        val obj = ApiClient.postJSON(url, mapOf("phone" to phone))
        val dict = obj.asObject()
            // 接口异常时不阻塞登录（服务端仍会二次校验）
            ?: return@withContext CardStatus(true, true, true, null, null, false, null)
        val isRegular = dict.bool("regular") ?: false
        val todayOK = dict.bool("today_ok") ?: false
        val experience = dict.bool("experience") ?: false
        val authorized = isRegular || todayOK || experience
        var expiry: String? = dict.string("card_exp_date")?.takeIf { it.isNotEmpty() }
            ?: dict.string("card_exp_mode")?.takeIf { it.isNotEmpty() }
        val expHours = dict.double("experience_hours")
            ?: dict.double("exp_hours")
            ?: dict.double("hours_left")
            ?: dict.double("card_exp_hours")
        return@withContext CardStatus(
            authorized = authorized,
            isRegular = isRegular,
            todayOK = todayOK,
            expiryText = expiry,
            message = dict.string("message"),
            experience = experience,
            expiryHours = expHours
        )
    }

    /** 账号是否仍被允许使用（网页版 /api/auth/status）。网络异常返回 null。 */
    suspend fun authStatus(phone: String, pin: String): Boolean? = withContext(Dispatchers.IO) {
        val url = URL(ApiConfig.siteBaseURL() + "/api/auth/status")
        val obj = runCatching { ApiClient.postJSON(url, mapOf("phone" to phone, "pin" to pin)) }.getOrNull()
            ?: return@withContext null
        return@withContext obj.asObject()?.bool("ok")
    }

    /** 验证卡密，成功返回 true。 */
    suspend fun verify(phone: String, code: String): Boolean = withContext(Dispatchers.IO) {
        val url = URL(ApiConfig.siteBaseURL() + "/api/card/verify")
        val obj = ApiClient.postJSON(url, mapOf("phone" to phone, "code" to code))
        val dict = obj.asObject() ?: throw ApiError.Server("验证失败，请稍后重试")
        if (dict.bool("success") == true) return@withContext true
        throw ApiError.Server(dict.string("message") ?: "卡密无效或已使用")
    }
}
