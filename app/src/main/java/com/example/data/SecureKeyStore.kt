package com.example.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val TAG = "SecureKeyStore"
private const val PREFS_NAME = "myra_secure_prefs"
private const val KEY_ALIAS = "myra_gemini_api_key_v1"
private const val ANDROID_KEYSTORE = "AndroidKeyStore"
private const val CIPHER_TRANSFORM = "AES/GCM/NoPadding"
private const val GCM_TAG_BITS = 128

private const val PREF_KEY_CIPHERTEXT = "gemini_api_key_ct"
private const val PREF_KEY_IV = "gemini_api_key_iv"
private const val PREF_CARTESIA_CT = "cartesia_api_key_ct"
private const val PREF_CARTESIA_IV = "cartesia_api_key_iv"

class SecureKeyStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Volatile
    private var memoryFallbackKey: String? = null

    @Volatile
    private var memoryCartesiaKey: String? = null

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null)
        if (existing is SecretKey) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    fun saveGeminiApiKey(rawKey: String): Boolean {
        val trimmed = sanitizeKey(rawKey)
        if (trimmed.isEmpty()) {
            clearGeminiApiKey()
            return true
        }
        return try {
            val cipher = Cipher.getInstance(CIPHER_TRANSFORM)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(trimmed.toByteArray(Charsets.UTF_8))
            prefs.edit()
                .putString(PREF_KEY_CIPHERTEXT, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                .putString(PREF_KEY_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                .apply()
            memoryFallbackKey = trimmed
            true
        } catch (e: Exception) {
            Log.w(TAG, "AndroidKeyStore unavailable; falling back to session-only storage", e)
            memoryFallbackKey = trimmed
            false
        }
    }

    fun readGeminiApiKey(): String? {
        memoryFallbackKey?.let {
            val clean = sanitizeKey(it)
            if (clean.isNotBlank()) return clean
        }
        val ctBase64 = prefs.getString(PREF_KEY_CIPHERTEXT, null) ?: return null
        val ivBase64 = prefs.getString(PREF_KEY_IV, null) ?: return null
        return try {
            val cipher = Cipher.getInstance(CIPHER_TRANSFORM)
            val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
            val ct = Base64.decode(ctBase64, Base64.NO_WRAP)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            val plain = sanitizeKey(String(cipher.doFinal(ct), Charsets.UTF_8))
            if (plain.isNotEmpty()) {
                memoryFallbackKey = plain
                plain
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decrypt stored Gemini API key", e)
            null
        }
    }

    fun clearGeminiApiKey() {
        memoryFallbackKey = null
        prefs.edit()
            .remove(PREF_KEY_CIPHERTEXT)
            .remove(PREF_KEY_IV)
            .apply()
    }

    fun saveCartesiaApiKey(rawKey: String): Boolean {
        val trimmed = sanitizeKey(rawKey)
        if (trimmed.isEmpty()) {
            clearCartesiaApiKey()
            return true
        }
        return try {
            val cipher = Cipher.getInstance(CIPHER_TRANSFORM)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(trimmed.toByteArray(Charsets.UTF_8))
            prefs.edit()
                .putString(PREF_CARTESIA_CT, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                .putString(PREF_CARTESIA_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                .apply()
            memoryCartesiaKey = trimmed
            true
        } catch (e: Exception) {
            Log.w(TAG, "AndroidKeyStore unavailable for Cartesia key", e)
            memoryCartesiaKey = trimmed
            false
        }
    }

    fun readCartesiaApiKey(): String? {
        memoryCartesiaKey?.let {
            val clean = sanitizeKey(it)
            if (clean.isNotBlank()) return clean
        }
        val ctBase64 = prefs.getString(PREF_CARTESIA_CT, null) ?: return null
        val ivBase64 = prefs.getString(PREF_CARTESIA_IV, null) ?: return null
        return try {
            val cipher = Cipher.getInstance(CIPHER_TRANSFORM)
            val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
            val ct = Base64.decode(ctBase64, Base64.NO_WRAP)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            val plain = sanitizeKey(String(cipher.doFinal(ct), Charsets.UTF_8))
            if (plain.isNotEmpty()) {
                memoryCartesiaKey = plain
                plain
            } else null
        } catch (_: Exception) {
            null
        }
    }

    fun clearCartesiaApiKey() {
        memoryCartesiaKey = null
        prefs.edit()
            .remove(PREF_CARTESIA_CT)
            .remove(PREF_CARTESIA_IV)
            .apply()
    }

    companion object {
        fun sanitizeKey(raw: String?): String {
            if (raw == null) return ""
            var cleaned = raw
                .replace(Regex("[\\u200B-\\u200D\\uFEFF]"), "")
                .trim()
            if (cleaned.startsWith("Bearer ", ignoreCase = true)) {
                cleaned = cleaned.substring(7).trim()
            }
            if ((cleaned.startsWith("\"") && cleaned.endsWith("\"")) ||
                (cleaned.startsWith("'") && cleaned.endsWith("'"))
            ) {
                cleaned = cleaned.substring(1, cleaned.length - 1).trim()
            }
            // Remove stray internal spaces/newlines from mobile copy-paste
            return cleaned.replace(Regex("\\s+"), "")
        }

        fun maskKey(key: String?): String {
            val trimmed = sanitizeKey(key)
            if (trimmed.isEmpty()) return ""
            return when {
                trimmed.length <= 8 -> "••••••"
                else -> "${trimmed.take(4)}••••••${trimmed.takeLast(4)}"
            }
        }
    }
}
