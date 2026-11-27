package com.example.newsapp.ui.detail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.newsapp.R
import com.example.newsapp.data.local.AppDatabase
import com.example.newsapp.data.repository.NewsRepository
import com.example.newsapp.data.repository.NewsRepositoryImpl
import com.example.newsapp.ui.entity.Article
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Trạng thái giao diện UI của màn hình chi tiết bài viết
data class ArticleDetailUiState(
    val article: Article? = null, // Dữ liệu bài viết đang được xem
    val isSaved: Boolean = false, // Trạng thái bài viết đã được lưu vào database hay chưa
    val userMessage: String? = null, // Thông báo dạng Toast gửi tới người dùng
    val openUrlEvent: String? = null, // Sự kiện mở URL trên trình duyệt web
    val shareEvent: Pair<String, String>? = null, // Sự kiện chia sẻ bài viết (Tiêu đề, Link)
    val copyLinkEvent: String? = null // Sự kiện sao chép liên kết vào bộ nhớ tạm
)

class ArticleDetailViewModel(
    application: Application
) : AndroidViewModel(application) {

    // Repository thao tác với cơ sở dữ liệu Room
    private val repository: NewsRepository = NewsRepositoryImpl(
        articleDao = AppDatabase.getInstance(application).articleDao()
    )

    // StateFlow nội bộ quản lý trạng thái
    private val _uiState = MutableStateFlow(ArticleDetailUiState())
    // StateFlow công khai cho Activity quan sát
    val uiState: StateFlow<ArticleDetailUiState> = _uiState.asStateFlow()

    // Gán đối tượng bài viết được truyền từ Intent và kiểm tra trạng thái đã lưu trong DB
    fun setArticle(article: Article?) {
        if (article == null) return
        _uiState.update {
            it.copy(
                article = article,
                isSaved = article.isSaved
            )
        }
        checkSavedStatus(article.id)
    }

    // Truy vấn Room DB để kiểm tra chính xác bài viết này đã được lưu (isSaved) hay chưa
    private fun checkSavedStatus(articleId: String) {
        viewModelScope.launch {
            val db = AppDatabase.getInstance(getApplication())
            val savedList = db.articleDao().getSavedArticles()
            val isSaved = savedList.any { it.id == articleId }
            _uiState.update {
                it.copy(
                    isSaved = isSaved,
                    article = it.article?.copy(isSaved = isSaved)
                )
            }
        }
    }

    // Đổi trạng thái bookmark bài viết và lưu đồng bộ vào database
    fun toggleBookmark() {
        val currentArticle = _uiState.value.article ?: return
        val newSavedState = !_uiState.value.isSaved
        val context = getApplication<Application>()
        val msg = if (newSavedState) {
            context.getString(R.string.msg_bookmark_saved)
        } else {
            context.getString(R.string.msg_bookmark_removed)
        }

        // Cập nhật trạng thái ngay lập tức trên UI
        _uiState.update {
            it.copy(
                isSaved = newSavedState,
                article = it.article?.copy(isSaved = newSavedState),
                userMessage = msg
            )
        }

        // Lưu trạng thái bookmark xuống Room Database
        viewModelScope.launch {
            repository.toggleBookmark(currentArticle.id, newSavedState)
        }
    }

    // Kích hoạt sự kiện chia sẻ bài viết
    fun onShareClicked() {
        val currentArticle = _uiState.value.article ?: return
        _uiState.update {
            it.copy(shareEvent = Pair(currentArticle.title, currentArticle.url.orEmpty()))
        }
    }

    // Kích hoạt sự kiện mở URL bài viết trên trình duyệt
    fun onOpenUrlClicked() {
        val url = _uiState.value.article?.url
        if (!url.isNullOrEmpty()) {
            _uiState.update { it.copy(openUrlEvent = url) }
        } else {
            val context = getApplication<Application>()
            _uiState.update { it.copy(userMessage = context.getString(R.string.detail_url_unavailable)) }
        }
    }

    // Kích hoạt sự kiện sao chép liên kết bài viết
    fun onCopyLinkClicked() {
        val url = _uiState.value.article?.url
        val context = getApplication<Application>()
        if (!url.isNullOrEmpty()) {
            _uiState.update {
                it.copy(
                    copyLinkEvent = url,
                    userMessage = context.getString(R.string.msg_link_copied)
                )
            }
        } else {
            _uiState.update { it.copy(userMessage = context.getString(R.string.detail_url_unavailable)) }
        }
    }

    // Đặt lại thông báo người dùng về null sau khi đã hiển thị Toast
    fun userMessageShown() {
        _uiState.update { it.copy(userMessage = null) }
    }

    // Đặt lại sự kiện mở URL về null sau khi đã mở trình duyệt
    fun openUrlEventHandled() {
        _uiState.update { it.copy(openUrlEvent = null) }
    }

    // Đặt lại sự kiện chia sẻ về null sau khi đã mở menu share
    fun shareEventHandled() {
        _uiState.update { it.copy(shareEvent = null) }
    }

    // Đặt lại sự kiện sao chép link về null sau khi đã copy
    fun copyLinkEventHandled() {
        _uiState.update { it.copy(copyLinkEvent = null) }
    }
}
