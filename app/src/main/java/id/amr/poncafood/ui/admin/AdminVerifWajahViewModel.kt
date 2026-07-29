package id.amr.poncafood.ui.admin

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.amr.poncafood.data.api.ApiClient
import id.amr.poncafood.data.api.FaceReverificationUserDto
import id.amr.poncafood.data.local.OfflineCacheManager
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AdminVerifWajahViewModel(application: Application) : AndroidViewModel(application) {
    private val api = ApiClient.getClient(application)
    private val cache = OfflineCacheManager(application)
    private val gson = Gson()

    private val _pendingRequests = MutableStateFlow<List<FaceReverificationUserDto>>(emptyList())
    val pendingRequests: StateFlow<List<FaceReverificationUserDto>> = _pendingRequests

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _actionStatus = MutableStateFlow<String?>(null)
    val actionStatus: StateFlow<String?> = _actionStatus

    private var hasFetched = false

    fun fetchPendingRequests(token: String, force: Boolean = false) {
        if (!force && hasFetched) {
            return
        }

        // Load from cache first
        if (!hasFetched) {
            try {
                val cached = cache.getJson(OfflineCacheManager.KEY_ADMIN_FACE_VERIF)
                if (cached != null) {
                    val type = object : TypeToken<List<FaceReverificationUserDto>>() {}.type
                    val cachedList: List<FaceReverificationUserDto> = gson.fromJson(cached, type)
                    _pendingRequests.value = cachedList
                    hasFetched = true
                    if (!force) return // Cache ada, tidak perlu fetch API
                }
            } catch (e: Exception) {
                // Ignore cache parse errors
            }
        } else if (!force) {
            hasFetched = true
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            try {
                val response = api.getPendingFaceReverifications("Bearer $token")
                if (response.isSuccessful) {
                    val list = response.body()?.data ?: emptyList()
                    _pendingRequests.value = list
                    hasFetched = true
                    cache.saveJson(OfflineCacheManager.KEY_ADMIN_FACE_VERIF, gson.toJson(list))
                }
            } catch (e: Exception) {
                // Offline — cache sudah di-load di atas
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun approveRequest(token: String, userId: Int) {
        viewModelScope.launch {
            try {
                val response = api.approveFaceReverification("Bearer $token", userId)
                if (response.isSuccessful) {
                    _actionStatus.value = "Disetujui"
                    fetchPendingRequests(token, force = true)
                } else {
                    _actionStatus.value = "Gagal menyetujui"
                }
            } catch (e: Exception) {
                _actionStatus.value = "Terjadi kesalahan"
            }
        }
    }

    fun rejectRequest(token: String, userId: Int) {
        viewModelScope.launch {
            try {
                val response = api.rejectFaceReverification("Bearer $token", userId)
                if (response.isSuccessful) {
                    _actionStatus.value = "Ditolak"
                    fetchPendingRequests(token, force = true)
                } else {
                    _actionStatus.value = "Gagal menolak"
                }
            } catch (e: Exception) {
                _actionStatus.value = "Terjadi kesalahan"
            }
        }
    }

    fun clearStatus() {
        _actionStatus.value = null
    }
}
