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
    private val _attendanceState = MutableStateFlow<AttendanceState>(AttendanceState.Idle)
    val attendanceState: StateFlow<AttendanceState> = _attendanceState

    private val _profileState = MutableStateFlow<UserProfileResponse?>(null)
    val profileState: StateFlow<UserProfileResponse?> = _profileState

    private val _historyState = MutableStateFlow<List<HistoryItemResponse>>(emptyList())
    val historyState: StateFlow<List<HistoryItemResponse>> = _historyState

    private val _geofenceState = MutableStateFlow<GeofenceDto?>(null)
    val geofenceState: StateFlow<GeofenceDto?> = _geofenceState

    fun loadProfile(token: String) {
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

    fun loadHistory(token: String, targetUserId: Int? = null) {
        viewModelScope.launch {
            try {
                val response = api.getHistory("Bearer $token", targetUserId)
                if (response.isSuccessful) {
                    _historyState.value = response.body() ?: emptyList()
                }
            } catch (e: Exception) {
                // Handle error
            }
        }
    }

    fun loadGeofence(token: String) {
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
                // Offline fallback
                saveOfflineAbsensi("CHECK_IN", token, lat, lng, base64Photo, targetUserId)
                _attendanceState.value = AttendanceState.Success("Koneksi gagal. Absen masuk disimpan Offline!")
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
                // Offline fallback
                saveOfflineAbsensi("CHECK_OUT", token, lat, lng, base64Photo, targetUserId)
                _attendanceState.value = AttendanceState.Success("Koneksi gagal. Absen keluar disimpan Offline!")
            }
        }
    }

    private fun saveOfflineAbsensi(type: String, token: String, lat: Double, lng: Double, base64Photo: String, targetUserId: Int?) {
        viewModelScope.launch {
            val db = id.amr.poncafood.data.local.room.AppDatabase.getDatabase(getApplication())
            val absensi = id.amr.poncafood.data.local.room.OfflineAbsensi(
                type = type,
                lat = lat,
                lng = lng,
                base64Photo = base64Photo,
                token = token,
                targetUserId = targetUserId
            )
            db.absensiDao().insert(absensi)
            
            // Schedule sync worker
            val constraints = androidx.work.Constraints.Builder()
                .setRequiredNetworkType(androidx.work.NetworkType.CONNECTED)
                .build()
            val workRequest = androidx.work.OneTimeWorkRequestBuilder<id.amr.poncafood.worker.SyncWorker>()
                .setConstraints(constraints)
                .build()
            androidx.work.WorkManager.getInstance(getApplication()).enqueue(workRequest)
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
