package id.amr.poncafood.ui.admin

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.amr.poncafood.data.api.CreateEmployeeRequest
import id.amr.poncafood.data.api.EmployeeDto
import id.amr.poncafood.data.api.FaceRequestDto
import id.amr.poncafood.data.api.PoncaApiService
import id.amr.poncafood.data.api.ApiClient
import id.amr.poncafood.data.api.UpdateEmployeeRequest
import id.amr.poncafood.data.local.SecurityManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.MultipartBody
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.asRequestBody

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.File
import java.io.FileOutputStream

class AdminEmployeeViewModel(
    private val securityManager: SecurityManager,
    private val context: Context
) : ViewModel() {

    private val apiService = ApiClient.getClient(context)

    private val _employees = MutableStateFlow<List<EmployeeDto>>(emptyList())
    val employees: StateFlow<List<EmployeeDto>> = _employees.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    private val _faceRequests = MutableStateFlow<List<FaceRequestDto>>(emptyList())
    val faceRequests: StateFlow<List<FaceRequestDto>> = _faceRequests.asStateFlow()

    fun fetchEmployees() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                val token = securityManager.getToken() ?: return@launch
                val response = apiService.getEmployees("Bearer $token")
                if (response.isSuccessful) {
                    _employees.value = response.body()?.data ?: emptyList()
                } else {
                    _errorMessage.value = "Failed to fetch employees"
                }
            } catch (e: Exception) {
                Log.e("AdminEmployeeVM", "Error fetching employees", e)
                _errorMessage.value = "An error occurred"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun fetchFaceRequests() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                val token = securityManager.getToken() ?: return@launch
                val response = apiService.getFaceRequests("Bearer $token")
                if (response.isSuccessful) {
                    _faceRequests.value = response.body()?.data ?: emptyList()
                } else {
                    _errorMessage.value = "Failed to fetch face requests"
                }
            } catch (e: Exception) {
                Log.e("AdminEmployeeVM", "Error fetching face requests", e)
                _errorMessage.value = "An error occurred"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun approveFaceRequest(id: Int) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val token = securityManager.getToken() ?: return@launch
                val response = apiService.approveFaceRequest("Bearer $token", id)
                if (response.isSuccessful) {
                    _successMessage.value = "Permintaan berhasil disetujui"
                    fetchFaceRequests()
                } else {
                    _errorMessage.value = "Gagal menyetujui permintaan"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "An error occurred"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun createEmployee(nik: String, nama: String, email: String, jabatan: String, gajiPerhari: Int, hariKerja: String, jamMasuk: String, jamKeluar: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val token = securityManager.getToken() ?: return@launch
                val request = CreateEmployeeRequest(nik, nama, email, jabatan, "123456", gajiPerhari, hariKerja, jamMasuk, jamKeluar)
                val response = apiService.createEmployee("Bearer $token", request)
                if (response.isSuccessful) {
                    _successMessage.value = response.body()?.message ?: "Karyawan berhasil ditambahkan"
                    fetchEmployees()
                } else {
                    _errorMessage.value = "Failed to create employee"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateEmployee(id: Int, nik: String, nama: String, email: String, jabatan: String, isActive: Boolean, password: String?, gajiPerhari: Int, hariKerja: String, jamMasuk: String, jamKeluar: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val token = securityManager.getToken() ?: return@launch
                val reqPassword = if (password.isNullOrBlank()) null else password
                val request = UpdateEmployeeRequest(nik, nama, email, jabatan, reqPassword, isActive, gajiPerhari, hariKerja, jamMasuk, jamKeluar)
                val response = apiService.updateEmployee("Bearer $token", id, request)
                if (response.isSuccessful) {
                    _successMessage.value = response.body()?.message ?: "Karyawan berhasil diperbarui"
                    fetchEmployees()
                } else {
                    _errorMessage.value = "Failed to update employee"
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
                    fetchEmployees()
                } else {
                    _errorMessage.value = "Failed to delete employee"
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
                    fetchEmployees()
                } else {
                    _errorMessage.value = "Gagal mengimpor data"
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
                    fetchEmployees()
                } else {
                    _errorMessage.value = "Gagal upload foto master"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error: ${e.message}"
                Log.e("AdminEmployeeVM", "Upload face error", e)
            } finally {
                _isLoading.value = false
            }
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
