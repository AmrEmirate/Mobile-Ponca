package id.amr.poncafood.data.local

import android.content.Context
import android.content.SharedPreferences
import android.util.Log

class SecurityManager(context: Context) {
    private val sharedPreferences: SharedPreferences = context.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )
    private val offlineCache = OfflineCacheManager(context)

    init {
        // Migrasi: hapus file encrypted prefs lama yang bisa menyebabkan crash
        // di Android 16+ karena EncryptedSharedPreferences sudah deprecated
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

    fun saveToken(token: String) {
        sharedPreferences.edit().putString(KEY_TOKEN, token).apply()
    }

    fun getToken(): String? {
        return sharedPreferences.getString(KEY_TOKEN, null)
    }

    fun savePin(pin: String) {
        sharedPreferences.edit().putString(KEY_PIN, pin).apply()
    }

    fun getPin(): String? {
        return sharedPreferences.getString(KEY_PIN, null)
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
    }
}
