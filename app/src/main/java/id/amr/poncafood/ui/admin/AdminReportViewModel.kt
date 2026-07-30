package id.amr.poncafood.ui.admin

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.amr.poncafood.data.api.*
import id.amr.poncafood.data.local.SecurityManager
import id.amr.poncafood.data.local.OfflineCacheManager
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AdminReportViewModel(
    private val securityManager: SecurityManager,
    private val context: Context
) : ViewModel() {

    private val api = ApiClient.getClient(context)
    private val cache = OfflineCacheManager(context)
    private val gson = Gson()

    private val _reportList = MutableStateFlow<List<ReportItemDto>>(emptyList())
    val reportList: StateFlow<List<ReportItemDto>> = _reportList.asStateFlow()

    private val _salaryReportList = MutableStateFlow<List<SalaryReportItemDto>>(emptyList())
    val salaryReportList: StateFlow<List<SalaryReportItemDto>> = _salaryReportList.asStateFlow()

    private val _geofence = MutableStateFlow(GeofenceDto(latitude = -6.3351622, longitude = 106.7692376, radius = 5f))
    val geofence: StateFlow<GeofenceDto> = _geofence.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var reportLoaded = false
    private var geofenceLoaded = false
    private var lastSalaryKey: String? = null

    fun fetchReport(force: Boolean = false) {
        if (!force && reportLoaded) {
            return
        }

        // Load from cache
        if (_reportList.value.isEmpty()) {
            try {
                val cached = cache.getJson(OfflineCacheManager.KEY_ADMIN_REPORT)
                if (cached != null) {
                    val type = object : TypeToken<List<ReportItemDto>>() {}.type
                    val cachedList: List<ReportItemDto> = gson.fromJson(cached, type)
                    if (cachedList.isNotEmpty()) {
                        _reportList.value = cachedList
                        reportLoaded = true
                        if (!force) return
                    }
                }
            } catch (e: Exception) {
                // Ignore cache parse errors
            }
        } else if (!force) {
            reportLoaded = true
            return
        }

        // Fetch dari API hanya jika cache kosong atau force=true
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val token = securityManager.getToken() ?: ""
                val response = api.getReport("Bearer $token")
                if (response.isSuccessful) {
                    val list = response.body()?.data ?: emptyList()
                    _reportList.value = list
                    reportLoaded = true
                    cache.saveJson(OfflineCacheManager.KEY_ADMIN_REPORT, gson.toJson(list))
                } else {
                    if (_reportList.value.isEmpty()) {
                        _error.value = "Failed to fetch report"
                    }
                }
            } catch (e: Exception) {
                if (_reportList.value.isEmpty()) {
                    _error.value = e.message
                }
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun fetchSalaryReport(startDate: String, endDate: String, force: Boolean = false) {
        val cacheKey = OfflineCacheManager.salaryKey(startDate, endDate)
        
        if (!force && lastSalaryKey == cacheKey && _salaryReportList.value.isNotEmpty()) {
            return
        }
        lastSalaryKey = cacheKey

        // Load from cache
        try {
            val cached = cache.getJson(cacheKey)
            if (cached != null) {
                val type = object : TypeToken<List<SalaryReportItemDto>>() {}.type
                val cachedList: List<SalaryReportItemDto> = gson.fromJson(cached, type)
                if (cachedList.isNotEmpty()) {
                    _salaryReportList.value = cachedList
                    if (!force) return
                }
            }
        } catch (e: Exception) {
            // Ignore cache parse errors
        }

        // Fetch dari API hanya jika cache kosong atau force=true
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val token = securityManager.getToken() ?: ""
                val response = api.getSalaryReport("Bearer $token", startDate, endDate)
                if (response.isSuccessful) {
                    val list = response.body()?.data ?: emptyList()
                    _salaryReportList.value = list
                    cache.saveJson(cacheKey, gson.toJson(list))
                } else {
                    if (_salaryReportList.value.isEmpty()) {
                        _error.value = "Failed to fetch salary report"
                    }
                }
            } catch (e: Exception) {
                if (_salaryReportList.value.isEmpty()) {
                    _error.value = e.message
                }
            } finally {
                _isLoading.value = false
            }
        }
    }

    private val _lokasiList = MutableStateFlow<List<MasterLokasiDto>>(emptyList())
    val lokasiList: StateFlow<List<MasterLokasiDto>> = _lokasiList.asStateFlow()

    fun fetchLokasis(force: Boolean = false) {
        viewModelScope.launch {
            try {
                val token = securityManager.getToken() ?: ""
                val response = api.getLokasis("Bearer $token")
                if (response.isSuccessful) {
                    val list = response.body()?.data ?: emptyList()
                    _lokasiList.value = list
                }
            } catch (e: Exception) {
                // Ignore error
            }
        }
    }

    fun createLokasi(
        namaPlace: String,
        tipe: String,
        alamat: String?,
        latitude: Double,
        longitude: Double,
        radius: Float,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val token = securityManager.getToken() ?: ""
                val req = CreateLokasiRequest(namaPlace, tipe, alamat, latitude, longitude, radius)
                val res = api.createLokasi("Bearer $token", req)
                if (res.isSuccessful) {
                    fetchLokasis(force = true)
                    onSuccess()
                } else {
                    _error.value = res.errorBody()?.string() ?: "Gagal membuat lokasi baru"
                }
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun fetchGeofence(id: Int? = null, force: Boolean = false) {
        if (!force && geofenceLoaded && id == null) {
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val token = securityManager.getToken() ?: ""
                val response = api.getGeofence("Bearer $token", id)
                if (response.isSuccessful) {
                    val geofenceData = response.body()?.data
                    if (geofenceData != null) {
                        _geofence.value = geofenceData
                        geofenceLoaded = true
                    }
                } else {
                    if (!geofenceLoaded) {
                        _error.value = "Failed to fetch geofence"
                    }
                }
            } catch (e: Exception) {
                if (!geofenceLoaded) {
                    _error.value = e.message
                }
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateGeofence(
        id: Int? = null,
        namaPlace: String? = null,
        tipe: String? = null,
        latitude: Double,
        longitude: Double,
        radius: Float,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val token = securityManager.getToken() ?: ""
                val request = UpdateGeofenceRequest(
                    id = id ?: _geofence.value.id,
                    nama_place = namaPlace ?: _geofence.value.namaPlace,
                    tipe = tipe ?: _geofence.value.tipe,
                    latitude = latitude,
                    longitude = longitude,
                    radius = radius
                )
                val response = api.updateGeofence("Bearer $token", request)
                if (response.isSuccessful) {
                    val newGeofence = GeofenceDto(
                        id = id ?: _geofence.value.id,
                        namaPlace = namaPlace ?: _geofence.value.namaPlace,
                        tipe = tipe ?: _geofence.value.tipe,
                        latitude = latitude,
                        longitude = longitude,
                        radius = radius
                    )
                    _geofence.value = newGeofence
                    fetchLokasis(force = true)
                    onSuccess.invoke()
                } else {
                    _error.value = "Failed to update geofence"
                }
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    class Factory(private val securityManager: SecurityManager, private val context: Context) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(AdminReportViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return AdminReportViewModel(securityManager, context) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
