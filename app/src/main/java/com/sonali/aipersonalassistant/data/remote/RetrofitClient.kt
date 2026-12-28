package com.sonali.aipersonalassistant.data.remote

import android.util.Log
import com.sonali.aipersonalassistant.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    // Local development server in /backend, reached over USB with:
    // adb reverse tcp:8000 tcp:8000
    // Replace with a hosted HTTPS URL before release.
    private const val BASE_URL = "http://localhost:8000/"

    // Filter Logcat by "API_CALL" to see every request and response (debug builds only).
    private val httpClient: OkHttpClient by lazy {
        // AI replies from /chat can take longer than OkHttp's default 10 seconds.
        val builder = OkHttpClient.Builder()
            .readTimeout(60, TimeUnit.SECONDS)

        if (BuildConfig.DEBUG) {
            val logging = HttpLoggingInterceptor { line -> Log.d("API_CALL", line) }
            logging.level = HttpLoggingInterceptor.Level.BODY
            builder.addInterceptor(logging)
        }

        builder.build()
    }

    val api: AssistantApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AssistantApi::class.java)
    }
}
