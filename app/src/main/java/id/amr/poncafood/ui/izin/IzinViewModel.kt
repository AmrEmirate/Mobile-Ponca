package id.amr.poncafood.ui.izin

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.amr.poncafood.data.api.ApiClient
import id.amr.poncafood.data.api.IzinItemResponse
import id.amr.poncafood.data.api.IzinRequest
import id.amr.poncafood.data.local.OfflineCacheManager
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed class IzinState {
    object Idle : IzinState()
    object Loading : IzinState()
    data class Success(val message: String) : IzinState()
    data class Error(val message: String) : IzinState()
}

class IzinViewModel(application: Application) : AndroidViewModel(application) {
    private val api = ApiClient.getClient(application)
    private val cache = OfflineCacheManager(application)
    private val gson = Gson()

    private val _myIzinList = MutableStateFlow<List<IzinItemResponse>>(emptyList())
    val myIzinList: StateFlow<List<IzinItemResponse>> = _myIzinList

    private val _submitState = MutableStateFlow<IzinState>(IzinState.Idle)
    val submitState: StateFlow<IzinState> = _submitState

    private var lastTargetUserId: Int? = null
    private var izinLoaded = false

    fun loadMyIzin(token: String, targetUserId: Int? = null, force: Boolean = false) {
        val sameParams = lastTargetUserId == targetUserId
        
        if (!force && izinLoaded && sameParams) {
            return
        }
        
        lastTargetUserId = targetUserId
        val cacheKey = OfflineCacheManager.izinKey(targetUserId)

        // Load from cache
        try {
            val cached = cache.getJson(cacheKey)
            if (cached != null) {
                val type = object : TypeToken<List<IzinItemResponse>>() {}.type
                val cachedList: List<IzinItemResponse> = gson.fromJson(cached, type)
                _myIzinList.value = cachedList
                izinLoaded = true
                if (!force) return // Cache ada, tidak perlu fetch API
            }
        } catch (e: Exception) {
            // Ignore cache parse errors
        }

        // Fetch dari API hanya jika cache kosong atau force=true
        viewModelScope.launch {
            try {
                val response = api.getMyIzin("Bearer $token", targetUserId)
                if (response.isSuccessful) {
                    val list = response.body()?.data ?: emptyList()
                    _myIzinList.value = list
                    izinLoaded = true
                    cache.saveJson(cacheKey, gson.toJson(list))
                }
            } catch (e: Exception) {
                // Offline — cache sudah di-load di atas
            }
        }
    }

    fun submitIzin(token: String, jenisIzin: String, deskripsi: String, fotoBase64: String?, targetUserId: Int? = null, tanggal: String? = null) {
        viewModelScope.launch {
            _submitState.value = IzinState.Loading
            try {
                val request = IzinRequest(jenisIzin, deskripsi, fotoBase64, targetUserId, tanggal)
                val response = api.createIzin("Bearer $token", request)
                if (response.isSuccessful) {
                    _submitState.value = IzinState.Success(response.body()?.message ?: "Pengajuan izin berhasil dikirim")
                    loadMyIzin(token, targetUserId, force = true) // Force reload setelah submit
                } else {
                    val errorMsg = try {
                        val obj = org.json.JSONObject(response.errorBody()?.string() ?: "")
                        obj.optString("error", "Gagal mengirim pengajuan izin")
                    } catch (e: Exception) {
                        "Gagal mengirim pengajuan izin"
                    }
                    _submitState.value = IzinState.Error(errorMsg)
                }
            } catch (e: Exception) {
                _submitState.value = IzinState.Error(e.message ?: "Terjadi kesalahan")
            }
        }
    }
    
    fun resetSubmitState() {
        _submitState.value = IzinState.Idle
    }
}
