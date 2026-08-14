package id.amr.poncaabsensi.data.local

import android.content.Context
import android.content.SharedPreferences
import android.util.Log

/**
 * Mengelola cache offline untuk data API.
 * Data disimpan sebagai JSON string di SharedPreferences terpisah dari auth prefs.
 * Cache di-clear saat user kembali ke halaman initial_login (login email).
 */
class OfflineCacheManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun saveJson(key: String, json: String) {
        prefs.edit().putString(key, json).apply()
    }

    fun getJson(key: String): String? {
        return prefs.getString(key, null)
    }

    fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }

    fun clearAll() {
        Log.d("OfflineCacheManager", "Clearing all offline cache")
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "ponca_offline_cache"

        // Cache keys
        const val KEY_PROFILE = "cache_profile"
        const val KEY_GEOFENCE = "cache_geofence"
        const val KEY_IZIN_MY = "cache_izin_my"
        const val KEY_KARYAWAN_LIST = "cache_karyawan_list"
        const val KEY_ADMIN_REPORT = "cache_admin_report"
        const val KEY_ADMIN_GEOFENCE = "cache_admin_geofence"
        const val KEY_ADMIN_SALARY = "cache_admin_salary"
        const val KEY_ADMIN_EMPLOYEES = "cache_admin_employees"
        const val KEY_ADMIN_IZIN_ALL = "cache_admin_izin_all"
        const val KEY_ADMIN_FACE_VERIF = "cache_admin_face_verif"

        /** Key profile per userId */
        fun profileKey(userId: Int?): String {
            return "cache_profile_${userId ?: "self"}"
        }

        /** Key history per userId/month/year */
        fun historyKey(userId: Int?, month: Int?, year: Int?): String {
            return "cache_history_${userId ?: "self"}_${month ?: "all"}_${year ?: "all"}"
        }

        /** Key izin per userId */
        fun izinKey(userId: Int?): String {
            return "cache_izin_${userId ?: "self"}"
        }

        /** Key salary report per date range */
        fun salaryKey(startDate: String, endDate: String): String {
            return "cache_salary_${startDate}_${endDate}"
        }
    }
}
