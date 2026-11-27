package com.example.newsapp.data.repository

import com.example.newsapp.data.api.NewsApiService
import com.example.newsapp.data.api.RetrofitClient
import com.example.newsapp.data.api.model.ArticleDto
import com.example.newsapp.data.local.dao.ArticleDao
import com.example.newsapp.data.local.entity.ArticleEntity
import com.example.newsapp.ui.entity.Article
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class NewsRepositoryImpl(
    private val apiService: NewsApiService = RetrofitClient.apiService,
    private val articleDao: ArticleDao
) : NewsRepository {

    // Lấy tin tức tiêu điểm: ưu tiên gọi API NewsAPI, nếu lỗi hoặc mất mạng thì đọc cache từ Room DB
    override suspend fun getTopHeadlines(category: String?): Result<List<Article>> = withContext(Dispatchers.IO) {
        val targetCategory = category?.uppercase() ?: "ALL"
        // Ánh xạ mã danh mục nội bộ sang danh mục chuẩn của NewsAPI
        val apiCategory = when (targetCategory) {
            "TECH" -> "technology"
            "BUSINESS" -> "business"
            "SPORTS" -> "sports"
            "ENTERTAINMENT" -> "entertainment"
            "GENERAL" -> "general"
            else -> null
        }

        try {
            val response = apiService.getTopHeadlines(category = apiCategory)
            // Nếu gọi mạng thành công và NewsAPI trả về status "ok"
            if (response.isSuccessful && response.body()?.status == "ok") {
                val dtoList = response.body()?.articles ?: emptyList()
                // Chuyển danh sách DTO sang danh sách Entity để lưu vào database
                val entities = dtoList.mapIndexed { index, dto ->
                    dto.toEntity(
                        id = "${targetCategory}_${dto.url.hashCode()}_$index",
                        category = targetCategory
                    )
                }

                // Lưu các bài viết mới vào Room DB để làm cache offline
                if (entities.isNotEmpty()) {
                    articleDao.insertArticles(entities)
                }

                // Chuyển đổi sang Article model tầng UI và trả về Result.success
                val articles = entities.map { it.toArticle() }
                Result.success(articles)
            } else {
                // Nếu API trả về lỗi (ví dụ hết hạn quota), đọc dữ liệu lưu sẵn từ Room
                fetchCachedArticles(targetCategory)
            }
        } catch (e: Exception) {
            // Khi mất mạng hoặc xảy ra ngoại lệ kết nối, đọc dữ liệu lưu sẵn từ Room
            fetchCachedArticles(targetCategory)
        }
    }

    // Tìm kiếm tin tức theo từ khóa qua API, nếu mất mạng thì tìm kiếm trực tiếp trong Room DB
    override suspend fun searchNews(query: String): Result<List<Article>> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getEverything(query = query, language = "en")
            if (response.isSuccessful && response.body()?.status == "ok") {
                val dtoList = response.body()?.articles ?: emptyList()
                val entities = dtoList.mapIndexed { index, dto ->
                    dto.toEntity(
                        id = "SEARCH_${dto.url.hashCode()}_$index",
                        category = "SEARCH"
                    )
                }

                if (entities.isNotEmpty()) {
                    articleDao.insertArticles(entities)
                }

                Result.success(entities.map { it.toArticle() })
            } else {
                // Tìm kiếm offline trong Room DB
                val localResults = articleDao.searchArticles(query).map { it.toArticle() }
                Result.success(localResults)
            }
        } catch (e: Exception) {
            // Tìm kiếm offline trong Room DB khi không có mạng
            val localResults = articleDao.searchArticles(query).map { it.toArticle() }
            Result.success(localResults)
        }
    }

    // Cập nhật trạng thái đánh dấu lưu bài viết vào Room Database
    override suspend fun toggleBookmark(articleId: String, isBookmarked: Boolean) {
        withContext(Dispatchers.IO) {
            articleDao.updateSavedStatus(articleId, isBookmarked)
        }
    }

    // Lấy toàn bộ danh sách các bài viết đã được lưu từ Room Database
    override suspend fun getSavedArticles(): List<Article> = withContext(Dispatchers.IO) {
        articleDao.getSavedArticles().map { it.toArticle() }
    }

    // Hàm phụ trợ lấy các bài viết đã cache trong Room DB theo danh mục
    private suspend fun fetchCachedArticles(category: String): Result<List<Article>> {
        val cachedEntities = if (category == "ALL") {
            articleDao.getAllArticles()
        } else {
            articleDao.getArticlesByCategory(category)
        }

        return if (cachedEntities.isNotEmpty()) {
            Result.success(cachedEntities.map { it.toArticle() })
        } else {
            Result.failure(Exception("Không có kết nối mạng và chưa có dữ liệu lưu trữ trong RoomDB"))
        }
    }

    // Hàm mở rộng chuyển đổi từ ArticleDto sang ArticleEntity của Room DB
    private fun ArticleDto.toEntity(id: String, category: String): ArticleEntity {
        // Cắt lấy 10 ký tự đầu tiên của ngày xuất bản (YYYY-MM-DD)
        val formattedTime = if (!publishedAt.isNullOrEmpty()) {
            publishedAt.take(10)
        } else {
            ""
        }
        return ArticleEntity(
            id = id,
            title = title ?: "",
            source = source?.name ?: "",
            time = formattedTime,
            category = category,
            authorName = author ?: "",
            authorRole = "",
            body = content ?: description ?: "",
            isSaved = false,
            imageUrl = urlToImage,
            url = url,
            imageResId = null,
            fetchedAt = System.currentTimeMillis() // Lưu thời điểm tải dữ liệu
        )
    }
}
