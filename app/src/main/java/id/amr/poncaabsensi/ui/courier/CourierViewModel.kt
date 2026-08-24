package id.amr.poncaabsensi.ui.courier

import android.app.Application
import android.content.Context
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import id.amr.poncaabsensi.data.api.ApiClient
import id.amr.poncaabsensi.data.dto.*
import id.amr.poncaabsensi.data.local.CourierDatabaseHelper
import id.amr.poncaabsensi.data.local.CourierSyncManager
import id.amr.poncaabsensi.data.local.CourierTrackingService
import id.amr.poncaabsensi.data.local.LocationTracker
import id.amr.poncaabsensi.data.local.SecurityManager
import id.amr.poncaabsensi.utils.SpatialMath
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.format.DateTimeFormatter

class CourierViewModel(application: Application) : AndroidViewModel(application) {

    private val context: Context get() = getApplication<Application>().applicationContext
    private val securityManager = SecurityManager(context)
    private val apiService = ApiClient.getClient(context)
    private val dbHelper = CourierDatabaseHelper(context)
    private val syncManager = CourierSyncManager(context)
    private val locationTracker = LocationTracker(context)
    private val gson = Gson()

    private val _assignment = MutableStateFlow<CourierAssignmentData?>(null)
    val assignment: StateFlow<CourierAssignmentData?> = _assignment.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    private val _pendingSyncCount = MutableStateFlow(0)
    val pendingSyncCount: StateFlow<Int> = _pendingSyncCount.asStateFlow()

    private val _currentLocation = MutableStateFlow<Location?>(null)
    val currentLocation: StateFlow<Location?> = _currentLocation.asStateFlow()

    init {
        updatePendingCount()
    }

    fun updatePendingCount() {
        _pendingSyncCount.value = dbHelper.getPendingCount()
    }

    fun refreshLocation() {
        viewModelScope.launch {
            try {
                val loc = locationTracker.getCurrentLocation()
                _currentLocation.value = loc
            } catch (e: Exception) {
                // Ignore location error
            }
        }
    }

    fun loadTodayAssignment(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            // Coba muat dari cache lokal terlebih dahulu
            val cachedJson = dbHelper.getCachedAssignment()
            if (!cachedJson.isNullOrBlank() && _assignment.value == null) {
                try {
                    val cachedData = gson.fromJson(cachedJson, CourierAssignmentData::class.java)
                    _assignment.value = cachedData
                } catch (e: Exception) {
                    // Ignore parse cache
                }
            }

            val token = securityManager.getToken()
            if (token.isNullOrEmpty()) {
                _errorMessage.value = "Sesi telah berakhir, silakan login kembali."
                _isLoading.value = false
                return@launch
            }

            try {
                if (syncManager.isOnline()) {
                    val response = apiService.getTodayCourierAssignment("Bearer $token")
                    if (response.isSuccessful) {
                        val body = response.body()
                        if (body?.data != null) {
                            _assignment.value = body.data
                            dbHelper.saveCachedAssignment(gson.toJson(body.data))
                        } else {
                            if (_assignment.value == null) {
                                _assignment.value = null
                            }
                        }
                    } else if (_assignment.value == null) {
                        _errorMessage.value = "Gagal memuat rute: ${response.message()}"
                    }
                } else if (_assignment.value == null) {
                    _errorMessage.value = "Sedang offline dan tidak ada cache rute tersimpan."
                }
            } catch (e: Exception) {
                if (_assignment.value == null) {
                    _errorMessage.value = "Koneksi bermasalah: ${e.message}"
                }
            } finally {
                _isLoading.value = false
                updatePendingCount()
            }
        }
    }

    fun startRoute() {
        val current = _assignment.value ?: return
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val token = securityManager.getToken() ?: ""
            try {
                if (syncManager.isOnline()) {
                    val response = apiService.startCourierAssignment("Bearer $token", current.id)
                    if (response.isSuccessful && response.body()?.data != null) {
                        _assignment.value = response.body()!!.data
                    } else {
                        // Optimistic local update jika request gagal
                        _assignment.value = current.copy(status = "in_progress")
                    }
                } else {
                    _assignment.value = current.copy(status = "in_progress")
                }

                // Simpan cache status terbaru
                _assignment.value?.let { dbHelper.saveCachedAssignment(gson.toJson(it)) }

                // Start Foreground Service Tracking
                val firstStopName = current.route?.stops?.firstOrNull()?.storeName ?: "Toko Pertama"
                CourierTrackingService.startTracking(
                    context = context,
                    assignmentId = current.id,
                    routeName = current.route?.routeName ?: "Rute Pengantaran",
                    targetStore = firstStopName,
                    polylineJson = current.route?.pathPolyline
                )

                _successMessage.value = "Rute pengantaran dimulai! Tracking GPS aktif."
            } catch (e: Exception) {
                _errorMessage.value = "Gagal memulai rute: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun completeRoute() {
        val current = _assignment.value ?: return
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val token = securityManager.getToken() ?: ""
            try {
                // Stop Foreground Service Tracking
                CourierTrackingService.stopTracking(context)

                if (syncManager.isOnline()) {
                    val response = apiService.completeCourierAssignment("Bearer $token", current.id)
                    if (response.isSuccessful && response.body()?.data != null) {
                        _assignment.value = response.body()!!.data
                    } else {
                        _assignment.value = current.copy(status = "completed")
                    }
                    syncManager.syncPendingBuffer()
                } else {
                    _assignment.value = current.copy(status = "completed")
                }

                _assignment.value?.let { dbHelper.saveCachedAssignment(gson.toJson(it)) }
                _successMessage.value = "Selamat! Seluruh rute pengantaran hari ini telah selesai."
            } catch (e: Exception) {
                _errorMessage.value = "Gagal menyelesaikan rute: ${e.message}"
            } finally {
                _isLoading.value = false
                updatePendingCount()
            }
        }
    }

    fun checkInStop(stop: RouteStopDto, notes: String? = null) {
        val current = _assignment.value ?: return
        viewModelScope.launch {
            _isLoading.value = true
            val nowStr = DateTimeFormatter.ISO_INSTANT.format(Instant.now())

            // 1. Simpan ke buffer SQLite lokal
            dbHelper.insertVisit(
                assignmentId = current.id,
                stopId = stop.id,
                checkinTime = nowStr,
                notes = notes
            )

            // 2. Update local state visits
            val existingVisits = (current.visits ?: emptyList()).toMutableList()
            val newVisit = StoreVisitDto(
                assignmentId = current.id,
                routeStopId = stop.id,
                checkinTime = nowStr,
                notes = notes,
                stop = stop
            )
            existingVisits.removeAll { it.routeStopId == stop.id }
            existingVisits.add(newVisit)

            val updatedAssignment = current.copy(visits = existingVisits)
            _assignment.value = updatedAssignment
            dbHelper.saveCachedAssignment(gson.toJson(updatedAssignment))

            // 3. Update target berikutnya ke Notification Foreground Service
            val nextStop = getNextTargetStop(updatedAssignment)
            if (nextStop != null) {
                CourierTrackingService.updateTargetStore(context, nextStop.storeName)
            }

            // 4. Coba sync langsung jika online
            val token = securityManager.getToken()
            if (syncManager.isOnline() && !token.isNullOrEmpty()) {
                try {
                    apiService.checkInCourierStop(
                        token = "Bearer $token",
                        stopId = stop.id,
                        request = CheckInStopRequest(
                            assignmentId = current.id,
                            notes = notes,
                            checkinTime = nowStr
                        )
                    )
                    dbHelper.markVisitsSynced(listOf()) // managed in sync
                } catch (e: Exception) {
                    // Antrean lokal sudah tersimpan
                }
            }

            _successMessage.value = "Check-in di ${stop.storeName} berhasil!"
            _isLoading.value = false
            updatePendingCount()
        }
    }

    fun syncBufferNow() {
        viewModelScope.launch {
            _isLoading.value = true
            val synced = syncManager.syncPendingBuffer()
            updatePendingCount()
            if (synced) {
                _successMessage.value = "Data offline berhasil disinkronisasi ke server."
                loadTodayAssignment(forceRefresh = true)
            } else {
                _errorMessage.value = if (!syncManager.isOnline()) "Perangkat sedang offline." else "Tidak ada antrean data atau gagal sync."
            }
            _isLoading.value = false
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }

    fun getNextTargetStop(assignmentData: CourierAssignmentData?): RouteStopDto? {
        val stops = assignmentData?.route?.stops?.sortedBy { it.sequenceOrder } ?: return null
        val visitedStopIds = assignmentData.visits?.map { it.routeStopId }?.toSet() ?: emptySet()
        return stops.firstOrNull { it.id !in visitedStopIds }
    }

    fun isStopCompleted(stopId: Int): Boolean {
        return _assignment.value?.visits?.any { it.routeStopId == stopId } == true
    }

    fun isStopActiveTarget(stop: RouteStopDto): Boolean {
        val next = getNextTargetStop(_assignment.value)
        return next?.id == stop.id
    }

    fun canCheckIn(stop: RouteStopDto): Boolean {
        if (_assignment.value?.status != "in_progress") return false
        if (isStopCompleted(stop.id)) return false
        val next = getNextTargetStop(_assignment.value)
        return next?.id == stop.id
    }
}
