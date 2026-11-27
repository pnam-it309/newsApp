package com.example.newsapp.ui.downloads

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.newsapp.R
import com.example.newsapp.data.local.AppDatabase
import com.example.newsapp.ui.entity.Article
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Trạng thái giao diện UI của màn hình Downloads
data class DownloadsUiState(
    val activeDownloads: List<ActiveDownloadItem> = emptyList(), // Danh sách các bài đang tải
    val completedDownloads: List<CompletedDownloadItem> = emptyList(), // Danh sách các bài đã hoàn tất
    val usedStorageGb: Double = 0.0, // Dung lượng bộ nhớ đã dùng (GB)
    val totalStorageGb: Double = 32.0, // Tổng dung lượng bộ nhớ thiết bị (GB)
    val areAllPaused: Boolean = false, // Trạng thái toàn bộ tác vụ đang tạm dừng hay không
    val openArticleEvent: Article? = null, // Sự kiện mở bài viết (chỉ kích hoạt 1 lần)
    val userMessage: String? = null // Thông báo hiển thị Toast cho người dùng
)

class DownloadsViewModel(
    application: Application
) : AndroidViewModel(application) {

    // Khởi tạo repository thao tác dữ liệu với ArticleDao từ Room Database
    private val repository: DownloadsRepository = DownloadsRepositoryImpl(
        articleDao = AppDatabase.getInstance(application).articleDao()
    )

    // Luồng dữ liệu trạng thái nội bộ có thể cập nhật
    private val _uiState = MutableStateFlow(DownloadsUiState())
    // Luồng dữ liệu trạng thái chỉ đọc công khai cho Activity quan sát
    val uiState: StateFlow<DownloadsUiState> = _uiState.asStateFlow()

    init {
        // Tự động tải dữ liệu ngay khi ViewModel được khởi tạo
        loadDownloadsData()
    }

    // Tải danh sách bài đang tải, đã tải và tính toán lại dung lượng lưu trữ
    fun loadDownloadsData() {
        viewModelScope.launch {
            val activeItems = repository.getActiveDownloads()
            val completedItems = repository.getCompletedDownloads()
            val usedGb = repository.calculateUsedStorageGb(activeItems, completedItems)

            _uiState.update {
                it.copy(
                    activeDownloads = activeItems,
                    completedDownloads = completedItems,
                    usedStorageGb = usedGb
                )
            }
        }
    }

    // Khi người dùng click vào một bài đã tải: tìm bài viết và kích hoạt sự kiện mở chi tiết
    fun onCompletedItemClicked(itemId: String) {
        viewModelScope.launch {
            val article = repository.getArticleById(itemId)
            if (article != null) {
                _uiState.update { it.copy(openArticleEvent = article) }
            } else {
                val msg = getApplication<Application>().getString(R.string.downloads_msg_article_unavailable)
                _uiState.update { it.copy(userMessage = msg) }
            }
        }
    }

    // Đặt lại sự kiện mở bài viết về null sau khi Activity đã xử lý mở màn hình
    fun onOpenArticleEventHandled() {
        _uiState.update { it.copy(openArticleEvent = null) }
    }

    // Đảo trạng thái tạm dừng (Pause / Resume) của một bài đang tải cụ thể
    fun toggleItemPause(itemId: String) {
        _uiState.update { state ->
            val updated = state.activeDownloads.map {
                if (it.id == itemId) it.copy(isPaused = !it.isPaused) else it
            }
            state.copy(activeDownloads = updated)
        }
    }

    // Hủy một bài đang tải: loại bỏ khỏi danh sách, tính lại dung lượng và thông báo Toast
    fun cancelDownload(itemId: String) {
        val msg = getApplication<Application>().getString(R.string.downloads_msg_cancelled)
        _uiState.update { state ->
            val updated = state.activeDownloads.filterNot { it.id == itemId }
            val usedGb = repository.calculateUsedStorageGb(updated, state.completedDownloads)
            state.copy(
                activeDownloads = updated,
                usedStorageGb = usedGb,
                userMessage = msg
            )
        }
    }

    // Xóa một bài đã tải xong: cập nhật DB, tải lại danh sách và thông báo Toast
    fun deleteCompleted(itemId: String) {
        viewModelScope.launch {
            repository.deleteCompletedDownload(itemId)
            loadDownloadsData()
            val msg = getApplication<Application>().getString(R.string.downloads_msg_deleted)
            _uiState.update { it.copy(userMessage = msg) }
        }
    }

    // Tạm dừng hoặc tiếp tục tất cả các bài đang tải cùng lúc
    fun togglePauseAll() {
        _uiState.update { state ->
            val targetState = !state.areAllPaused
            val updated = state.activeDownloads.map { it.copy(isPaused = targetState) }
            state.copy(areAllPaused = targetState, activeDownloads = updated)
        }
    }

    // Xóa toàn bộ lịch sử tải trong DB, làm mới dữ liệu và hiển thị Toast thông báo
    fun clearHistory() {
        viewModelScope.launch {
            repository.clearAllCompletedDownloads()
            loadDownloadsData()
            val msg = getApplication<Application>().getString(R.string.downloads_msg_cleared)
            _uiState.update { it.copy(userMessage = msg) }
        }
    }

    // Xóa thông báo người dùng sau khi Toast đã được hiển thị trên UI
    fun clearUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }
}
