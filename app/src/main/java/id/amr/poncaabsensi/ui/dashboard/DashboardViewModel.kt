package id.amr.poncaabsensi.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.amr.poncaabsensi.data.api.PoncaApiService
import id.amr.poncaabsensi.data.api.ApiClient
import id.amr.poncaabsensi.data.dto.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import id.amr.poncaabsensi.data.local.OfflineCacheManager
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class DashboardViewModel(application: Application) : AndroidViewModel(application) {
    private val api = ApiClient.getClient(application)
    private val securityManager = id.amr.poncaabsensi.data.local.SecurityManager(application)
    private val cache = OfflineCacheManager(application)
    private val gson = Gson()

    private val _attendanceState = MutableStateFlow<AttendanceState>(AttendanceState.Idle)
    val attendanceState: StateFlow<AttendanceState> = _attendanceState

    private val _profileState = MutableStateFlow<UserProfileResponse?>(null)
    val profileState: StateFlow<UserProfileResponse?> = _profileState

    private val _historyState = MutableStateFlow<List<HistoryItemResponse>>(emptyList())
    val historyState: StateFlow<List<HistoryItemResponse>> = _historyState

    private val _geofenceState = MutableStateFlow<GeofenceDto?>(null)
    val geofenceState: StateFlow<GeofenceDto?> = _geofenceState

    private val _reverifStatus = MutableStateFlow<String?>(null)
    val reverifStatus: StateFlow<String?> = _reverifStatus

    // Track apakah data sudah pernah di-load (dari cache atau API)
    private var profileLoaded = false
    private var geofenceLoaded = false

    fun requestFaceReverification(token: String) {
        viewModelScope.launch {
            try {
                val response = api.requestFaceReverification("Bearer $token")
                if (response.isSuccessful) {
                    _reverifStatus.value = "Berhasil diajukan"
                    loadProfile(token, true) // Reload profile to get new status
                } else {
                    _reverifStatus.value = "Gagal mengajukan"
                }
            } catch (e: Exception) {
                _reverifStatus.value = "Terjadi kesalahan"
            }
        }
    }

    fun clearReverifStatus() {
        _reverifStatus.value = null
    }

    fun changePassword(token: String, oldPass: String, newPass: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                val req = ChangePasswordRequest(oldPass, newPass)
                val response = api.changePassword("Bearer $token", req)
                if (response.isSuccessful) {
                    onResult(true, response.body()?.message ?: "Password berhasil diperbarui")
                } else {
                    val errorStr = response.errorBody()?.string() ?: ""
                    val message = try {
                        val obj = org.json.JSONObject(errorStr)
                        obj.optString("error", obj.optString("message", "Gagal memperbarui password"))
                    } catch (e: Exception) { "Gagal memperbarui password" }
                    onResult(false, message)
                }
            } catch (e: Exception) {
                onResult(false, e.message ?: "Terjadi kesalahan koneksi")
            }
        }
    }

    private var serverTimeOffsetMillis: Long = 0L

    fun getServerTime(): java.time.ZonedDateTime {
        val currentMillis = System.currentTimeMillis() + serverTimeOffsetMillis
        val tzId = _profileState.value?.timezone ?: "Asia/Jakarta"
        val zoneId = try { java.time.ZoneId.of(tzId) } catch (e: Exception) { java.time.ZoneId.of("Asia/Jakarta") }
        return java.time.Instant.ofEpochMilli(currentMillis).atZone(zoneId)
    }

    fun loadProfile(token: String, force: Boolean = false) {
        // Load from cache first for instant display
        if (_profileState.value == null) {
            try {
                val cached = cache.getJson(OfflineCacheManager.KEY_PROFILE)
                if (cached != null) {
                    _profileState.value = gson.fromJson(cached, UserProfileResponse::class.java)
                }
            } catch (e: Exception) {
                android.util.Log.w("DashboardViewModel", "Failed to parse cached profile", e)
            }
        }

        val currentProfile = _profileState.value
        val isComplete = currentProfile?.nik != null && currentProfile.email != null

        // Jika data profil sudah lengkap di memori/cache dan tidak dipaksa reload (force=false), tidak perlu get ke API lagi
        if (!force && isComplete && profileLoaded) {
            return
        }

        // Fetch dari API jika data belum lengkap / belum pernah dipanggil / force = true
        viewModelScope.launch {
            try {
                val response = api.getProfile("Bearer $token")
                if (response.isSuccessful) {
                    val profile = response.body()
                    if (profile != null) {
                        _profileState.value = profile
                        profileLoaded = true
                        if (profile.serverTime != null) {
                            try {
                                val serverTimeMillis = java.time.ZonedDateTime.parse(profile.serverTime).toInstant().toEpochMilli()
                                serverTimeOffsetMillis = serverTimeMillis - System.currentTimeMillis()
                            } catch (e: Exception) { /* Ignore */ }
                        }
                        cache.saveJson(OfflineCacheManager.KEY_PROFILE, gson.toJson(profile))
                    }
                } else {
                    android.util.Log.e("DashboardViewModel", "loadProfile HTTP Error ${response.code()}: ${response.errorBody()?.string()}")
                }
            } catch (e: Exception) {
                android.util.Log.e("DashboardViewModel", "loadProfile exception", e)
            }
        }
    }

    private var lastTargetUserId: Int? = null
    private var lastMonth: Int? = null
    private var lastYear: Int? = null
    private var historyLoaded = false

    fun loadHistory(token: String, targetUserId: Int? = null, month: Int? = null, year: Int? = null, force: Boolean = false) {
        val sameParams = lastTargetUserId == targetUserId && lastMonth == month && lastYear == year
        val cacheKey = OfflineCacheManager.historyKey(targetUserId, month, year)

        // Load from cache first for instant display
        try {
            val cached = cache.getJson(cacheKey)
            if (cached != null && _historyState.value.isEmpty()) {
                val type = object : TypeToken<List<HistoryItemResponse>>() {}.type
                val cachedList: List<HistoryItemResponse> = gson.fromJson(cached, type)
                _historyState.value = cachedList
                if (sameParams) historyLoaded = true
            }
        } catch (e: Exception) {
            // Ignore cache parse errors
        }

        if (!force && sameParams && historyLoaded && _historyState.value.isNotEmpty()) {
            return
        }
        
        lastTargetUserId = targetUserId
        lastMonth = month
        lastYear = year

        // Fetch dari API di background (SWR - Stale While Revalidate)
        viewModelScope.launch {
            try {
                val response = api.getHistory("Bearer $token", targetUserId, month, year)
                if (response.isSuccessful) {
                    val historyList = response.body() ?: emptyList()
                    _historyState.value = historyList
                    historyLoaded = true
                    cache.saveJson(cacheKey, gson.toJson(historyList))
                    
                    if (targetUserId == null) {
                        val now = java.time.LocalDateTime.now()
                        val shiftDate = if (now.hour < 5) now.minusDays(1) else now
                        val dateFormatterStr = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")
                        val todayStr = shiftDate.format(dateFormatterStr)
                        
                        val todayHistory = historyList.firstOrNull { it.tanggal?.startsWith(todayStr) == true }
                        if (todayHistory?.waktuMasuk != null && todayHistory.waktuKeluar != null) {
                            securityManager.setLastCompletedAttendanceDate(todayStr)
                        }
                    }
                }
            } catch (e: Exception) {
                // Offline — cache sudah di-load di atas
            }
        }
    }

    fun loadGeofence(token: String, force: Boolean = false) {
        // Load from cache first for instant display
        if (_geofenceState.value == null) {
            try {
                val cached = cache.getJson(OfflineCacheManager.KEY_GEOFENCE)
                if (cached != null) {
                    _geofenceState.value = gson.fromJson(cached, GeofenceDto::class.java)
                }
            } catch (e: Exception) {
                // Ignore cache parse errors
            }
        }

        if (!force && geofenceLoaded && _geofenceState.value != null) {
            return
        }

        // Fetch dari API di background (SWR - Stale While Revalidate)
        viewModelScope.launch {
            try {
                val response = api.getEmployeeGeofence("Bearer $token")
                if (response.isSuccessful) {
                    val geofence = response.body()?.data
                    _geofenceState.value = geofence
                    geofenceLoaded = true
                    if (geofence != null) {
                        cache.saveJson(OfflineCacheManager.KEY_GEOFENCE, gson.toJson(geofence))
                    }
                }
            } catch (e: Exception) {
                // Offline — cache sudah di-load di atas
            }
        }
    }

    fun checkIn(token: String, lat: Double, lng: Double, base64Photo: String, targetUserId: Int? = null) {
        viewModelScope.launch {
            _attendanceState.value = AttendanceState.Loading
            try {
                val req = CheckInRequest(lat, lng, base64Photo, targetUserId)
                val response = api.checkIn("Bearer $token", req)
                if (response.isSuccessful) {
                    _attendanceState.value = AttendanceState.Success("Absen Masuk Berhasil!")
                    loadHistory(token, force = true) // Force reload setelah check-in
                } else {
                    val errorString = response.errorBody()?.string() ?: ""
                    var errorMessage = errorString
                    try {
                        val jsonObject = org.json.JSONObject(errorString)
                        if (jsonObject.has("error")) {
                            errorMessage = jsonObject.getString("error")
                        }
                    } catch (e: Exception) { }
                    _attendanceState.value = AttendanceState.Error("Gagal absen: $errorMessage")
                }
            } catch (e: Exception) {
                _attendanceState.value = AttendanceState.Error(e.message ?: "Kesalahan jaringan")
            }
        }
    }
    fun checkOut(token: String, lat: Double, lng: Double, base64Photo: String, targetUserId: Int? = null) {
        viewModelScope.launch {
            _attendanceState.value = AttendanceState.Loading
            try {
                val req = CheckOutRequest(lat, lng, base64Photo, targetUserId)
                val response = api.checkOut("Bearer $token", req)
                if (response.isSuccessful) {
                    _attendanceState.value = AttendanceState.Success("Absen Keluar Berhasil!")
                    loadHistory(token, force = true) // Force reload setelah check-out
                } else {
                    val errorString = response.errorBody()?.string() ?: ""
                    var errorMessage = errorString
                    try {
                        val jsonObject = org.json.JSONObject(errorString)
                        if (jsonObject.has("error")) {
                            errorMessage = jsonObject.getString("error")
                        }
                    } catch (e: Exception) { }
                    _attendanceState.value = AttendanceState.Error("Gagal absen: $errorMessage")
                }
            } catch (e: Exception) {
                _attendanceState.value = AttendanceState.Error(e.message ?: "Kesalahan jaringan")
            }
        }
    }

    fun resetAttendanceState() {
        _attendanceState.value = AttendanceState.Idle
    }

    fun clearState() {
        _profileState.value = null
        _historyState.value = emptyList()
        _geofenceState.value = null
        _reverifStatus.value = null
        _attendanceState.value = AttendanceState.Idle
        profileLoaded = false
        geofenceLoaded = false
        historyLoaded = false
        lastTargetUserId = null
        lastMonth = null
        lastYear = null
        cache.clearAll()
    }
}

sealed class AttendanceState {
    object Idle : AttendanceState()
    object Loading : AttendanceState()
    data class Success(val message: String) : AttendanceState()
    data class Error(val message: String) : AttendanceState()
}
