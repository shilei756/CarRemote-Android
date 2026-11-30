package com.copper1249.cakoche.storage

import android.content.Context
import android.content.SharedPreferences
import com.copper1249.cakoche.data.model.ACMode
import com.copper1249.cakoche.data.model.AppSettings
import com.copper1249.cakoche.data.model.Credentials
import java.util.Date

/**
 * 共享存储（等价 iOS Keychain + App Group + UserDefaults）。
 *
 * 设计原则：**任何一次读写都不允许抛异常**。
 * 凭据/空调 token 优先用 Keystore 加密后落盘，加密不可用时自动降级明文，
 * 保证在 KeyStore 异常的机型上也能正常启动与登录（这是「装完打不开」的直接修复点）。
 */
object SharedStore {
    private var plain: SharedPreferences? = null
    private var box: SecureBox? = null

    private const val PLAIN_NAME = "cakoche_plain"
    private const val ENC_PREFIX = "enc_"
    private const val RAW_PREFIX = "raw_"

    fun init(context: Context) {
        // 先用最朴素的方式拿到 SharedPreferences：这一步几乎不可能失败
        plain = try {
            context.getSharedPreferences(PLAIN_NAME, Context.MODE_PRIVATE)
        } catch (t: Throwable) {
            null
        }
        box = try {
            SecureBox.create()
        } catch (t: Throwable) {
            null
        }
    }

    private fun sp(): SharedPreferences? = plain ?: try {
        // 极端情况下（Application 未走到 init）也不能崩，返回 null 由调用方兜底
        null
    } catch (t: Throwable) {
        null
    }

    // ---- 加密字段读写（永不抛异常）----

    private fun putSecret(key: String, value: String?) {
        val p = sp() ?: return
        try {
            val e = p.edit()
            if (value == null) {
                e.remove(ENC_PREFIX + key)
                e.remove(RAW_PREFIX + key)
            } else {
                val enc = try {
                    box?.encrypt(value)
                } catch (t: Throwable) {
                    null
                }
                if (enc != null) {
                    e.putString(ENC_PREFIX + key, enc)
                    e.remove(RAW_PREFIX + key)
                } else {
                    e.putString(RAW_PREFIX + key, value)
                    e.remove(ENC_PREFIX + key)
                }
            }
            e.apply()
        } catch (t: Throwable) {
            // 忽略：存储失败不应影响使用
        }
    }

    private fun getSecret(key: String): String? {
        val p = sp() ?: return null
        return try {
            val enc = p.getString(ENC_PREFIX + key, null)
            if (enc != null) {
                val dec = try {
                    box?.decrypt(enc)
                } catch (t: Throwable) {
                    null
                }
                if (dec != null) return dec
            }
            p.getString(RAW_PREFIX + key, null)
        } catch (t: Throwable) {
            null
        }
    }

    private fun getPlainString(key: String, def: String? = null): String? = try {
        sp()?.getString(key, def)
    } catch (t: Throwable) {
        def
    }

    private fun putPlainString(key: String, value: String?) {
        try {
            sp()?.edit()?.apply {
                if (value == null) remove(key) else putString(key, value)
            }?.apply()
        } catch (t: Throwable) {
        }
    }

    // ---- 凭据 ----

    fun loadCredentials(): Credentials? {
        return try {
            val phone = getSecret("phone") ?: return null
            val pin = getSecret("pin") ?: return null
            val ref = getSecret("refToken") ?: return null
            val at = getSecret("accessToken")
            val exp = getSecret("accessTokenExpiry")?.toLongOrNull()?.let { Date(it) }
            Credentials(phone, pin, ref, at, exp)
        } catch (t: Throwable) {
            null
        }
    }

    fun saveCredentials(c: Credentials?) {
        try {
            if (c == null) {
                putSecret("phone", null)
                putSecret("pin", null)
                putSecret("refToken", null)
                putSecret("accessToken", null)
                putSecret("accessTokenExpiry", null)
            } else {
                putSecret("phone", c.phone)
                putSecret("pin", c.pin)
                putSecret("refToken", c.refToken)
                putSecret("accessToken", c.accessToken)
                putSecret("accessTokenExpiry", c.accessTokenExpiry?.time?.toString())
            }
        } catch (t: Throwable) {
        }
    }

    // ---- 空调开放平台 token ----

    fun loadACOpenRefreshToken(): String? = getSecret("acOpenRefreshToken")

    fun saveACOpenRefreshToken(token: String?) = putSecret("acOpenRefreshToken", token)

    fun loadACActivationExpire(): Date? =
        getSecret("acActivationExpire")?.toLongOrNull()?.let { Date(it) }

    fun saveACActivationExpire(date: Date?) =
        putSecret("acActivationExpire", date?.time?.toString())

    // ---- 空调模式（CAKOCHE 恒走新版，保留接口兼容） ----

    fun loadACMode(): ACMode = try {
        ACMode.from(getPlainString("acMode", "新版"))
    } catch (t: Throwable) {
        ACMode.from("新版")
    }

    fun saveACMode(mode: ACMode) = putPlainString("acMode", mode.raw)

    // ---- 服务器地址（站主自定义覆盖） ----

    fun loadServerBaseURL(): String? {
        val v = getPlainString("serverBaseURL", null)
        return if (v.isNullOrEmpty()) null else v
    }

    fun saveServerBaseURL(url: String?) = putPlainString("serverBaseURL", url)

    // ---- 设置（小组件按钮等） ----

    fun loadSettings(): AppSettings = try {
        val raw = getPlainString("widgetCommands", null)
        val list = if (raw.isNullOrEmpty()) AppSettings.defaultWidgetCommands()
        else raw.split(",").filter { it.isNotEmpty() }
        AppSettings(if (list.isEmpty()) AppSettings.defaultWidgetCommands() else list.take(5))
    } catch (t: Throwable) {
        AppSettings(AppSettings.defaultWidgetCommands())
    }

    fun saveSettings(s: AppSettings) = putPlainString("widgetCommands", s.widgetCommands.joinToString(","))

    // ---- 选中车型（CAKOCHE 12 款） ----

    fun loadSelectedModel(): String = getPlainString("selectedModel", null) ?: "c211"

    fun saveSelectedModel(id: String) = putPlainString("selectedModel", id)

    // ---- 桌面小组件快照（车况摘要，App 刷新后写入，小组件读取）----

    private fun widgetSnapshot(): Map<String, String?> = mapOf(
        "widget_range" to getPlainString("widget_range", null),
        "widget_fuel" to getPlainString("widget_fuel", null),
        "widget_voltage" to getPlainString("widget_voltage", null),
        "widget_running" to getPlainString("widget_running", null),
        "widget_time" to getPlainString("widget_time", null)
    )

    /** 车况快照：续航 km / 油量 L / 电压 V / 是否点火中 / 更新时间戳。 */
    data class WidgetSnapshot(
        val rangeKm: Double?,
        val fuelL: Double?,
        val voltage: Double?,
        val running: Boolean?,
        val updatedAt: Long?
    )

    fun saveWidgetSnapshot(rangeKm: Double?, fuelL: Double?, voltage: Double?, running: Boolean?, at: Long) {
        putPlainString("widget_range", rangeKm?.toString())
        putPlainString("widget_fuel", fuelL?.toString())
        putPlainString("widget_voltage", voltage?.toString())
        putPlainString("widget_running", running?.toString())
        putPlainString("widget_time", at.toString())
    }

    fun loadWidgetSnapshot(): WidgetSnapshot = try {
        val m = widgetSnapshot()
        WidgetSnapshot(
            rangeKm = m["widget_range"]?.toDoubleOrNull(),
            fuelL = m["widget_fuel"]?.toDoubleOrNull(),
            voltage = m["widget_voltage"]?.toDoubleOrNull(),
            running = m["widget_running"]?.let { it == "true" },
            updatedAt = m["widget_time"]?.toLongOrNull()
        )
    } catch (t: Throwable) {
        WidgetSnapshot(null, null, null, null, null)
    }

    fun clearWidgetSnapshot() {
        putPlainString("widget_range", null)
        putPlainString("widget_fuel", null)
        putPlainString("widget_voltage", null)
        putPlainString("widget_running", null)
        putPlainString("widget_time", null)
    }
}
