package id.amr.poncafood.ui.admin

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.amr.poncafood.data.api.ApiClient
import id.amr.poncafood.data.api.IzinItemResponse
import id.amr.poncafood.data.api.StatusRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AdminIzinViewModel(application: Application) : AndroidViewModel(application) {
    private val api = ApiClient.getClient(application)

    private val _allIzinList = MutableStateFlow<List<IzinItemResponse>>(emptyList())
    val allIzinList: StateFlow<List<IzinItemResponse>> = _allIzinList

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage

    fun loadAllIzin(token: String, force: Boolean = false) {
        if (!force && _allIzinList.value.isNotEmpty()) {
            return
        }
        viewModelScope.launch {
            try {
                val response = api.getAllIzin("Bearer $token")
                if (response.isSuccessful) {
                    _allIzinList.value = response.body()?.data ?: emptyList()
                }
            } catch (e: Exception) {
                // Ignore for now
            }
        }
    }

    fun updateStatus(token: String, id: Int, newStatus: String) {
        viewModelScope.launch {
            try {
                val request = StatusRequest(newStatus)
                val response = api.updateIzinStatus("Bearer $token", id, request)
                if (response.isSuccessful) {
                    _statusMessage.value = "Berhasil mengubah status izin."
                    loadAllIzin(token)
                } else {
                    _statusMessage.value = "Gagal mengubah status."
                }
            } catch (e: Exception) {
                _statusMessage.value = e.message ?: "Terjadi kesalahan"
            }
        }
    }

    fun clearMessage() {
        _statusMessage.value = null
    }
}
