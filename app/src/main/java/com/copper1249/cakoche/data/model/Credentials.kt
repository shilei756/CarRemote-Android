package com.copper1249.cakoche.data.model

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Date

/**
 * 登录凭据。与 iOS CarCore/Models 的 Credentials 对齐。
 * accessToken / accessTokenExpiry 由 AuthService.validAccessToken 刷新后回填。
 */
data class Credentials(
    val phone: String,
    val pin: String,
    val refToken: String,
    var accessToken: String? = null,
    var accessTokenExpiry: Date? = null
) {
    val hasValidAccessToken: Boolean
        get() {
            val token = accessToken ?: return false
            val exp = accessTokenExpiry ?: return false
            return token.isNotEmpty() && exp.time - Date().time > 60_000
        }
}
