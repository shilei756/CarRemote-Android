package com.copper1249.cakoche.data

import com.copper1249.cakoche.data.model.Credentials
import com.copper1249.cakoche.storage.SharedStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL

/**
 * 手机号检查结果（白名单 / 封禁）。
 * 与 iOS CarCore/Services/AuthService.swift 对齐。
 */
data class PhoneCheck(
    val blocked: Boolean,
    val unauthorized: Boolean,
    val message: String?
)

/** 登录 / 注册 / 令牌服务。 */
object AuthService {

    /** 手机号 + 控车码登录（与网页版 /get_user_info 一致）。 */
    suspend fun login(phone: String, pin: String): Credentials = withContext(Dispatchers.IO) {
        if (phone.length != 11 || !phone.startsWith("1"))
            throw ApiError.Server("请输入正确的 11 位手机号")
        if (pin.isEmpty()) throw ApiError.Server("请输入控车码")

        val url = buildUrl(ApiConfig.siteBaseURL() + "/get_user_info", mapOf("phone" to phone, "pin" to pin))
        val obj = ApiClient.getJSON(url, mapOf("Content-Type" to "application/json"))
        val dict = obj.asObject()
            ?: throw ApiError.Server("用户不存在或控车码错误")
        if (dict.bool("success") != true)
            throw ApiError.Server(dict.string("message") ?: "用户不存在或控车码错误")
        val refToken = dict.string("ref_token")
            ?: throw ApiError.Server("登录凭证异常，请重新登录")
        return@withContext Credentials(
            phone = phone,
            pin = dict.string("pin") ?: pin,
            refToken = refToken
        )
    }

    /** 检查手机号状态（被封禁 / 未授权）。 */
    suspend fun checkPhone(phone: String): PhoneCheck = withContext(Dispatchers.IO) {
        val url = URL(ApiConfig.siteBaseURL() + "/check_phone_exists")
        val obj = ApiClient.postJSON(url, mapOf("phone" to phone))
        val dict = obj.asObject() ?: emptyMap()
        PhoneCheck(
            blocked = dict.bool("blocked") ?: false,
            unauthorized = dict.bool("unauthorized") ?: false,
            message = dict.string("message")
        )
    }

    /** 获取有效的车联网 access_token（带缓存，自动刷新）。 */
    suspend fun validAccessToken(credentials: Credentials): Pair<String, Credentials> = withContext(Dispatchers.IO) {
        if (credentials.hasValidAccessToken && credentials.accessToken != null)
            return@withContext credentials.accessToken!! to credentials
        val url = buildUrl(
            ApiConfig.inCallTokenURL,
            mapOf("client_id" to ApiConfig.changanOAuthClientID, "refresh_token" to credentials.refToken)
        )
        val obj = ApiClient.getJSON(url, ApiClient.changanHeaders)
        val dict = obj.asObject()
            ?: throw ApiError.Server("官网凭证已失效，请退出后重新登录")
        val token = dict.string("access_token")
            ?: throw ApiError.Server(dict.string("message") ?: dict.string("error") ?: "官网凭证已失效，请退出后重新登录")
        val expiresIn = dict.double("expires_in") ?: 3600.0
        val updated = credentials.copy(
            accessToken = token,
            accessTokenExpiry = java.util.Date(
                (System.currentTimeMillis() + maxOf(60.0, expiresIn - 60) * 1000).toLong()
            )
        )
        return@withContext token to updated
    }
}
