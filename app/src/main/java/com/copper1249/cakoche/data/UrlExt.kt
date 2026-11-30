package com.copper1249.cakoche.data

import java.net.URL
import java.net.URLEncoder

/** 构造带查询参数的 URL（等价 iOS URLComponents）。 */
fun buildUrl(base: String, query: Map<String, String> = emptyMap()): URL {
    if (query.isEmpty()) return URL(base)
    val q = query.entries.joinToString("&") {
        "${it.key}=${URLEncoder.encode(it.value, "UTF-8")}"
    }
    return URL("$base?$q")
}
