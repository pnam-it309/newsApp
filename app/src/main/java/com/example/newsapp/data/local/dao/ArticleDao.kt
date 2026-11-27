package com.example.newsapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.newsapp.data.local.entity.ArticleEntity

// Giao diện DAO (Data Access Object) định nghĩa các thao tác SQL với bảng articles trong Room
@Dao
interface ArticleDao {

    // Lấy danh sách bài viết theo danh mục, sắp xếp theo thời gian lưu mới nhất
    @Query("SELECT * FROM articles WHERE category = :category ORDER BY fetchedAt DESC")
    suspend fun getArticlesByCategory(category: String): List<ArticleEntity>

    // Lấy toàn bộ bài viết trong bảng
    @Query("SELECT * FROM articles ORDER BY fetchedAt DESC")
    suspend fun getAllArticles(): List<ArticleEntity>

    // Lấy danh sách các bài viết đã được người dùng đánh dấu lưu (isSaved = 1)
    @Query("SELECT * FROM articles WHERE isSaved = 1 ORDER BY fetchedAt DESC")
    suspend fun getSavedArticles(): List<ArticleEntity>

    // Tìm kiếm bài viết theo từ khóa trong tiêu đề, nội dung hoặc nguồn tin
    @Query("SELECT * FROM articles WHERE title LIKE '%' || :query || '%' OR body LIKE '%' || :query || '%' OR source LIKE '%' || :query || '%' ORDER BY fetchedAt DESC")
    suspend fun searchArticles(query: String): List<ArticleEntity>

    // Chèn danh sách bài viết vào database, nếu trùng ID (Primary Key) thì ghi đè (REPLACE)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArticles(articles: List<ArticleEntity>): List<Long>

    // Cập nhật trạng thái lưu (isSaved) của bài viết theo ID
    @Query("UPDATE articles SET isSaved = :isSaved WHERE id = :id")
    suspend fun updateSavedStatus(id: String, isSaved: Boolean): Int

    // Xóa các bài viết chưa được lưu để dọn dẹp bộ nhớ tạm
    @Query("DELETE FROM articles WHERE isSaved = 0")
    suspend fun clearUnsavedArticles(): Int
}
