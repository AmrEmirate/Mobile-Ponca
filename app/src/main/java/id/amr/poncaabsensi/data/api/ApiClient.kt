package id.amr.poncaabsensi.data.api

import android.content.Context
import android.util.Log
import id.amr.poncaabsensi.data.local.SecurityManager
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.lang.ref.WeakReference
import java.util.concurrent.TimeUnit

object ApiClient {
    const val BASE_URL = "https://absensi.poncafood.com/"
    private var apiService: PoncaApiService? = null
    @Suppress("StaticFieldLeak")
    private var currentContextRef: WeakReference<Context>? = null

    fun getClient(context: Context): PoncaApiService {
        val appContext = context.applicationContext
        if (apiService == null || currentContextRef?.get() !== appContext) {
            currentContextRef = WeakReference(appContext)
            val securityManager = SecurityManager(appContext)

            val client = OkHttpClient.Builder()
                .connectTimeout(60, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .addInterceptor(AuthInterceptor(securityManager))
                .addInterceptor(TokenRefreshInterceptor(securityManager))
                .build()

            val retrofit = Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()

            apiService = retrofit.create(PoncaApiService::class.java)
        }
        return apiService!!
    }

    /**
     * Interceptor yang otomatis menambahkan Authorization header dan x-device-id
     * ke setiap request (kecuali login endpoint).
     * Ini menghilangkan kebutuhan untuk pass token manual di setiap API call.
     */
    private class AuthInterceptor(private val securityManager: SecurityManager) : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val originalRequest = chain.request()
            val requestBuilder = originalRequest.newBuilder()
                .addHeader("x-device-id", securityManager.getDeviceId())

            // Jangan tambah auth header untuk login endpoint
            val url = originalRequest.url.encodedPath
            if (!url.endsWith("/api/auth/login")) {
                val token = securityManager.getToken()
                if (!token.isNullOrEmpty()) {
                    // Override Authorization header jika ada token valid
                    requestBuilder.header("Authorization", "Bearer $token")
                }
            }

            return chain.proceed(requestBuilder.build())
        }
    }

    /**
     * Interceptor yang menangani 401 Unauthorized secara transparan.
     * Saat server merespon 401, interceptor otomatis:
     * 1. Melakukan re-login menggunakan credentials tersimpan (email + password)
     * 2. Menyimpan token baru ke SecurityManager
     * 3. Retry request original dengan token baru
     * 4. Jika re-login gagal → biarkan 401 pass-through
     *
     * Ini menghilangkan kebutuhan untuk user login ulang secara manual.
     */
    private class TokenRefreshInterceptor(private val securityManager: SecurityManager) : Interceptor {
        companion object {
            private const val TAG = "TokenRefresh"
            // Lock untuk mencegah concurrent re-login
            private val refreshLock = Any()
            @Volatile
            private var isRefreshing = false
        }

        override fun intercept(chain: Interceptor.Chain): Response {
            val request = chain.request()
            val response = chain.proceed(request)

            // Skip untuk login endpoint sendiri (hindari infinite loop)
            val url = request.url.encodedPath
            if (url.endsWith("/api/auth/login")) {
                return response
            }

            // Jika bukan 401, return response langsung
            if (response.code != 401) {
                return response
            }

            Log.d(TAG, "Got 401 for ${request.url}, attempting auto re-login...")

            // Coba auto re-login
            val newToken = attemptReLogin()
            if (newToken == null) {
                Log.w(TAG, "Auto re-login failed, returning 401 to caller")
                return response
            }

            // Close response lama dan retry dengan token baru
            response.close()

            val newRequest = request.newBuilder()
                .header("Authorization", "Bearer $newToken")
                .build()

            Log.d(TAG, "Retrying request with new token...")
            return chain.proceed(newRequest)
        }

        /**
         * Melakukan auto re-login menggunakan credentials tersimpan.
         * Thread-safe: hanya satu thread yang bisa re-login pada satu waktu.
         */
        private fun attemptReLogin(): String? {
            synchronized(refreshLock) {
                // Double-check: mungkin thread lain sudah refresh
                if (isRefreshing) {
                    // Thread lain sedang refresh, tunggu dan ambil token terbaru
                    return securityManager.getToken()
                }

                isRefreshing = true
                try {
                    val email = securityManager.getEmail()
                    val password = securityManager.getPassword()

                    if (email.isNullOrEmpty() || password.isNullOrEmpty()) {
                        Log.w(TAG, "No saved credentials, cannot auto re-login")
                        return null
                    }

                    Log.d(TAG, "Attempting auto re-login with saved credentials...")

                    // Buat request login sinkron
                    val loginClient = OkHttpClient.Builder()
                        .connectTimeout(30, TimeUnit.SECONDS)
                        .readTimeout(30, TimeUnit.SECONDS)
                        .build()

                    val loginBody = """{"email":"${email.replace("\"", "\\\"")}","password":"${password.replace("\"", "\\\"")}"}"""
                        .toRequestBody("application/json; charset=utf-8".toMediaType())

                    val loginRequest = okhttp3.Request.Builder()
                        .url("${BASE_URL}api/auth/login")
                        .post(loginBody)
                        .addHeader("x-device-id", securityManager.getDeviceId())
                        .build()

                    val loginResponse = loginClient.newCall(loginRequest).execute()

                    if (loginResponse.isSuccessful) {
                        val bodyStr = loginResponse.body?.string()
                        if (bodyStr != null) {
                            try {
                                val jsonObj = org.json.JSONObject(bodyStr)
                                val newToken = jsonObj.getString("token")
                                val userObj = jsonObj.optJSONObject("user")
                                val role = userObj?.optString("role") ?: securityManager.getRole()

                                // Simpan token & role baru
                                securityManager.saveToken(newToken)
                                if (!role.isNullOrEmpty()) {
                                    securityManager.saveRole(role)
                                }

                                Log.d(TAG, "Auto re-login successful! New token saved.")
                                return newToken
                            } catch (e: Exception) {
                                Log.e(TAG, "Failed to parse login response", e)
                            }
                        }
                    } else {
                        Log.w(TAG, "Auto re-login failed with HTTP ${loginResponse.code}")
                    }

                    return null
                } finally {
                    isRefreshing = false
                }
            }
        }
    }
}

