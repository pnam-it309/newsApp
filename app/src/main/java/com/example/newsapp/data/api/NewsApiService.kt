package com.example.newsapp.data.api

import com.example.newsapp.data.api.model.NewsResponseDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

// Giao diện Retrofit định nghĩa các endpoint gọi API tin tức từ NewsAPI
interface NewsApiService {

    // Gọi endpoint lấy các tin tức nóng hàng đầu theo quốc gia hoặc danh mục
    @GET("top-headlines")
    suspend fun getTopHeadlines(
        @Query("country") country: String = "us", // Quốc gia mặc định là Mỹ (us)
        @Query("category") category: String? = null, // Danh mục tin tức (business, tech...)
        @Query("q") query: String? = null // Từ khóa lọc tiêu đề (nếu có)
    ): Response<NewsResponseDto>

    // Gọi endpoint tìm kiếm toàn bộ các bài viết theo từ khóa
    @GET("everything")
    suspend fun getEverything(
        @Query("q") query: String, // Từ khóa tìm kiếm bắt buộc
        @Query("language") language: String? = "en" // Ngôn ngữ mặc định là tiếng Anh (en)
    ): Response<NewsResponseDto>

    companion object {
        // Địa chỉ URL cơ sở của NewsAPI v2
        const val BASE_URL = "https://newsapi.org/v2/"
    }
}
