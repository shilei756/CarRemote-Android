package com.copper1249.cakoche.data

/**
 * 网络错误。与 iOS CarCore/Services/APIClient.swift 的 APIError 对齐。
 *
 * 必须继承 Exception（而非 Throwable）：
 * 业务层的兜底普遍是 `catch (e: Exception)`，继承 Throwable 会导致所有
 * `ApiError` 直接穿透兜底、把进程崩掉（历史 bug：登录后刷新车况即闪退）。
 */
sealed class ApiError(override val message: String) : Exception(message) {
    object InvalidURL : ApiError("接口地址无效")
    class Network(msg: String) : ApiError("网络连接失败：$msg")
    class Http(code: Int, msg: String) : ApiError("服务返回 $code：$msg")
    class Server(msg: String) : ApiError(msg)
    class Decode(msg: String) : ApiError("数据解析失败：$msg")
    object NotLoggedIn : ApiError("请先登录")

    override fun toString(): String = message ?: "未知错误"
}
