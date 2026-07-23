package id.amr.poncafood.ui.admin

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.amr.poncafood.data.api.*
import id.amr.poncafood.data.local.SecurityManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class AdminReportViewModel(
    private val securityManager: SecurityManager,
    private val context: Context
) : ViewModel() {

    private val api = ApiClient.getClient(context)

    private val _reportList = MutableStateFlow<List<ReportItemDto>>(emptyList())
    val reportList: StateFlow<List<ReportItemDto>> = _reportList.asStateFlow()

    private val _analytics = MutableStateFlow<AnalyticsDto?>(null)
    val analytics: StateFlow<AnalyticsDto?> = _analytics.asStateFlow()

    private val _salaryReportList = MutableStateFlow<List<SalaryReportItemDto>>(emptyList())
    val salaryReportList: StateFlow<List<SalaryReportItemDto>> = _salaryReportList.asStateFlow()

    private val _geofence = MutableStateFlow(GeofenceDto(-6.3351622, 106.7692376, 5f))
    val geofence: StateFlow<GeofenceDto> = _geofence.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun fetchReport() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val token = securityManager.getToken() ?: ""
                val response = api.getReport("Bearer $token")
                if (response.isSuccessful) {
                    _reportList.value = response.body()?.data ?: emptyList()
                } else {
                    _error.value = "Failed to fetch report"
                }
                
                val analyticsResponse = api.getAnalytics("Bearer $token")
                if (analyticsResponse.isSuccessful) {
                    _analytics.value = analyticsResponse.body()?.data
                }
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun fetchSalaryReport(startDate: String, endDate: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val token = securityManager.getToken() ?: ""
                val response = api.getSalaryReport("Bearer $token", startDate, endDate)
                if (response.isSuccessful) {
                    _salaryReportList.value = response.body()?.data ?: emptyList()
                } else {
                    _error.value = "Failed to fetch salary report"
                }
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun fetchGeofence() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val token = securityManager.getToken() ?: ""
                val response = api.getGeofence("Bearer $token")
                if (response.isSuccessful) {
                    val geofenceData = response.body()?.data
                    if (geofenceData != null) {
                        _geofence.value = geofenceData
                    }
                } else {
                    _error.value = "Failed to fetch geofence"
                }
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateGeofence(latitude: Double, longitude: Double, radius: Float, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val token = securityManager.getToken() ?: ""
                val request = UpdateGeofenceRequest(latitude, longitude, radius)
                val response = api.updateGeofence("Bearer $token", request)
                if (response.isSuccessful) {
                    _geofence.value = GeofenceDto(latitude, longitude, radius)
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
