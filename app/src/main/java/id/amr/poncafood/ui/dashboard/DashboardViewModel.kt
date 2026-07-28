package id.amr.poncafood.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.amr.poncafood.data.api.CheckInRequest
import id.amr.poncafood.data.api.CheckOutRequest
import id.amr.poncafood.data.api.PoncaApiService
import id.amr.poncafood.data.api.ApiClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

import id.amr.poncafood.data.api.UserProfileResponse
import id.amr.poncafood.data.api.HistoryItemResponse
import id.amr.poncafood.data.api.GeofenceDto

class DashboardViewModel(application: Application) : AndroidViewModel(application) {
    private val api = ApiClient.getClient(application)
    private val securityManager = id.amr.poncafood.data.local.SecurityManager(application)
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

    fun loadProfile(token: String, force: Boolean = false) {
        if (!force && _profileState.value != null) {
            return
        }
        viewModelScope.launch {
            try {
                val response = api.getProfile("Bearer $token")
                if (response.isSuccessful) {
                    _profileState.value = response.body()
                }
            } catch (e: Exception) {
                // Handle error silently or show a message
            }
        }
    }
    private var lastTargetUserId: Int? = null
    private var lastMonth: Int? = null
    private var lastYear: Int? = null

    fun loadHistory(token: String, targetUserId: Int? = null, month: Int? = null, year: Int? = null, force: Boolean = false) {
        if (!force && _historyState.value.isNotEmpty() && lastTargetUserId == targetUserId && lastMonth == month && lastYear == year) {
            return
        }
        
        lastTargetUserId = targetUserId
        lastMonth = month
        lastYear = year

        viewModelScope.launch {
            try {
                val response = api.getHistory("Bearer $token", targetUserId, month, year)
                if (response.isSuccessful) {
                    val historyList = response.body() ?: emptyList()
                    _historyState.value = historyList
                    
                    if (targetUserId == null) {
                        val now = java.time.LocalDateTime.now()
                        val shiftDate = if (now.hour < 5) now.minusDays(1) else now
                        val dateFormatterStr = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")
                        val todayStr = shiftDate.format(dateFormatterStr)
                        
                        val todayHistory = historyList.firstOrNull { it.tanggal.startsWith(todayStr) }
                        if (todayHistory?.waktuMasuk != null && todayHistory?.waktuKeluar != null) {
                            securityManager.setLastCompletedAttendanceDate(todayStr)
                        }
                    }
                }
            } catch (e: Exception) {
                // Handle error
            }
        }
    }

    fun loadGeofence(token: String, force: Boolean = false) {
        if (!force && _geofenceState.value != null) {
            return
        }
        viewModelScope.launch {
            try {
                val response = api.getEmployeeGeofence("Bearer $token")
                if (response.isSuccessful) {
                    _geofenceState.value = response.body()?.data
                }
            } catch (e: Exception) {
                // Handle error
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
                    loadHistory(token) // Reload history after check-in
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
                    loadHistory(token)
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
}

sealed class AttendanceState {
    object Idle : AttendanceState()
    object Loading : AttendanceState()
    data class Success(val message: String) : AttendanceState()
    data class Error(val message: String) : AttendanceState()
}
