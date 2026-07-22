package id.amr.poncafood.ui.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.amr.poncafood.data.api.LoginRequest
import id.amr.poncafood.data.api.PoncaApiService
import id.amr.poncafood.data.api.ApiClient
import id.amr.poncafood.data.api.RegisterFaceRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val api = ApiClient.getClient(application)
    private val _loginState = MutableStateFlow<LoginState>(LoginState.Idle)
    val loginState: StateFlow<LoginState> = _loginState

    private val _targetFaceRegistrationState = MutableStateFlow<LoginState>(LoginState.Idle)
    val targetFaceRegistrationState: StateFlow<LoginState> = _targetFaceRegistrationState

    fun login(email: String, pin: String) {
        viewModelScope.launch {
            _loginState.value = LoginState.Loading
            try {
                // Dalam arsitektur asli, PIN diverifikasi lokal, namun di sini kita demokan
                // login menggunakan API (email & password)
                val response = api.login(LoginRequest(email, pin))
                if (response.isSuccessful && response.body() != null) {
                    val loginRes = response.body()!!
                    if ((loginRes.user.role == "KARYAWAN" || loginRes.user.role == "ADMIN") && loginRes.user.fotoReferensi == null) {
                        _loginState.value = LoginState.RequireFaceRegistration(loginRes.token, loginRes.user.role)
                    } else {
                        _loginState.value = LoginState.Success(loginRes.token, loginRes.user.role)
                    }
                } else {
                    _loginState.value = LoginState.Error("Login gagal: Kredensial tidak valid")
                }
            } catch (e: Exception) {
                _loginState.value = LoginState.Error(e.message ?: "Terjadi kesalahan jaringan")
            }
        }
    }

    fun registerFace(token: String, base64Photo: String) {
        viewModelScope.launch {
            _loginState.value = LoginState.Loading
            try {
                val response = api.registerFace("Bearer $token", RegisterFaceRequest(base64Photo))
                if (response.isSuccessful) {
                    _loginState.value = LoginState.Success(token, "KARYAWAN") // Default fallback if needed
                } else {
                    val errorMsg = try {
                        val jsonObj = org.json.JSONObject(response.errorBody()?.string() ?: "")
                        jsonObj.getString("error")
                    } catch (e: Exception) {
                        "Gagal menyimpan wajah: Error ${response.code()}"
                    }
                    _loginState.value = LoginState.Error(errorMsg)
                }
            } catch (e: Exception) {
                _loginState.value = LoginState.Error(e.message ?: "Terjadi kesalahan jaringan")
            }
        }
    }

    fun registerFaceForTarget(token: String, base64Photo: String, targetUserId: Int) {
        viewModelScope.launch {
            _targetFaceRegistrationState.value = LoginState.Loading
            try {
                val response = api.registerFace("Bearer $token", RegisterFaceRequest(base64Photo, targetUserId))
                if (response.isSuccessful) {
                    _targetFaceRegistrationState.value = LoginState.Success(token, "SCANNER")
                } else {
                    val errorMsg = try {
                        val jsonObj = org.json.JSONObject(response.errorBody()?.string() ?: "")
                        jsonObj.getString("error")
                    } catch (e: Exception) {
                        "Gagal menyimpan wajah: Error ${response.code()}"
                    }
                    _targetFaceRegistrationState.value = LoginState.Error(errorMsg)
                }
            } catch (e: Exception) {
                _targetFaceRegistrationState.value = LoginState.Error(e.message ?: "Terjadi kesalahan jaringan")
            }
        }
    }
}

sealed class LoginState {
    object Idle : LoginState()
    object Loading : LoginState()
    data class RequireFaceRegistration(val token: String, val role: String) : LoginState()
    data class Success(val token: String, val role: String) : LoginState()
    data class Error(val message: String) : LoginState()
}
