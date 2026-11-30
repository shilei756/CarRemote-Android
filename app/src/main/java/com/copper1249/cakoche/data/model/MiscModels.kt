package com.copper1249.cakoche.data.model

/** 空调控制模式（与网页版 setAcMode 完全一致）。 */
enum class ACMode(val raw: String) {
    NEW("新版"),          // 网页版默认：开放平台链路（newAC），需扫码开通
    OFFICIAL("官方版");   // 网页版 performAction：直连长安链路

    companion object {
        fun from(raw: String?): ACMode = if (raw == "新版") NEW else OFFICIAL
    }
}

/** 空调开通二维码。 */
data class ACQRCode(
    val imageData: ByteArray? = null,
    val imageURL: String? = null,
    val id: String,
    val ttl: Int,
    val hasExisting: Boolean
) {
    override fun equals(other: Any?): Boolean =
        other is ACQRCode && id == other.id && ttl == other.ttl

    override fun hashCode(): Int = id.hashCode() * 31 + ttl
}

/** 扫码状态。 */
data class ACQRStatus(val result: Result, val refreshToken: String?) {
    enum class Result { UNAUTHORIZED, SCANNED, AUTHORIZED }

    companion object {
        fun from(raw: String?): Result = when (raw) {
            "scanned" -> Result.SCANNED
            "authorized" -> Result.AUTHORIZED
            else -> Result.UNAUTHORIZED
        }
    }
}

/** 卡密体验系统授权状态。 */
data class CardStatus(
    val authorized: Boolean,
    val isRegular: Boolean,
    val todayOK: Boolean,
    val expiryText: String?,
    val message: String?,
    val experience: Boolean,
    val expiryHours: Double?
)

/** 车辆位置详情。 */
data class CarLocationInfo(
    val address: String,
    val city: String,
    val latitude: Double,
    val longitude: Double,
    val gpsTime: String,
    val speed: Double?
)
