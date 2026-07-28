package id.amr.poncafood.ui.admin

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.amr.poncafood.data.api.ApiClient
import id.amr.poncafood.data.api.FaceReverificationUserDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AdminVerifWajahViewModel(application: Application) : AndroidViewModel(application) {
    private val api = ApiClient.getClient(application)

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
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val response = api.getPendingFaceReverifications("Bearer $token")
                if (response.isSuccessful) {
                    _pendingRequests.value = response.body()?.data ?: emptyList()
                    hasFetched = true
                }
            } catch (e: Exception) {
                // Ignore for now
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
                    fetchPendingRequests(token)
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
                    fetchPendingRequests(token)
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
