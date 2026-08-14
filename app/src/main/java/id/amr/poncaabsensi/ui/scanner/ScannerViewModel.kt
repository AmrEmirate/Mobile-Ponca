package id.amr.poncaabsensi.ui.scanner

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.amr.poncaabsensi.data.api.ApiClient
import id.amr.poncaabsensi.data.dto.KaryawanDto
import id.amr.poncaabsensi.data.local.OfflineCacheManager
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ScannerViewModel(application: Application) : AndroidViewModel(application) {
    private val api = ApiClient.getClient(application)
    private val cache = OfflineCacheManager(application)
    private val gson = Gson()

    private val _karyawanList = MutableStateFlow<List<KaryawanDto>>(emptyList())
    val karyawanList: StateFlow<List<KaryawanDto>> = _karyawanList

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private var karyawanLoaded = false

    fun loadKaryawanList(token: String, force: Boolean = false) {
        if (!force && karyawanLoaded) {
            return
        }

        // Load from cache
        if (_karyawanList.value.isEmpty()) {
            try {
                val cached = cache.getJson(OfflineCacheManager.KEY_KARYAWAN_LIST)
                if (cached != null) {
                    val type = object : TypeToken<List<KaryawanDto>>() {}.type
                    val cachedList: List<KaryawanDto> = gson.fromJson(cached, type)
                    if (cachedList.isNotEmpty()) {
                        _karyawanList.value = cachedList
                        karyawanLoaded = true
                        if (!force) return // Cache ada, tidak perlu fetch API
                    }
                }
            } catch (e: Exception) {
                // Ignore cache parse errors
            }
        } else if (!force) {
            karyawanLoaded = true
            return
        }

        // Fetch dari API hanya jika cache kosong atau force=true
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val response = api.getKaryawanList("Bearer $token")
                if (response.isSuccessful && response.body() != null) {
                    val list = response.body()!!
                    _karyawanList.value = list
                    karyawanLoaded = true
                    cache.saveJson(OfflineCacheManager.KEY_KARYAWAN_LIST, gson.toJson(list))
                } else {
                    if (_karyawanList.value.isEmpty()) {
                        _error.value = "Gagal memuat daftar karyawan"
                    }
                }
            } catch (e: Exception) {
                if (_karyawanList.value.isEmpty()) {
                    _error.value = e.message ?: "Terjadi kesalahan jaringan"
                }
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
                    val todayHistory = history.firstOrNull { it.tanggal?.startsWith(todayStr) == true }
                    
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
