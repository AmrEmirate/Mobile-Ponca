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

    private val _serverTimeOffset = MutableStateFlow<Long>(0L)
    val serverTimeOffset: StateFlow<Long> = _serverTimeOffset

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

    fun requestFaceReverification(token: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                val response = api.requestFaceReverification("Bearer $token")
                if (response.isSuccessful) {
                    loadProfile(token)
                    onResult(true, "Permintaan berhasil dikirim.")
                } else {
                    onResult(false, "Gagal mengirim permintaan.")
                }
            } catch (e: Exception) {
                onResult(false, e.message ?: "Terjadi kesalahan jaringan")
            }
        }
    }

    fun loadServerTime() {
        viewModelScope.launch {
            try {
                val response = api.getServerTime()
                if (response.isSuccessful) {
                    val serverTime = response.body()?.serverTime ?: return@launch
                    val localTime = System.currentTimeMillis()
                    _serverTimeOffset.value = serverTime - localTime
                }
            } catch (e: Exception) {
                // Ignore error, fallback to 0 offset (local time)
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
                saveOfflineAbsen(token, true, lat, lng, base64Photo, targetUserId)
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
                saveOfflineAbsen(token, false, lat, lng, base64Photo, targetUserId)
            }
        }
    }

    private fun saveOfflineAbsen(token: String, isCheckIn: Boolean, lat: Double, lng: Double, base64Photo: String, targetUserId: Int?) {
        viewModelScope.launch {
            try {
                val db = id.amr.poncafood.data.local.room.AppDatabase.getDatabase(getApplication())
                val entity = id.amr.poncafood.data.local.room.OfflineAbsenEntity(
                    isCheckIn = isCheckIn,
                    latitude = lat,
                    longitude = lng,
                    base64Photo = base64Photo,
                    targetUserId = targetUserId,
                    token = token
                )
                db.offlineAbsenDao().insertAbsen(entity)

                val workRequest = androidx.work.OneTimeWorkRequestBuilder<id.amr.poncafood.worker.SyncWorker>()
                    .setConstraints(
                        androidx.work.Constraints.Builder()
                            .setRequiredNetworkType(androidx.work.NetworkType.CONNECTED)
                            .build()
                    )
                    .build()
                androidx.work.WorkManager.getInstance(getApplication()).enqueue(workRequest)

                _attendanceState.value = AttendanceState.Success("Absen disimpan offline dan akan disinkronisasi nanti.")
            } catch (e: Exception) {
                _attendanceState.value = AttendanceState.Error("Kesalahan saat menyimpan offline: ${e.message}")
            }
        }
    }

    fun resetAttendanceState() {
        _attendanceState.value = AttendanceState.Idle
    }

    fun handleCameraNavigation(context: android.content.Context, onNavigate: (Boolean) -> Unit) {
        val todayStr = java.time.Instant.ofEpochMilli(System.currentTimeMillis() + _serverTimeOffset.value)
            .atZone(java.time.ZoneId.of("Asia/Jakarta"))
            .toLocalDateTime()
            .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"))
        val todayHistory = _historyState.value.firstOrNull { it.tanggal.startsWith(todayStr) }
        
        val hasCheckedIn = todayHistory?.waktuMasuk != null
        val hasCheckedOut = todayHistory?.waktuKeluar != null
        
        val currentHour = java.time.Instant.ofEpochMilli(System.currentTimeMillis() + _serverTimeOffset.value)
            .atZone(java.time.ZoneId.of("Asia/Jakarta"))
            .toLocalDateTime().hour
            
        if (hasCheckedIn && hasCheckedOut) {
            android.widget.Toast.makeText(context, "Absensi hari ini sudah selesai.", android.widget.Toast.LENGTH_SHORT).show()
        } else if (!hasCheckedIn && currentHour < 5) {
            android.widget.Toast.makeText(context, "Absen masuk baru bisa dilakukan setelah jam 05:00.", android.widget.Toast.LENGTH_SHORT).show()
        } else {
            val isCheckOut = hasCheckedIn && !hasCheckedOut
            onNavigate(isCheckOut)
        }
    }
}

sealed class AttendanceState {
    object Idle : AttendanceState()
    object Loading : AttendanceState()
    data class Success(val message: String) : AttendanceState()
    data class Error(val message: String) : AttendanceState()
}
