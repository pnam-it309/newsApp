package com.example.newsapp.data.api.model

import com.google.gson.annotations.SerializedName

// DTO (Data Transfer Object) ánh xạ JSON phản hồi từ API NewsAPI
data class NewsResponseDto(
    @SerializedName("status") val status: String?, // Trạng thái trả về: "ok" hoặc "error"
    @SerializedName("totalResults") val totalResults: Int?, // Tổng số bài viết tìm thấy
    @SerializedName("articles") val articles: List<ArticleDto>? // Danh sách các bài viết
)

// DTO ánh xạ thông tin chi tiết một bài viết từ JSON
data class ArticleDto(
    @SerializedName("source") val source: SourceDto?, // Thông tin nguồn tin tức (ID, Tên)
    @SerializedName("author") val author: String?, // Tác giả bài viết
    @SerializedName("title") val title: String?, // Tiêu đề bài viết
    @SerializedName("description") val description: String?, // Mô tả ngắn bài viết
    @SerializedName("url") val url: String?, // Liên kết web gốc của bài viết
    @SerializedName("urlToImage") val urlToImage: String?, // Đường dẫn ảnh đại diện bài viết
    @SerializedName("publishedAt") val publishedAt: String?, // Thời điểm xuất bản (ISO 8601)
    @SerializedName("content") val content: String? // Nội dung bài viết
)

// DTO ánh xạ thông tin nguồn tin
data class SourceDto(
    @SerializedName("id") val id: String?, // ID nguồn tin (nếu có)
    @SerializedName("name") val name: String? // Tên hiển thị của nguồn tin
)
