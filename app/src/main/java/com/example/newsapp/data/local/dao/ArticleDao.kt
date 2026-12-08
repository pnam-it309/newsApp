package com.example.newsapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.newsapp.data.local.entity.ArticleEntity

// Danh sách cột tường minh dùng chung cho các câu SELECT để tránh SELECT *
private const val ARTICLE_COLUMNS =
    "id, title, source, time, category, authorName, authorRole, body, isSaved, imageUrl, url, imageResId, fetchedAt"

@Dao
interface ArticleDao {

    // Lấy danh sách bài viết theo danh mục, sắp xếp mới nhất trước
    @Query("SELECT $ARTICLE_COLUMNS FROM articles WHERE category = :category ORDER BY fetchedAt DESC")
    suspend fun getArticlesByCategory(category: String): List<ArticleEntity>

    // Lấy toàn bộ bài viết trong bộ nhớ đệm, sắp xếp mới nhất trước
    @Query("SELECT $ARTICLE_COLUMNS FROM articles ORDER BY fetchedAt DESC")
    suspend fun getAllArticles(): List<ArticleEntity>

    // Lấy danh sách bài viết đã lưu
    @Query("SELECT $ARTICLE_COLUMNS FROM articles WHERE isSaved = 1 ORDER BY fetchedAt DESC")
    suspend fun getSavedArticles(): List<ArticleEntity>

    // Tìm kiếm bài viết theo tiêu đề, nội dung hoặc nguồn
    @Query("SELECT $ARTICLE_COLUMNS FROM articles WHERE title LIKE '%' || :query || '%' OR body LIKE '%' || :query || '%' OR source LIKE '%' || :query || '%' ORDER BY fetchedAt DESC")
    suspend fun searchArticles(query: String): List<ArticleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArticles(articles: List<ArticleEntity>): List<Long>

    @Query("UPDATE articles SET isSaved = :isSaved WHERE id = :id")
    suspend fun updateSavedStatus(id: String, isSaved: Boolean): Int

    @Query("DELETE FROM articles WHERE isSaved = 0")
    suspend fun clearUnsavedArticles(): Int
}
