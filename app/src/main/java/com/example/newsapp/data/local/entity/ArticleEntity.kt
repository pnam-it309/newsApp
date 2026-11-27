package com.example.newsapp.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.newsapp.ui.entity.Article

// Thực thể Room đại diện cho bảng "articles" trong cơ sở dữ liệu SQLite cục bộ
@Entity(tableName = "articles")
data class ArticleEntity(
    @PrimaryKey
    val id: String, // Khóa chính duy nhất định danh bài viết
    val title: String, // Tiêu đề bài viết
    val source: String, // Nguồn xuất bản tin tức
    val time: String, // Chuỗi ngày giờ xuất bản
    val category: String, // Danh mục tin tức (TECH, SPORTS...)
    val authorName: String = "Unknown Author", // Tên tác giả bài viết
    val authorRole: String = "Reporter", // Chức vụ của tác giả
    val body: String = "", // Nội dung chi tiết của bài viết
    val isSaved: Boolean = false, // Trạng thái đã được người dùng lưu hay chưa
    val imageUrl: String? = null, // Link ảnh trực tuyến
    val url: String? = null, // Link bài báo gốc
    val imageResId: Int? = null, // ID ảnh drawable nội bộ
    val fetchedAt: Long = System.currentTimeMillis() // Thời điểm nạp bài viết (dùng để sắp xếp)
) {
    // Chuyển đổi từ ArticleEntity của database sang Article model dùng cho giao diện
    fun toArticle(): Article = Article(
        id = id,
        title = title,
        source = source,
        time = time,
        category = category,
        authorName = authorName,
        authorRole = authorRole,
        body = body,
        isSaved = isSaved,
        imageUrl = imageUrl,
        url = url,
        imageResId = imageResId
    )
}
