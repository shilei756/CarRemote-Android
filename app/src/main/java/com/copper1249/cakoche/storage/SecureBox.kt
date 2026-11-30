package com.copper1249.cakoche.storage

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * 轻量本地加密（Android Keystore AES/GCM），用途等价 iOS Keychain：凭据不落明文。
 *
 * 为什么不用 androidx.security:security-crypto：
 * 它在部分国产 ROM / 老机型上初始化 KeyStore 时会抛 KeyStoreException，
 * 且该异常发生在 Application.onCreate，等于进程启动即死（表现为「打不开」）。
 *
 * 这里任何一步失败都返回 null，由调用方降级为明文存储 —— 加密是加固项，绝不能成为崩溃源。
 */
internal class SecureBox private constructor(private val key: SecretKey) {

    fun encrypt(plain: String): String? = try {
        val cipher = Cipher.getInstance(TRANSFORM)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val body = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        if (iv.size > 255) null else {
            val out = ByteArray(1 + iv.size + body.size)
            out[0] = iv.size.toByte()
            System.arraycopy(iv, 0, out, 1, iv.size)
            System.arraycopy(body, 0, out, 1 + iv.size, body.size)
            Base64.encodeToString(out, Base64.NO_WRAP)
        }
    } catch (t: Throwable) {
        null
    }

    fun decrypt(data: String): String? = try {
        val raw = Base64.decode(data, Base64.NO_WRAP)
        if (raw.size < 2) null else {
            val ivLen = raw[0].toInt() and 0xFF
            if (ivLen <= 0 || raw.size <= 1 + ivLen) null else {
                val cipher = Cipher.getInstance(TRANSFORM)
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, raw, 1, ivLen))
                String(cipher.doFinal(raw, 1 + ivLen, raw.size - 1 - ivLen), Charsets.UTF_8)
            }
        }
    } catch (t: Throwable) {
        null
    }

    companion object {
        private const val ALIAS = "cakoche_vault_v1"
        private const val TRANSFORM = "AES/GCM/NoPadding"

        /** 创建加密器；任何异常（含设备不支持 AndroidKeyStore）都返回 null。 */
        fun create(): SecureBox? = try {
            val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            val existing = (ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey
            val key = existing ?: KeyGenerator
                .getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
                .apply {
                    init(
                        KeyGenParameterSpec.Builder(
                            ALIAS,
                            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                        )
                            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                            .setKeySize(256)
                            .build()
                    )
                }
                .generateKey()
            SecureBox(key)
        } catch (t: Throwable) {
            null
        }
    }
}
