package id.amr.poncafood.ui.admin

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.amr.poncafood.data.api.CreateEmployeeRequest
import id.amr.poncafood.data.api.EmployeeDto

import id.amr.poncafood.data.api.PoncaApiService
import id.amr.poncafood.data.api.ApiClient
import id.amr.poncafood.data.api.UpdateEmployeeRequest
import id.amr.poncafood.data.local.SecurityManager
import id.amr.poncafood.data.local.OfflineCacheManager
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.MultipartBody
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.asRequestBody

import java.io.File
import java.io.FileOutputStream

class AdminEmployeeViewModel(
    private val securityManager: SecurityManager,
    private val context: Context
) : ViewModel() {

    private val apiService = ApiClient.getClient(context)
    private val cache = OfflineCacheManager(context)
    private val gson = Gson()

    private val _employees = MutableStateFlow<List<EmployeeDto>>(emptyList())
    val employees: StateFlow<List<EmployeeDto>> = _employees.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    private val _nextNik = MutableStateFlow<String?>(null)
    val nextNik: StateFlow<String?> = _nextNik.asStateFlow()

    private var employeesLoaded = false

    fun fetchNextNik() {
        viewModelScope.launch {
            try {
                val token = securityManager.getToken() ?: return@launch
                val response = apiService.getNextNik("Bearer $token")
                if (response.isSuccessful) {
                    _nextNik.value = response.body()?.nik
                }
            } catch (e: Exception) {
                Log.e("AdminEmployeeVM", "Error fetching next NIK", e)
            }
        }
    }

    fun fetchEmployees(force: Boolean = false) {
        if (!force && employeesLoaded) {
            return
        }

        // Load from cache
        if (_employees.value.isEmpty()) {
            try {
                val cached = cache.getJson(OfflineCacheManager.KEY_ADMIN_EMPLOYEES)
                if (cached != null) {
                    val type = object : TypeToken<List<EmployeeDto>>() {}.type
                    val cachedList: List<EmployeeDto> = gson.fromJson(cached, type)
                    if (cachedList.isNotEmpty()) {
                        _employees.value = cachedList
                        employeesLoaded = true
                        if (!force) return // Cache ada, tidak perlu fetch API
                    }
                }
            } catch (e: Exception) {
                // Ignore cache parse errors
            }
        } else if (!force) {
            employeesLoaded = true
            return
        }

        // Fetch dari API hanya jika cache kosong atau force=true
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                val token = securityManager.getToken() ?: return@launch
                val response = apiService.getEmployees("Bearer $token")
                if (response.isSuccessful) {
                    val list = response.body()?.data ?: emptyList()
                    _employees.value = list
                    employeesLoaded = true
                    cache.saveJson(OfflineCacheManager.KEY_ADMIN_EMPLOYEES, gson.toJson(list))
                } else {
                    if (_employees.value.isEmpty()) {
                        _errorMessage.value = "Failed to fetch employees"
                    }
                }
            } catch (e: Exception) {
                Log.e("AdminEmployeeVM", "Error fetching employees", e)
                if (_employees.value.isEmpty()) {
                    _errorMessage.value = "An error occurred"
                }
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun createEmployee(nik: String, nama: String, email: String, jabatan: String, password: String, gajiPerhari: Int, hariKerja: String, jamMasuk: String, jamKeluar: String, masterLokasiId: Int? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val token = securityManager.getToken() ?: return@launch
                val request = CreateEmployeeRequest(nik, nama, email, jabatan, password, gajiPerhari, hariKerja, jamMasuk, jamKeluar, masterLokasiId)
                val response = apiService.createEmployee("Bearer $token", request)
                if (response.isSuccessful) {
                    _successMessage.value = response.body()?.message ?: "Karyawan berhasil ditambahkan"
                    fetchEmployees(true) // Force reload setelah create
                } else {
                    _errorMessage.value = parseError(response.errorBody()?.string(), "Gagal menambahkan karyawan")
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateEmployee(id: Int, nik: String, nama: String, email: String, jabatan: String, isActive: Boolean, password: String?, gajiPerhari: Int, hariKerja: String, jamMasuk: String, jamKeluar: String, masterLokasiId: Int? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val token = securityManager.getToken() ?: return@launch
                val reqPassword = if (password.isNullOrBlank()) null else password
                val request = UpdateEmployeeRequest(nik, nama, email, jabatan, reqPassword, isActive, gajiPerhari, hariKerja, jamMasuk, jamKeluar, masterLokasiId)
                val response = apiService.updateEmployee("Bearer $token", id, request)
                if (response.isSuccessful) {
                    _successMessage.value = response.body()?.message ?: "Karyawan berhasil diperbarui"
                    fetchEmployees(true) // Force reload setelah update
                } else {
                    _errorMessage.value = parseError(response.errorBody()?.string(), "Gagal memperbarui karyawan")
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deleteEmployee(id: Int) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val token = securityManager.getToken() ?: return@launch
                val response = apiService.deleteEmployee("Bearer $token", id)
                if (response.isSuccessful) {
                    _successMessage.value = response.body()?.message ?: "Karyawan berhasil dihapus"
                    fetchEmployees(true) // Force reload setelah delete
                } else {
                    _errorMessage.value = parseError(response.errorBody()?.string(), "Gagal menghapus karyawan")
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun importExcel(uri: Uri) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                val token = securityManager.getToken() ?: return@launch
                
                // Copy uri to temp file
                val tempFile = File(context.cacheDir, "import_temp.xlsx")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        input.copyTo(output)
                    }
                }
                
                val mediaType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet".toMediaTypeOrNull()
                val requestFile = tempFile.asRequestBody(mediaType)
                val body = MultipartBody.Part.createFormData("file", "import.xlsx", requestFile)
                
                val response = apiService.importEmployees("Bearer $token", body)
                if (response.isSuccessful) {
                    _successMessage.value = response.body()?.message ?: "Berhasil import"
                    fetchEmployees(true) // Force reload setelah import
                } else {
                    _errorMessage.value = parseError(response.errorBody()?.string(), "Gagal mengimpor data")
                }
                tempFile.delete()
            } catch (e: Exception) {
                _errorMessage.value = "Error: ${e.message}"
                Log.e("AdminEmployeeVM", "Import error", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun uploadFaceReference(employeeId: Int, base64Image: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val token = securityManager.getToken() ?: return@launch
                val request = id.amr.poncafood.data.api.UploadFaceRequest(base64Image)
                val response = apiService.uploadFaceReference("Bearer $token", employeeId, request)
                if (response.isSuccessful) {
                    _successMessage.value = response.body()?.message ?: "Foto master berhasil diupload"
                    fetchEmployees(true) // Force reload setelah upload face
                } else {
                    _errorMessage.value = parseError(response.errorBody()?.string(), "Gagal upload foto master")
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error: ${e.message}"
                Log.e("AdminEmployeeVM", "Upload face error", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun parseError(jsonStr: String?, defaultMsg: String): String {
        if (jsonStr.isNullOrBlank()) return defaultMsg
        return try {
            val obj = org.json.JSONObject(jsonStr)
            obj.optString("error", defaultMsg)
        } catch (e: Exception) {
            defaultMsg
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }

    class Factory(
        private val securityManager: SecurityManager,
        private val context: Context
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(AdminEmployeeViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return AdminEmployeeViewModel(securityManager, context) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
