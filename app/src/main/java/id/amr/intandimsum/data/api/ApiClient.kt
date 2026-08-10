package id.amr.intandimsum.data.api

import android.content.Context
import id.amr.intandimsum.data.local.SecurityManager
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {
    const val BASE_URL = "https://absensi.poncafood.com/"
    private var apiService: PoncaApiService? = null

    fun getClient(context: Context): PoncaApiService {
        if (apiService == null) {
            val securityManager = SecurityManager(context)
            val client = OkHttpClient.Builder()
                .connectTimeout(60, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .addHeader("x-device-id", securityManager.getDeviceId())
                        .build()
                    chain.proceed(request)
                }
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
}
