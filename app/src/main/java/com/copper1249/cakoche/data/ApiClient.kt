package com.copper1249.cakoche.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import javax.net.ssl.HttpsURLConnection

/**
 * 轻量网络客户端：JSON / form 三种请求。
 * 与 iOS CarCore/Services/APIClient.swift 对齐：响应统一解析为 Any
 * （JSONObject / JSONArray / String / 基础类型），供上层按字典访问。
 */
object ApiClient {

    /** 车联网接口通用请求头（与网页版一致）。 */
    val changanHeaders: Map<String, String> = mapOf(
        "User-Agent" to "okhttp/4.9.0",
        "vcs-app-id" to "inCall",
        "X-Requested-With" to "cn.com.changan.cvim",
        "Accept" to "application/json, text/plain, */*"
    )

    /**
     * 对发往站主自有域名的请求统一注入 sharecode（对齐 iOS APIClient.shareCodeURL）。
     * 站点网关会拦截没有 sharecode 的请求；长安官方域名不受影响。
     */
    private fun withShareCode(url: URL): URL {
        val siteHost = try { URL(ApiConfig.siteBaseURL()).host?.lowercase() } catch (_: Exception) { null }
        if (siteHost == null || !url.host.equals(siteHost, ignoreCase = true)) return url
        if (url.query?.contains("sharecode=") == true) return url
        val sep = if (url.query.isNullOrEmpty()) "?" else "&"
        return URL(url.toString() + sep + "sharecode=XQVATDNHMB")
    }

    private fun open(rawUrl: URL, method: String, headers: Map<String, String>, body: ByteArray?): Pair<Int, String> {
        val url = withShareCode(rawUrl)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 25000
            readTimeout = 25000
            instanceFollowRedirects = true
            useCaches = false
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
            if (body != null) {
                doOutput = true
                outputStream.write(body)
                outputStream.flush()
            }
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader()?.use(BufferedReader::readText) ?: ""
        conn.disconnect()
        return code to text
    }

    private fun parse(text: String): Any {
        if (text.isEmpty()) return JSONObject()
        return try {
            val trimmed = text.trim()
            when {
                trimmed.startsWith("{") -> JSONObject(trimmed)
                trimmed.startsWith("[") -> JSONArray(trimmed)
                else -> mapOf("text" to trimmed)
            }
        } catch (e: Exception) {
            mapOf("text" to text)
        }
    }

    /** 原始请求：返回（HTTP 状态码, 响应体），不因非 2xx 抛错。 */
    fun requestRaw(url: URL, method: String = "GET", headers: Map<String, String> = emptyMap(), body: ByteArray? = null): Pair<Int, String> {
        return try {
            open(url, method, headers, body)
        } catch (e: Exception) {
            throw ApiError.Network(e.message ?: "请求失败")
        }
    }

    /** JSON / dict 请求：2xx 解析为 Any；非 2xx 抛 Http 错误。 */
    fun request(url: URL, method: String = "GET", headers: Map<String, String> = emptyMap(), body: ByteArray? = null): Any {
        return try {
            val (code, text) = open(url, method, headers, body)
            if (code !in 200..299) {
                throw ApiError.Http(code, text.take(160))
            }
            parse(text)
        } catch (e: ApiError) {
            throw e
        } catch (e: Exception) {
            throw ApiError.Network(e.message ?: "请求失败")
        }
    }

    fun getJSON(url: URL, headers: Map<String, String> = emptyMap()): Any =
        request(url, "GET", headers)

    fun postJSON(url: URL, json: Map<String, Any>, headers: Map<String, String> = emptyMap()): Any {
        val merged = HashMap<String, String>().apply {
            put("Content-Type", "application/json")
            putAll(headers)
        }
        val body = JSONObject(json).toString().toByteArray(Charsets.UTF_8)
        return request(url, "POST", merged, body)
    }

    fun postForm(url: URL, params: List<Pair<String, String>>, headers: Map<String, String> = emptyMap()): Any {
        val merged = HashMap<String, String>().apply {
            put("Content-Type", "application/x-www-form-urlencoded")
            putAll(headers)
        }
        val body = formData(params).toByteArray(Charsets.UTF_8)
        return request(url, "POST", merged, body)
    }

    /** application/x-www-form-urlencoded 严格编码，与 iOS urlFormEncoded 对齐。 */
    fun formData(params: List<Pair<String, String>>): String =
        params.joinToString("&") { "${it.first.urlFormEncoded}=${it.second.urlFormEncoded}" }
}

/** 字符串严格编码：把 + / & = % # ? / ; 空格等全部百分号编码（对齐 encodeURIComponent）。 */
val String.urlFormEncoded: String
    get() {
        val allowed = StringBuilder()
        for (c in "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_.~")
            allowed.append(c)
        val sb = StringBuilder()
        for (ch in this) {
            val s = ch.toString()
            if (allowed.contains(s)) sb.append(s)
            else sb.append(URLEncoder.encode(s, "UTF-8"))
        }
        return sb.toString()
    }

// ---- 字典访问扩展（对齐 iOS [String:Any] 的 string/bool/int/double）----
//
// 关键修复（1.2.8）：org.json 的嵌套对象/数组是原始 JSONObject/JSONArray 类型，
// 之前只做浅层转换，导致 `dict["data"] as? Map` 永远为 null ——
// 车辆列表解析为空（回执「（code=0）」）、车况数字字段全部「--」都是这个根因。
// 现在递归展开为原生 Map/List，与 iOS JSONSerialization 行为一致。

fun Any?.asObject(): Map<String, Any?>? = (this as? JSONObject)?.toMap()

private fun unwrapJson(v: Any?): Any? = when (v) {
    JSONObject.NULL -> null
    is JSONObject -> v.toMap()
    is JSONArray -> v.toList()
    else -> v
}

fun JSONObject.toMap(): Map<String, Any?> {
    val map = HashMap<String, Any?>()
    val keys = keys()
    while (keys.hasNext()) {
        val k = keys.next()
        map[k] = unwrapJson(opt(k))
    }
    return map
}

fun Any?.asArray(): List<Any>? = (this as? JSONArray)?.toList()

fun JSONArray.toList(): List<Any> {
    val out = ArrayList<Any>()
    for (i in 0 until length()) {
        val u = unwrapJson(opt(i))
        if (u != null) out.add(u)
    }
    return out
}

@Suppress("UNCHECKED_CAST")
fun Map<*, *>.string(key: String): String? {
    val v = this[key]
    if (v is String) return v
    // JSONObject.NULL / 其他类型不当作字符串
    return null
}

@Suppress("UNCHECKED_CAST")
fun Map<*, *>.bool(key: String): Boolean? {
    return when (val v = this[key]) {
        is Boolean -> v
        is Number -> v.toDouble() != 0.0
        is String -> v.lowercase() in listOf("1", "true", "yes")
        else -> null
    }
}

@Suppress("UNCHECKED_CAST")
fun Map<*, *>.int(key: String): Int? = (this[key] as? Number)?.toInt()

@Suppress("UNCHECKED_CAST")
fun Map<*, *>.double(key: String): Double? {
    val v = this[key]
    return when (v) {
        is Number -> v.toDouble()
        is String -> v.toDoubleOrNull()
        else -> null
    }
}
