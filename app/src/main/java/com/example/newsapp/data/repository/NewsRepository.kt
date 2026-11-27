package com.example.newsapp.data.repository

import com.example.newsapp.ui.entity.Article

// Giao diện Repository trừu tượng hóa nguồn cấp dữ liệu tin tức (API hoặc Local DB)
interface NewsRepository {
    // Lấy tin tức tiêu điểm theo danh mục
    suspend fun getTopHeadlines(category: String? = null): Result<List<Article>>
    // Tìm kiếm tin tức theo từ khóa
    suspend fun searchNews(query: String): Result<List<Article>>
    // Bật/tắt lưu đánh dấu (Bookmark) cho bài viết trong cơ sở dữ liệu
    suspend fun toggleBookmark(articleId: String, isBookmarked: Boolean)
    // Lấy danh sách toàn bộ các bài viết đã được lưu vào máy
    suspend fun getSavedArticles(): List<Article>
}
