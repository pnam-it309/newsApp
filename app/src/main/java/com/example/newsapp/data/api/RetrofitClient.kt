package com.example.newsapp.data.api

import com.example.newsapp.BuildConfig
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

// Singleton khởi tạo và cung cấp Retrofit client dùng chung cho toàn bộ app
object RetrofitClient {

    // Interceptor tự động thêm query parameter apiKey vào mọi request gửi đi
    private val apiKeyInterceptor = Interceptor { chain ->
        val originalRequest = chain.request()
        val originalUrl = originalRequest.url

        // Thêm tham số apiKey lấy từ BuildConfig
        val newUrl = originalUrl.newBuilder()
            .addQueryParameter("apiKey", BuildConfig.NEWS_API_KEY)
            .build()

        val newRequest = originalRequest.newBuilder()
            .url(newUrl)
            .build()

        chain.proceed(newRequest)
    }

    // Interceptor ghi log toàn bộ nội dung request/response HTTP (Body) hỗ trợ debug
    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    // Cấu hình OkHttpClient với các interceptor và thời gian chờ (timeout) 15 giây
    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(apiKeyInterceptor)
        .addInterceptor(loggingInterceptor)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    // Khởi tạo lười (lazy) đối tượng NewsApiService
    val apiService: NewsApiService by lazy {
        Retrofit.Builder()
            .baseUrl(NewsApiService.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create()) // Chuyển đổi JSON sang DTO qua Gson
            .build()
            .create(NewsApiService::class.java)
    }
}
