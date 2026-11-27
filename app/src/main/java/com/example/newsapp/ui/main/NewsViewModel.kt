package com.example.newsapp.ui.main

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.newsapp.R
import com.example.newsapp.data.local.AppDatabase
import com.example.newsapp.data.repository.NewsRepository
import com.example.newsapp.data.repository.NewsRepositoryImpl
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class NewsViewModel(
    application: Application
) : AndroidViewModel(application) {

    // Khởi tạo repository lấy dữ liệu từ Room và API
    private val repository: NewsRepository = NewsRepositoryImpl(
        articleDao = AppDatabase.getInstance(application).articleDao()
    )

    // StateFlow nội bộ quản lý trạng thái UI
    private val _uiState = MutableStateFlow(NewsUiState())
    // StateFlow công khai cho MainActivity lắng nghe
    val uiState: StateFlow<NewsUiState> = _uiState.asStateFlow()

    // Biến lưu Coroutine Job tìm kiếm để xử lý debounce
    private var searchJob: Job? = null

    init {
        // Tự động tải tin tức khi ViewModel được tạo
        loadNews()
    }

    // Tải danh sách tin tức theo danh mục chỉ định
    fun loadNews(categoryKey: String? = _uiState.value.selectedCategory) {
        val selectedCat = categoryKey ?: "ALL"
        // Đặt trạng thái đang tải dữ liệu và cập nhật danh mục đã chọn
        _uiState.update { it.copy(isLoading = true, selectedCategory = selectedCat, userMessage = null) }

        viewModelScope.launch {
            val result = repository.getTopHeadlines(category = selectedCat)

            result.onSuccess { fetchedArticles ->
                if (fetchedArticles.isNotEmpty()) {
                    // Tách bài đầu tiên làm Top Story nổi bật, phần còn lại đưa vào danh sách cuộn
                    val topStory = fetchedArticles.first()
                    val newsList = fetchedArticles.drop(1)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            topStory = topStory,
                            articles = newsList,
                            userMessage = null
                        )
                    }
                } else {
                    // Nếu không có bài nào trả về
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            topStory = null,
                            articles = emptyList(),
                            userMessage = getApplication<Application>().getString(R.string.news_msg_no_articles_room)
                        )
                    }
                }
            }.onFailure { error ->
                // Khi tải tin tức thất bại: tắt loading và báo lỗi qua Toast
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        topStory = null,
                        articles = emptyList(),
                        userMessage = error.message ?: getApplication<Application>().getString(R.string.news_msg_load_error)
                    )
                }
            }
        }
    }

    // Xử lý khi người dùng chọn tab danh mục mới
    fun onCategorySelected(categoryKey: String) {
        // Nếu chọn lại chính danh mục hiện tại và đang không tìm kiếm thì bỏ qua
        if (_uiState.value.selectedCategory == categoryKey && _uiState.value.searchQuery.isEmpty()) return
        searchJob?.cancel() // Hủy job tìm kiếm đang chạy dở nếu có
        _uiState.update { it.copy(searchQuery = "") } // Xóa từ khóa tìm kiếm
        loadNews(categoryKey = categoryKey) // Nạp tin theo danh mục mới
    }

    // Xử lý khi từ khóa tìm kiếm trong ô SearchView thay đổi
    fun onSearchQueryChanged(query: String?) {
        searchJob?.cancel() // Hủy bỏ lượt tìm kiếm trước đó
        val trimmed = query?.trim().orEmpty()
        // Nếu ô tìm kiếm rỗng: trở về chế độ hiển thị tin tức theo danh mục thông thường
        if (trimmed.isEmpty()) {
            _uiState.update { it.copy(searchQuery = "", isLoading = false) }
            loadNews(_uiState.value.selectedCategory)
            return
        }

        // Đặt trạng thái đang tìm kiếm
        _uiState.update { it.copy(searchQuery = trimmed, isLoading = true) }
        searchJob = viewModelScope.launch {
            delay(300) // Debounce 300ms: đợi người dùng gõ xong mới gửi truy vấn
            val result = repository.searchNews(query = trimmed)
            result.onSuccess { fetchedArticles ->
                if (fetchedArticles.isNotEmpty()) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            topStory = fetchedArticles.firstOrNull(),
                            articles = fetchedArticles,
                            userMessage = null
                        )
                    }
                } else {
                    val noResultsMsg = getApplication<Application>().getString(R.string.news_msg_no_search_results)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            topStory = null,
                            articles = emptyList(),
                            userMessage = noResultsMsg
                        )
                    }
                }
            }.onFailure {
                val noResultsMsg = getApplication<Application>().getString(R.string.news_msg_no_search_results)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        topStory = null,
                        articles = emptyList(),
                        userMessage = noResultsMsg
                    )
                }
            }
        }
    }

    // Bật/tắt lưu đánh dấu (Bookmark) cho bài viết nổi bật Top Story
    fun toggleTopStoryBookmark() {
        val currentTopStory = _uiState.value.topStory ?: return
        val newBookmarkedState = !_uiState.value.isTopStoryBookmarked
        val context = getApplication<Application>()
        val msg = if (newBookmarkedState) {
            context.getString(R.string.msg_bookmark_saved)
        } else {
            context.getString(R.string.msg_bookmark_removed)
        }

        // Cập nhật trạng thái bookmark trên UI ngay lập tức
        _uiState.update {
            it.copy(
                isTopStoryBookmarked = newBookmarkedState,
                userMessage = msg
            )
        }

        // Lưu trạng thái bookmark xuống cơ sở dữ liệu
        viewModelScope.launch {
            repository.toggleBookmark(currentTopStory.id, newBookmarkedState)
        }
    }

    // Đổi qua lại giữa giao diện Sáng và Tối (Dark/Light mode)
    fun onThemeToggleClicked() {
        val isCurrentlyDark = AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_YES
        val nextMode = if (isCurrentlyDark) {
            AppCompatDelegate.MODE_NIGHT_NO
        } else {
            AppCompatDelegate.MODE_NIGHT_YES
        }
        val context = getApplication<Application>()
        val msg = if (isCurrentlyDark) {
            context.getString(R.string.msg_light_mode_enabled)
        } else {
            context.getString(R.string.msg_dark_mode_enabled)
        }

        _uiState.update {
            it.copy(
                themeModeEvent = nextMode,
                userMessage = msg
            )
        }
    }

    // Đặt lại sự kiện đổi giao diện về null sau khi đã xử lý
    fun themeModeEventHandled() {
        _uiState.update { it.copy(themeModeEvent = null) }
    }

    // Đặt lại thông báo Toast về null sau khi đã hiển thị
    fun userMessageShown() {
        _uiState.update { it.copy(userMessage = null) }
    }
}
