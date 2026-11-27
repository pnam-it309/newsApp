package com.example.newsapp.ui.downloads

import com.example.newsapp.data.local.dao.ArticleDao
import com.example.newsapp.ui.entity.Article
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

interface DownloadsRepository {
    // Lấy danh sách các mục đang tải
    suspend fun getActiveDownloads(): List<ActiveDownloadItem>
    // Lấy danh sách các mục đã tải xong từ Room Database
    suspend fun getCompletedDownloads(): List<CompletedDownloadItem>
    // Lấy chi tiết bài viết theo ID để đọc offline
    suspend fun getArticleById(id: String): Article?
    // Xóa một mục đã tải bằng cách cập nhật isSaved = false
    suspend fun deleteCompletedDownload(id: String)
    // Xóa toàn bộ lịch sử các mục đã tải
    suspend fun clearAllCompletedDownloads()
    // Tính tổng dung lượng (GB) đã chiếm dụng của các mục tải
    fun calculateUsedStorageGb(
        activeList: List<ActiveDownloadItem>,
        completedList: List<CompletedDownloadItem>
    ): Double
}

class DownloadsRepositoryImpl(
    private val articleDao: ArticleDao
) : DownloadsRepository {

    // Hàng đợi lưu trữ danh sách tải đang chạy trong bộ nhớ RAM
    private val activeDownloadQueue = mutableListOf<ActiveDownloadItem>()

    // Lấy danh sách bài đang tải trên luồng IO, trả về bản sao danh sách
    override suspend fun getActiveDownloads(): List<ActiveDownloadItem> = withContext(Dispatchers.IO) {
        activeDownloadQueue.toList()
    }

    // Lấy danh sách các bài đã lưu từ database Room và chuyển thành CompletedDownloadItem
    override suspend fun getCompletedDownloads(): List<CompletedDownloadItem> = withContext(Dispatchers.IO) {
        val savedArticles = articleDao.getSavedArticles()
        val dateFormat = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())

        savedArticles.map { entity ->
            // Phân loại định dạng file: nếu URL có đuôi .pdf thì là PDF, còn lại HTML
            val format = if (!entity.url.isNullOrBlank() && entity.url.endsWith(".pdf", ignoreCase = true)) "PDF" else "HTML"
            // Tính toán kích thước file xấp xỉ từ độ dài nội dung bài viết
            val bodySizeMb = (entity.body.length / (1024.0 * 1024.0)) + 0.1
            val formattedSize = String.format(Locale.US, "%.1f", bodySizeMb).toDouble()

            CompletedDownloadItem(
                id = entity.id,
                title = entity.title,
                format = format,
                sizeMb = formattedSize,
                completedTime = dateFormat.format(Date(entity.fetchedAt))
            )
        }
    }

    // Truy vấn chi tiết bài viết theo ID từ danh sách đã lưu hoặc toàn bộ danh sách
    override suspend fun getArticleById(id: String): Article? = withContext(Dispatchers.IO) {
        val entity = articleDao.getSavedArticles().firstOrNull { it.id == id }
            ?: articleDao.getAllArticles().firstOrNull { it.id == id }
        entity?.toArticle()
    }

    // Cập nhật trạng thái isSaved = false trong DB khi người dùng xoá bài khỏi danh sách đã tải
    override suspend fun deleteCompletedDownload(id: String): Unit = withContext(Dispatchers.IO) {
        articleDao.updateSavedStatus(id, false)
        Unit
    }

    // Cập nhật trạng thái isSaved = false cho tất cả bài đã lưu trong DB
    override suspend fun clearAllCompletedDownloads(): Unit = withContext(Dispatchers.IO) {
        val savedList = articleDao.getSavedArticles()
        savedList.forEach { entity ->
            articleDao.updateSavedStatus(entity.id, false)
        }
    }

    // Cộng tổng MB của danh sách đang tải và đã tải, đổi sang GB và làm tròn 1 số thập phân
    override fun calculateUsedStorageGb(
        activeList: List<ActiveDownloadItem>,
        completedList: List<CompletedDownloadItem>
    ): Double {
        val totalMb = activeList.sumOf { it.currentSizeMb } + completedList.sumOf { it.sizeMb }
        val usedGb = totalMb / 1024.0
        return String.format(Locale.US, "%.1f", usedGb).toDouble()
    }
}
