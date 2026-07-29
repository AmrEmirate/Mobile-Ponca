package id.amr.poncafood.ui.admin

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.amr.poncafood.data.api.ApiClient
import id.amr.poncafood.data.api.IzinItemResponse
import id.amr.poncafood.data.api.StatusRequest
import id.amr.poncafood.data.local.OfflineCacheManager
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AdminIzinViewModel(application: Application) : AndroidViewModel(application) {
    private val api = ApiClient.getClient(application)
    private val cache = OfflineCacheManager(application)
    private val gson = Gson()

    private val _allIzinList = MutableStateFlow<List<IzinItemResponse>>(emptyList())
    val allIzinList: StateFlow<List<IzinItemResponse>> = _allIzinList

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage

    private var izinLoaded = false

    fun loadAllIzin(token: String, force: Boolean = false) {
        if (!force && izinLoaded) {
            return
        }

        // Load from cache
        if (_allIzinList.value.isEmpty()) {
            try {
                val cached = cache.getJson(OfflineCacheManager.KEY_ADMIN_IZIN_ALL)
                if (cached != null) {
                    val type = object : TypeToken<List<IzinItemResponse>>() {}.type
                    val cachedList: List<IzinItemResponse> = gson.fromJson(cached, type)
                    if (cachedList.isNotEmpty()) {
                        _allIzinList.value = cachedList
                        izinLoaded = true
                        if (!force) return // Cache ada, tidak perlu fetch API
                    }
                }
            } catch (e: Exception) {
                // Ignore cache parse errors
            }
        } else if (!force) {
            izinLoaded = true
            return
        }

        // Fetch dari API hanya jika cache kosong atau force=true
        viewModelScope.launch {
            try {
                val response = api.getAllIzin("Bearer $token")
                if (response.isSuccessful) {
                    val list = response.body()?.data ?: emptyList()
                    _allIzinList.value = list
                    izinLoaded = true
                    cache.saveJson(OfflineCacheManager.KEY_ADMIN_IZIN_ALL, gson.toJson(list))
                }
            } catch (e: Exception) {
                // Offline — cache sudah di-load di atas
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
                    loadAllIzin(token, force = true) // Force reload setelah update status
                } else {
                    val errorMsg = try {
                        val obj = org.json.JSONObject(response.errorBody()?.string() ?: "")
                        obj.optString("error", "Gagal mengubah status.")
                    } catch (e: Exception) {
                        "Gagal mengubah status."
                    }
                    _statusMessage.value = errorMsg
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
