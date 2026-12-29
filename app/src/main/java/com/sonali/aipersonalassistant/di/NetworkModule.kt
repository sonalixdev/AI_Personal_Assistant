package com.sonali.aipersonalassistant.di

import android.util.Log
import com.sonali.aipersonalassistant.BuildConfig
import com.sonali.aipersonalassistant.data.remote.AssistantApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    // Hosted backend on Render. For a local server, use "http://localhost:8000/" with:
    // adb reverse tcp:8000 tcp:8000
    private const val BASE_URL = "https://ai-personal-assistant-iv8u.onrender.com/"

    // Filter Logcat by "API_CALL" to see every request and response (debug builds only).
    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        // AI replies from /chat can take longer than OkHttp's default 10 seconds.
        val builder = OkHttpClient.Builder()
            .readTimeout(90, TimeUnit.SECONDS)

        if (BuildConfig.DEBUG) {
            val logging = HttpLoggingInterceptor { line -> Log.d("API_CALL", line) }
            logging.level = HttpLoggingInterceptor.Level.BODY
            builder.addInterceptor(logging)
        }

        return builder.build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    @Provides
    @Singleton
    fun provideAssistantApi(retrofit: Retrofit): AssistantApi =
        retrofit.create(AssistantApi::class.java)
}
