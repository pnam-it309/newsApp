package com.example.newsapp.ui.main

import android.content.Intent
import android.os.Bundle
import android.widget.SearchView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import coil.load
import com.example.newsapp.R
import com.example.newsapp.databinding.ActivityHomeBinding
import com.example.newsapp.ui.adapter.NewsAdapter
import com.example.newsapp.ui.base.BaseActivity
import com.example.newsapp.ui.detail.ArticleDetailActivity
import com.example.newsapp.ui.downloads.DownloadsActivity
import com.example.newsapp.ui.entity.Article
import com.example.newsapp.ui.settings.AppThemeMode
import com.example.newsapp.ui.settings.SettingsActivity
import com.example.newsapp.ui.settings.SettingsRepositoryImpl
import kotlinx.coroutines.launch

class MainActivity : BaseActivity<ActivityHomeBinding>(ActivityHomeBinding::inflate) {

    // ViewModel quản lý dữ liệu và trạng thái trang chủ
    private val viewModel: NewsViewModel by viewModels()

    // Khởi tạo adapter danh sách tin tức và đăng ký sự kiện click mở xem chi tiết
    private val newsAdapter by lazy {
        NewsAdapter().apply { setOnItemClickListener { article -> openArticleDetail(article) } }
    }

    // Bản đồ liên kết mã danh mục với nút bấm tương ứng trên thanh danh mục
    private val categoryButtons by lazy {
        with(binding.includedCategoryBar) {
            mapOf(
                "ALL" to btnCatGeneral,
                "TECH" to btnCatTech,
                "BUSINESS" to btnCatBusiness,
                "SPORTS" to btnCatSports,
                "ENTERTAINMENT" to btnCatEntertainment,
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Gán adapter vào danh sách RecyclerView
        binding.includedNewsSection.rvNewsList.adapter = newsAdapter
        // Cài đặt thanh chọn danh mục
        setupCategoryBar()
        // Cài đặt ô tìm kiếm bài viết
        setupSearchView()
        // Cài đặt nút bật tắt giao diện Sáng / Tối
        setupThemeToggle()
        // Cài đặt thanh điều hướng đáy
        setupBottomNavigation()
        // Gán sự kiện click nút Bookmark trên bài viết nổi bật Top Story
        binding.includedTopStory.btnBookmarkTopStory.setOnClickListener {
            viewModel.toggleTopStoryBookmark()
        }

        // Bắt đầu lắng nghe trạng thái từ ViewModel
        observeUiState()
    }

    // Lắng nghe StateFlow theo vòng đời Activity
    private fun observeUiState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { renderUiState(it) }
            }
        }
    }

    // Cập nhật giao diện theo trạng thái UI mới nhất
    private fun renderUiState(state: NewsUiState) {
        val isSearching = state.searchQuery.isNotBlank()
        // Ẩn khối bài nổi bật Top Story khi đang tìm kiếm
        binding.includedTopStory.root.isVisible = !isSearching

        // Nếu không tìm kiếm, bind dữ liệu cho bài nổi bật Top Story
        if (!isSearching) {
            state.topStory?.let { setupTopStoryUi(it, state.isTopStoryBookmarked) }
        }

        // Cập nhật danh sách bài viết vào adapter
        newsAdapter.submitList(state.articles)
        // Hiển thị số lượng bài viết (ví dụ: "12 stories")
        binding.includedNewsSection.tvStoriesCount.text =
            getString(R.string.news_stories_count_format, state.articles.size)
        // Cập nhật màu sắc nút danh mục đang được chọn
        updateCategoryButtonStyles(state.selectedCategory)

        // Hiển thị Toast thông báo nếu có
        state.userMessage?.let { msg ->
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            viewModel.userMessageShown()
        }
    }

    // Gán dữ liệu bài viết nổi bật Top Story lên giao diện banner
    private fun setupTopStoryUi(article: Article, isBookmarked: Boolean) {
        with(binding.includedTopStory) {
            tvTopStoryTitle.text =
                article.title.ifBlank { getString(R.string.default_article_title) }
            val source = article.source.ifBlank { getString(R.string.default_source) }
            val time = article.time.ifBlank { getString(R.string.default_time_latest) }
            tvTopStoryMeta.text = "$source • $time"

            // Tải ảnh bài viết nổi bật bằng thư viện Coil
            imgTopStory.load(article.imageUrl) {
                crossfade(true)
                placeholder(android.R.drawable.ic_menu_gallery)
                error(android.R.drawable.ic_menu_gallery)
            }

            // Đổi icon bookmark tùy theo trạng thái đã lưu hay chưa
            btnBookmarkTopStory.setImageResource(
                if (isBookmarked) android.R.drawable.btn_star_big_on
                else android.R.drawable.btn_star_big_off
            )
            // Click vào thẻ Top Story để mở xem chi tiết
            cardTopStory.setOnClickListener { openArticleDetail(article) }
        }
    }

    // Điều hướng mở màn hình chi tiết bài viết
    private fun openArticleDetail(article: Article) {
        val intent =
            Intent(this, ArticleDetailActivity::class.java).apply {
                putExtra(ArticleDetailActivity.EXTRA_ARTICLE, article)
            }
        startActivity(intent)
    }

    // Gán sự kiện click cho các nút danh mục tin tức
    private fun setupCategoryBar() {
        categoryButtons.forEach { (catKey, button) ->
            button.setOnClickListener {
                // Xóa từ khóa tìm kiếm khi chuyển danh mục
                binding.includedSearchRow.searchView.apply {
                    setQuery("", false)
                    clearFocus()
                }
                viewModel.onCategorySelected(catKey)
            }
        }
    }

    // Cập nhật giao diện (màu nền, màu chữ) làm nổi bật nút danh mục đang chọn
    private fun updateCategoryButtonStyles(selectedKey: String) {
        val activeColor = ContextCompat.getColor(this, R.color.white)
        val inactiveColor = ContextCompat.getColor(this, R.color.text_secondary)

        categoryButtons.forEach { (key, button) ->
            val isSelected = key == selectedKey
            // Nút được chọn sẽ có nền xanh lá, các nút còn lại nền xám nhạt
            button.setBackgroundResource(
                if (isSelected) R.drawable.bg_rounded_green else R.drawable.bg_rounded_input
            )
            button.setTextColor(if (isSelected) activeColor else inactiveColor)
        }
    }

    // Cài đặt các listener cho ô tìm kiếm SearchView
    private fun setupSearchView() {
        binding.includedSearchRow.searchView.apply {
            setOnQueryTextListener(
                object : SearchView.OnQueryTextListener {
                    override fun onQueryTextSubmit(query: String?): Boolean {
                        clearFocus() // Ẩn bàn phím khi bấm tìm kiếm
                        return true
                    }

                    override fun onQueryTextChange(newText: String?): Boolean {
                        viewModel.onSearchQueryChanged(
                            newText
                        ) // Gửi từ khóa tìm kiếm sang ViewModel
                        return true
                    }
                }
            )
            setOnCloseListener {
                viewModel.onSearchQueryChanged("") // Đặt lại rỗng khi bấm nút X đóng tìm kiếm
                false
            }
        }
    }

    // Cài đặt nút chuyển đổi Theme Dark / Light mode (đồng bộ lưu với Settings)
    private fun setupThemeToggle() {
        val settingsRepository = SettingsRepositoryImpl(this)
        binding.includedHeaderBar.btnThemeToggle.setOnClickListener {
            val isNight =
                AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_YES
            val newTheme = if (isNight) AppThemeMode.LIGHT else AppThemeMode.DARK
            settingsRepository.setThemeMode(newTheme)
            AppCompatDelegate.setDefaultNightMode(newTheme.nightMode)
            val msgResId =
                if (isNight) R.string.msg_light_mode_enabled else R.string.msg_dark_mode_enabled
            Toast.makeText(this, getString(msgResId), Toast.LENGTH_SHORT).show()
        }
    }

    // Cài đặt điều hướng thanh điều hướng đáy
    private fun setupBottomNavigation() {
        with(binding.includedBottomNav) {
            // Chuyển sang màn hình Tải xuống / Đã lưu (DownloadsActivity)
            btnNavSaved.setOnClickListener {
                startActivity(Intent(this@MainActivity, DownloadsActivity::class.java))
            }
            // Mở màn hình Cài đặt (SettingsActivity)
            btnNavProfile.setOnClickListener {
                startActivity(Intent(this@MainActivity, SettingsActivity::class.java))
            }
        }
    }
}
