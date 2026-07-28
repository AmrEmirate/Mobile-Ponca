package id.amr.poncafood.ui.scanner

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.amr.poncafood.data.api.ApiClient
import id.amr.poncafood.data.api.KaryawanDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ScannerViewModel(application: Application) : AndroidViewModel(application) {
    private val api = ApiClient.getClient(application)

    private val _karyawanList = MutableStateFlow<List<KaryawanDto>>(emptyList())
    val karyawanList: StateFlow<List<KaryawanDto>> = _karyawanList

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    fun loadKaryawanList(token: String, force: Boolean = false) {
        if (!force && _karyawanList.value.isNotEmpty()) {
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val response = api.getKaryawanList("Bearer $token")
                if (response.isSuccessful && response.body() != null) {
                    _karyawanList.value = response.body()!!
                } else {
                    _error.value = "Gagal memuat daftar karyawan"
                }
            } catch (e: Exception) {
                _error.value = e.message ?: "Terjadi kesalahan jaringan"
            } finally {
                _isLoading.value = false
            }
        }
    }
    fun checkEmployeeStatus(token: String, userId: Int, onResult: (isCheckOut: Boolean) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val response = api.getHistory("Bearer $token", userId)
                if (response.isSuccessful && response.body() != null) {
                    val history = response.body()!!
                    val todayStr = java.time.LocalDate.now().toString()
                    val todayHistory = history.firstOrNull { it.tanggal.startsWith(todayStr) }
                    
                    val hasCheckedIn = todayHistory?.waktuMasuk != null
                    val hasCheckedOut = todayHistory?.waktuKeluar != null
                    
                    val isCheckOut = hasCheckedIn && !hasCheckedOut
                    onResult(isCheckOut)
                } else {
                    _error.value = "Gagal memuat status karyawan"
                }
            } catch (e: Exception) {
                _error.value = e.message ?: "Terjadi kesalahan jaringan"
            } finally {
                _isLoading.value = false
            }
        }
    }
}
