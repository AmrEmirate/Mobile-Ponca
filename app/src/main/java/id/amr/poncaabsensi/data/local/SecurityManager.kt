package id.amr.poncaabsensi.data.local

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class SecurityManager(context: Context) {
    private val sharedPreferences: SharedPreferences = context.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )
    private val offlineCache = OfflineCacheManager(context)

    init {
        // Cleanup legacy prefs if present
        try {
            val oldPrefsFile = java.io.File(context.filesDir.parent, "shared_prefs/secret_shared_prefs.xml")
            if (oldPrefsFile.exists()) {
                Log.d("SecurityManager", "Cleaning up legacy encrypted prefs file")
                oldPrefsFile.delete()
            }
        } catch (e: Exception) {
            Log.w("SecurityManager", "Failed to clean up legacy prefs", e)
        }
    }

    private fun getOrCreateSecretKey(): SecretKey? {
        return try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (keyStore.containsAlias(KEY_ALIAS)) {
                (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey
            } else {
                val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
                val keyGenParameterSpec = KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
                keyGenerator.init(keyGenParameterSpec)
                keyGenerator.generateKey()
            }
        } catch (e: Exception) {
            Log.e("SecurityManager", "Error accessing Android KeyStore", e)
            null
        }
    }

    private fun encrypt(value: String): String {
        return try {
            val secretKey = getOrCreateSecretKey() ?: return fallbackEncrypt(value)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val encryptedBytes = cipher.doFinal(value.toByteArray(Charsets.UTF_8))

            // Format payload: [IV length (1 byte)] + [IV] + [Encrypted Data]
            val combined = ByteArray(1 + iv.size + encryptedBytes.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(encryptedBytes, 0, combined, 1 + iv.size, encryptedBytes.size)

            Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (e: Exception) {
            Log.w("SecurityManager", "AES/GCM Keystore encryption failed, using fallback", e)
            fallbackEncrypt(value)
        }
    }

    private fun decrypt(encryptedValue: String): String? {
        return try {
            val decoded = Base64.decode(encryptedValue, Base64.NO_WRAP)
            val secretKey = getOrCreateSecretKey() ?: return fallbackDecrypt(encryptedValue)

            val ivSize = decoded[0].toInt()
            if (ivSize <= 0 || ivSize > 32 || decoded.size <= 1 + ivSize) {
                return fallbackDecrypt(encryptedValue)
            }

            val iv = ByteArray(ivSize)
            System.arraycopy(decoded, 1, iv, 0, ivSize)

            val encryptedBytesSize = decoded.size - 1 - ivSize
            val encryptedBytes = ByteArray(encryptedBytesSize)
            System.arraycopy(decoded, 1 + ivSize, encryptedBytes, 0, encryptedBytesSize)

            val cipher = Cipher.getInstance(TRANSFORMATION)
            val spec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, spec)

            String(cipher.doFinal(encryptedBytes), Charsets.UTF_8)
        } catch (e: Exception) {
            // Fallback for legacy encrypted values
            fallbackDecrypt(encryptedValue)
        }
    }

    private fun deriveFallbackKey(): SecretKey {
        val deviceIdKey = getDeviceId()
        val salt = "PoncaSecureFallbackSalt2026".toByteArray(Charsets.UTF_8)
        val factory = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = javax.crypto.spec.PBEKeySpec(deviceIdKey.toCharArray(), salt, 10000, 256)
        val tmp = factory.generateSecret(spec)
        return javax.crypto.spec.SecretKeySpec(tmp.encoded, "AES")
    }

    private fun fallbackEncrypt(value: String): String {
        return try {
            val key = deriveFallbackKey()
            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val encryptedBytes = cipher.doFinal(value.toByteArray(Charsets.UTF_8))

            val combined = ByteArray(1 + iv.size + encryptedBytes.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(encryptedBytes, 0, combined, 1 + iv.size, encryptedBytes.size)

            Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (e: Exception) {
            Log.e("SecurityManager", "Fallback AES encryption failed", e)
            value
        }
    }

    private fun fallbackDecrypt(encryptedValue: String): String? {
        return try {
            val decoded = Base64.decode(encryptedValue, Base64.NO_WRAP)
            val key = deriveFallbackKey()

            val ivSize = decoded[0].toInt()
            if (ivSize <= 0 || ivSize > 32 || decoded.size <= 1 + ivSize) {
                return legacyXorDecrypt(encryptedValue)
            }

            val iv = ByteArray(ivSize)
            System.arraycopy(decoded, 1, iv, 0, ivSize)

            val encryptedBytesSize = decoded.size - 1 - ivSize
            val encryptedBytes = ByteArray(encryptedBytesSize)
            System.arraycopy(decoded, 1 + ivSize, encryptedBytes, 0, encryptedBytesSize)

            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
            cipher.init(Cipher.DECRYPT_MODE, key, javax.crypto.spec.IvParameterSpec(iv))

            String(cipher.doFinal(encryptedBytes), Charsets.UTF_8)
        } catch (e: Exception) {
            legacyXorDecrypt(encryptedValue)
        }
    }

    private fun legacyXorDecrypt(encryptedValue: String): String? {
        return try {
            val decoded = Base64.decode(encryptedValue, Base64.NO_WRAP)
            val deviceIdKey = getDeviceId()
            val result = CharArray(decoded.size)
            for (i in decoded.indices) {
                result[i] = (decoded[i].toInt() xor deviceIdKey[i % deviceIdKey.length].code).toChar()
            }
            val res = String(result)
            if (res.startsWith("ey") || res.length < 500) res else null
        } catch (e: Exception) {
            null
        }
    }

    fun saveToken(token: String) {
        sharedPreferences.edit().putString(KEY_TOKEN, encrypt(token)).apply()
    }

    fun getToken(): String? {
        val encrypted = sharedPreferences.getString(KEY_TOKEN, null) ?: return null
        val decrypted = decrypt(encrypted)?.trim()
        return if (!decrypted.isNullOrEmpty()) decrypted else null
    }

    fun savePin(pin: String) {
        sharedPreferences.edit().putString(KEY_PIN, encrypt(pin)).apply()
    }

    fun getPin(): String? {
        val encrypted = sharedPreferences.getString(KEY_PIN, null) ?: return null
        return decrypt(encrypted)
    }

    fun saveRole(role: String) {
        sharedPreferences.edit().putString(KEY_ROLE, role).apply()
    }

    fun getRole(): String? {
        return sharedPreferences.getString(KEY_ROLE, null)
    }

    fun hasPin(): Boolean {
        return getPin() != null
    }

    fun clearToken() {
        sharedPreferences.edit().remove(KEY_TOKEN).remove(KEY_ROLE).remove(KEY_PIN).remove(KEY_LAST_COMPLETED_DATE).apply()
        offlineCache.clearAll()
    }

    fun setLastCompletedAttendanceDate(dateStr: String) {
        sharedPreferences.edit().putString(KEY_LAST_COMPLETED_DATE, dateStr).apply()
    }

    fun getLastCompletedAttendanceDate(): String? {
        return sharedPreferences.getString(KEY_LAST_COMPLETED_DATE, null)
    }

    fun clearAll() {
        sharedPreferences.edit().clear().apply()
        offlineCache.clearAll()
    }

    /**
     * Simpan email & password terenkripsi untuk auto re-login saat token expired.
     * Credentials ini HANYA di-clear saat user secara eksplisit logout.
     */
    fun saveCredentials(email: String, password: String) {
        sharedPreferences.edit()
            .putString(KEY_EMAIL, encrypt(email))
            .putString(KEY_PASSWORD, encrypt(password))
            .apply()
    }

    fun getEmail(): String? {
        val encrypted = sharedPreferences.getString(KEY_EMAIL, null) ?: return null
        return decrypt(encrypted)?.trim()?.ifEmpty { null }
    }

    fun getPassword(): String? {
        val encrypted = sharedPreferences.getString(KEY_PASSWORD, null) ?: return null
        return decrypt(encrypted)?.trim()?.ifEmpty { null }
    }

    fun clearCredentials() {
        sharedPreferences.edit()
            .remove(KEY_EMAIL)
            .remove(KEY_PASSWORD)
            .apply()
    }

    fun getDeviceId(): String {
        var deviceId = sharedPreferences.getString(KEY_DEVICE_ID, null)
        if (deviceId == null) {
            deviceId = java.util.UUID.randomUUID().toString()
            sharedPreferences.edit().putString(KEY_DEVICE_ID, deviceId).apply()
        }
        return deviceId
    }

    companion object {
        private const val PREFS_NAME = "ponca_secure_prefs"
        private const val KEY_TOKEN = "jwt_token"
        private const val KEY_PIN = "user_pin"
        private const val KEY_ROLE = "user_role"
        private const val KEY_DEVICE_ID = "device_id"
        private const val KEY_LAST_COMPLETED_DATE = "key_last_completed_date"
        private const val KEY_EMAIL = "user_email"
        private const val KEY_PASSWORD = "user_password"

        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "PoncaKeystoreSecretKey"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH = 128
    }
}
