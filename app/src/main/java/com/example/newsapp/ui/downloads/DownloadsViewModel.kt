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

// Trạng thái giao diện (UI State) đại diện cho toàn bộ màn hình Downloads
data class DownloadsUiState(
    val activeDownloads: List<ActiveDownloadItem> = emptyList(),       // Danh sách các tác vụ đang tải
    val completedDownloads: List<CompletedDownloadItem> = emptyList(), // Danh sách các bài viết đã tải xong
    val usedStorageGb: Double = 0.0,                                   // Dung lượng bộ nhớ đã dùng (GB)
    val totalStorageGb: Double = 32.0,                                 // Tổng dung lượng bộ nhớ thiết bị (GB)
    val areAllPaused: Boolean = false,                                 // Trạng thái tất cả tác vụ đang tạm dừng hay không
    val openArticleEvent: Article? = null,                             // Sự kiện một lần để mở màn hình đọc chi tiết bài viết
    val userMessage: String? = null                                    // Thông báo dạng Toast hiển thị cho người dùng
)

// ViewModel quản lý logic và trạng thái của màn hình Downloads
class DownloadsViewModel(
    application: Application
) : AndroidViewModel(application) {

    // Khởi tạo Repository với ArticleDao từ Room Database
    private val repository: DownloadsRepository = DownloadsRepositoryImpl(
        articleDao = AppDatabase.getInstance(application).articleDao()
    )

    // Luồng dữ liệu StateFlow quản lý trạng thái UI theo kiến trúc UDF
    private val _uiState = MutableStateFlow(DownloadsUiState())
    val uiState: StateFlow<DownloadsUiState> = _uiState.asStateFlow()

    init {
        // Tự động tải dữ liệu ngay khi ViewModel được khởi tạo
        loadDownloadsData()
    }

    // Nạp dữ liệu các tác vụ đang tải, đã tải xong và tính toán lại dung lượng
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

    // Xử lý khi người dùng nhấn vào một bài viết đã tải xong để xem chi tiết
    fun onCompletedItemClicked(itemId: String) {
        viewModelScope.launch {
            val article = repository.getArticleById(itemId)
            if (article != null) {
                // Kích hoạt sự kiện mở bài viết
                _uiState.update { it.copy(openArticleEvent = article) }
            } else {
                // Báo lỗi nếu không tìm thấy bài viết trong cơ sở dữ liệu
                val msg = getApplication<Application>().getString(R.string.downloads_msg_article_unavailable)
                _uiState.update { it.copy(userMessage = msg) }
            }
        }
    }

    // Reset sự kiện mở bài viết sau khi Activity đã xử lý xong để tránh kích hoạt lại khi xoay màn hình
    fun onOpenArticleEventHandled() {
        _uiState.update { it.copy(openArticleEvent = null) }
    }

    // Đảo ngược trạng thái Tạm dừng / Tiếp tục của một tác vụ đang tải cụ thể
    fun toggleItemPause(itemId: String) {
        _uiState.update { state ->
            val updated = state.activeDownloads.map {
                if (it.id == itemId) it.copy(isPaused = !it.isPaused) else it
            }
            state.copy(activeDownloads = updated)
        }
    }

    // Hủy bỏ một tác vụ đang tải và cập nhật lại dung lượng đã sử dụng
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

    // Xóa một bài viết đã tải khỏi cơ sở dữ liệu Room và cập nhật lại giao diện
    fun deleteCompleted(itemId: String) {
        viewModelScope.launch {
            repository.deleteCompletedDownload(itemId)
            loadDownloadsData()
            val msg = getApplication<Application>().getString(R.string.downloads_msg_deleted)
            _uiState.update { it.copy(userMessage = msg) }
        }
    }

    // Chuyển đổi trạng thái Tạm dừng tất cả hoặc Tiếp tục tất cả các tác vụ đang tải
    fun togglePauseAll() {
        _uiState.update { state ->
            val targetState = !state.areAllPaused
            val updated = state.activeDownloads.map { it.copy(isPaused = targetState) }
            state.copy(areAllPaused = targetState, activeDownloads = updated)
        }
    }

    // Xóa sạch toàn bộ lịch sử các bài viết đã tải về trong RoomDB
    fun clearHistory() {
        viewModelScope.launch {
            repository.clearAllCompletedDownloads()
            loadDownloadsData()
            val msg = getApplication<Application>().getString(R.string.downloads_msg_cleared)
            _uiState.update { it.copy(userMessage = msg) }
        }
    }

    // Xóa thông báo Toast sau khi đã hiển thị để tránh lặp lại
    fun clearUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }
}
