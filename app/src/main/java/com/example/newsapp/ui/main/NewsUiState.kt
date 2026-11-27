package com.example.newsapp.ui.main

import com.example.newsapp.ui.entity.Article

// Trạng thái giao diện UI của màn hình trang chủ tin tức (MainActivity)
data class NewsUiState(
    val isLoading: Boolean = false, // Cờ hiển thị vòng xoay tải dữ liệu (ProgressBar)
    val topStory: Article? = null, // Bài viết nổi bật nhất được đặt ở banner trên cùng
    val articles: List<Article> = emptyList(), // Danh sách các bài viết còn lại
    val selectedCategory: String = "ALL", // Danh mục tin đang được chọn ("ALL", "TECH", "BUSINESS"...)
    val searchQuery: String = "", // Từ khóa tìm kiếm hiện tại của người dùng
    val isTopStoryBookmarked: Boolean = false, // Trạng thái bài nổi bật đã được đánh dấu lưu hay chưa
    val themeModeEvent: Int? = null, // Sự kiện đổi chủ đề Sáng/Tối (Dark/Light mode)
    val userMessage: String? = null // Thông báo dạng Toast hiển thị cho người dùng
) {
    // Thuộc tính tính toán: chỉ hiển thị banner Top Story khi người dùng không tìm kiếm
    val showTopStory: Boolean
        get() = searchQuery.isBlank()
}
