package com.example.newsapp.ui.downloads

import com.example.newsapp.data.local.dao.ArticleDao
import com.example.newsapp.ui.entity.Article
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Interface định nghĩa hợp đồng dữ liệu cho màn hình Downloads
interface DownloadsRepository {
    // Lấy danh sách các tác vụ đang tải
    suspend fun getActiveDownloads(): List<ActiveDownloadItem>

    // Lấy danh sách các bài viết đã tải xong từ Room Database
    suspend fun getCompletedDownloads(): List<CompletedDownloadItem>

    // Tìm kiếm bài viết theo ID để mở xem chi tiết
    suspend fun getArticleById(id: String): Article?

    // Xóa một bài viết đã tải khỏi danh sách đã lưu
    suspend fun deleteCompletedDownload(id: String)

    // Xóa toàn bộ lịch sử các bài viết đã tải
    suspend fun clearAllCompletedDownloads()

    // Tính toán dung lượng bộ nhớ đã sử dụng (đơn vị GB)
    fun calculateUsedStorageGb(
        activeList: List<ActiveDownloadItem>,
        completedList: List<CompletedDownloadItem>
    ): Double
}

// Lớp triển khai thực tế của DownloadsRepository, tương tác với ArticleDao
class DownloadsRepositoryImpl(
    private val articleDao: ArticleDao
) : DownloadsRepository {

    // Danh sách lưu trữ hàng đợi các bài viết đang tải trong bộ nhớ RAM
    private val activeDownloadQueue = mutableListOf<ActiveDownloadItem>()

    // Lấy danh sách đang tải chạy trên luồng IO (chống lag giao diện)
    override suspend fun getActiveDownloads(): List<ActiveDownloadItem> = withContext(Dispatchers.IO) {
        activeDownloadQueue.toList()
    }

    // Lấy danh sách bài đã lưu trong Room và chuyển đổi sang CompletedDownloadItem
    override suspend fun getCompletedDownloads(): List<CompletedDownloadItem> = withContext(Dispatchers.IO) {
        val savedArticles = articleDao.getSavedArticles()
        val dateFormat = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())

        savedArticles.map { entity ->
            // Kiểm tra định dạng dựa trên đuôi URL, mặc định là HTML hoặc PDF
            val format = if (!entity.url.isNullOrBlank() && entity.url.endsWith(".pdf", ignoreCase = true)) "PDF" else "HTML"

            // Ước lượng dung lượng bài viết từ độ dài văn bản (bytes -> MB) + 0.1 MB metadata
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

    // Tìm bài viết theo ID từ danh sách đã lưu hoặc toàn bộ danh sách để xem chi tiết
    override suspend fun getArticleById(id: String): Article? = withContext(Dispatchers.IO) {
        val entity = articleDao.getSavedArticles().firstOrNull { it.id == id }
            ?: articleDao.getAllArticles().firstOrNull { it.id == id }
        entity?.toArticle()
    }

    // Xóa bài viết đã tải bằng cách cập nhật cờ isSaved = false trong cơ sở dữ liệu
    override suspend fun deleteCompletedDownload(id: String) {
        withContext(Dispatchers.IO) {
            articleDao.updateSavedStatus(id, false)
        }
    }

    // Xóa toàn bộ lịch sử bài đã tải bằng cách đặt isSaved = false cho tất cả
    override suspend fun clearAllCompletedDownloads() {
        withContext(Dispatchers.IO) {
            val savedList = articleDao.getSavedArticles()
            savedList.forEach { entity ->
                articleDao.updateSavedStatus(entity.id, false)
            }
        }
    }

    // Tính tổng dung lượng (MB -> GB) của cả danh sách đang tải và đã tải xong
    override fun calculateUsedStorageGb(
        activeList: List<ActiveDownloadItem>,
        completedList: List<CompletedDownloadItem>
    ): Double {
        val totalMb = activeList.sumOf { it.currentSizeMb } + completedList.sumOf { it.sizeMb }
        val usedGb = totalMb / 1024.0
        return String.format(Locale.US, "%.1f", usedGb).toDouble()
    }
}
