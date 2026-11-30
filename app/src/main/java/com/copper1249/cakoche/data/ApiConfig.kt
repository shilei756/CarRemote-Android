package com.copper1249.cakoche.data

import com.copper1249.cakoche.storage.SharedStore

/**
 * 全局接口配置。
 * 站点地址即站主自有的「长安控车系统」后端；车联网指令链路与官网 App 一致。
 * 与 iOS CarCore/Config/APIConfig.swift 一致。
 */
object ApiConfig {
    /** 站主自有后端默认地址（换域名时可由本地覆盖）。 */
    val defaultSiteBaseURL: String = "https://a9db267525c1cf6b2.app.workbuddy.host"

    /** 当前后端地址：本地自定义优先，否则用默认。 */
    fun siteBaseURL(): String = SharedStore.loadServerBaseURL() ?: defaultSiteBaseURL

    /** 卡密获取联系方式。 */
    const val ownerContactQQ: String = "2317665079"

    /** 站主手机号（内测快速预判）。 */
    const val ownerPhone: String = "18595464954"

    /** OAuth client_id（与官网 App 一致）。 */
    const val changanOAuthClientID: String = "2c918082632162010163388048d60158"

    /** inCall 刷新令牌换取 access_token。 */
    const val inCallTokenURL: String = "https://incallapi.changan.com.cn/cac/api/v1/oauth2/refresh_token"

    /** 车联网 API 基础地址。 */
    const val iovBaseURL: String = "https://m.iov.changan.com.cn/app2/api"

    /** 长安开放平台 OAuth（空调新版通道）。 */
    const val changanOpenOAuthURL: String = "https://open.iov.changan.com.cn/oauth/token"

    /** 长安开放平台车控指令地址（新版空调通道）。 */
    const val changanOpenControlURL: String =
        "https://open.iov.changan.com.cn/openc-apigw/vrtm-agent/api/v2/open/car-control"

    /** 应用包名（等价 iOS bundle id 前缀判定）。 */
    const val packageName: String = "app.copper1249.cakoche"

    const val defaultCarName: String = "我的爱车"
}
