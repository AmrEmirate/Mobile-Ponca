package id.amr.poncafood.data.api

import android.content.Context
import id.amr.poncafood.data.local.SecurityManager
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {
    const val BASE_URL = "https://ponca-api.vimtk.cloud/"
    private var retrofit: Retrofit? = null

    fun getClient(context: Context): PoncaApiService {
        if (retrofit == null) {
            val securityManager = SecurityManager(context)
            val client = OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .addHeader("x-device-id", securityManager.getDeviceId())
                        .build()
                    chain.proceed(request)
                }
                .build()
            
            retrofit = Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
        }
        return retrofit!!.create(PoncaApiService::class.java)
    }
}
