package com.example.newsapp.ui.detail

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.core.os.BundleCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import coil.load
import com.example.newsapp.R
import com.example.newsapp.databinding.ActivityArticleDetailBinding
import com.example.newsapp.ui.base.BaseActivity
import com.example.newsapp.ui.entity.Article
import kotlinx.coroutines.launch

class ArticleDetailActivity : BaseActivity<ActivityArticleDetailBinding>(ActivityArticleDetailBinding::inflate) {

    // ViewModel quản lý dữ liệu chi tiết bài viết
    private val viewModel: ArticleDetailViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Nhận dữ liệu Article được truyền sang từ Intent
        val article = intent.extras?.let { bundle ->
            BundleCompat.getParcelable(bundle, EXTRA_ARTICLE, Article::class.java)
        }

        // Chuyển đối tượng Article vào ViewModel để quản lý
        viewModel.setArticle(article)

        // Cài đặt các sự kiện click
        setupListeners()
        // Lắng nghe cập nhật trạng thái từ ViewModel
        observeUiState()
    }

    // Quan sát StateFlow theo vòng đời an toàn của Activity
    private fun observeUiState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    renderUiState(state)
                }
            }
        }
    }

    // Cập nhật giao diện chi tiết bài viết dựa trên trạng thái mới nhất
    private fun renderUiState(state: ArticleDetailUiState) {
        val currentArticle = state.article ?: return

        val defaultTitle = getString(R.string.default_article_title)
        val defaultAuthor = getString(R.string.default_author)
        val defaultAuthorRole = getString(R.string.default_author_role)
        val defaultSource = getString(R.string.default_source)
        val defaultTime = getString(R.string.default_time_latest)
        val defaultCategory = getString(R.string.cat_general)

        // Đổ thông tin danh mục, tiêu đề, tác giả lên View
        val categoryText = currentArticle.category.ifBlank { defaultCategory }.uppercase()
        binding.tvDetailCategory.text = categoryText
        binding.tvHeroCategory.text = categoryText
        binding.tvDetailTitle.text = currentArticle.title.ifBlank { defaultTitle }
        binding.tvHeroCaption.text = currentArticle.title.ifBlank { defaultTitle }
        binding.tvAuthorName.text = currentArticle.authorName.ifBlank { defaultAuthor }
        binding.tvAuthorRole.text = currentArticle.authorRole.ifBlank { defaultAuthorRole }

        // Định dạng chuỗi meta: "BBC • 2 hours ago"
        val source = currentArticle.source.ifBlank { defaultSource }
        val time = currentArticle.time.ifBlank { defaultTime }
        binding.tvArticleMetaInfo.text = getString(R.string.detail_meta_format, source, time)

        // Hiển thị nội dung thân bài viết
        binding.tvArticleBody.text = if (currentArticle.body.isNotBlank()) {
            currentArticle.body
        } else {
            getString(R.string.detail_no_body_fallback)
        }

        // Nạp ảnh bài viết bằng thư viện Coil
        if (!currentArticle.imageUrl.isNullOrEmpty()) {
            binding.imgArticleHero.load(currentArticle.imageUrl) {
                crossfade(true)
                placeholder(android.R.drawable.ic_menu_gallery)
                error(android.R.drawable.ic_menu_gallery)
            }
        } else {
            binding.imgArticleHero.setImageResource(android.R.drawable.ic_menu_gallery)
        }

        // Cập nhật biểu tượng bookmark
        updateBookmarkIcon(state.isSaved)

        // Hiển thị thông báo Toast nếu có
        state.userMessage?.let { msg ->
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            viewModel.userMessageShown()
        }

        // Mở URL trên trình duyệt nếu có sự kiện
        state.openUrlEvent?.let { url ->
            openWebUrl(url)
            viewModel.openUrlEventHandled()
        }

        // Mở hộp thoại chia sẻ nếu có sự kiện
        state.shareEvent?.let { (title, url) ->
            shareArticleText(title, url)
            viewModel.shareEventHandled()
        }
    }

    // Đổi icon bookmark tùy theo bài viết đã được lưu vào máy hay chưa
    private fun updateBookmarkIcon(isSaved: Boolean) {
        val iconRes = if (isSaved) {
            R.drawable.ic_bookmark_filled
        } else {
            R.drawable.ic_bookmark
        }
        binding.btnBookmark.setImageResource(iconRes)
    }

    // Đăng ký sự kiện click cho các nút trên màn hình
    private fun setupListeners() {
        // Nút Back: đóng màn hình chi tiết và quay về màn hình trước
        binding.btnBack.setOnClickListener {
            finish()
        }

        // Nút Share: gọi ViewModel phát sự kiện chia sẻ
        binding.btnShare.setOnClickListener {
            viewModel.onShareClicked()
        }

        // Nút Bookmark: bật/tắt lưu bài
        binding.btnBookmark.setOnClickListener {
            viewModel.toggleBookmark()
        }

        // Các nút bấm mở BottomSheet thao tác nhanh
        binding.btnDownload.setOnClickListener {
            showActionsModal()
        }

        binding.btnDownloadFull.setOnClickListener {
            showActionsModal()
        }

        binding.cardArticleDownload.setOnClickListener {
            showActionsModal()
        }
    }

    // Hiển thị BottomSheet thao tác nhanh với bài viết
    private fun showActionsModal() {
        val currentArticle = viewModel.uiState.value.article ?: return
        val bottomSheet = ArticleActionsBottomSheet.newInstance(currentArticle) {
            viewModel.toggleBookmark()
        }
        bottomSheet.show(supportFragmentManager, ArticleActionsBottomSheet.TAG)
    }

    // Mở liên kết web bằng trình duyệt ngoài
    private fun openWebUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: Exception) {
            Toast.makeText(this, getString(R.string.detail_cannot_open_url), Toast.LENGTH_SHORT).show()
        }
    }

    // Mở hộp thoại chia sẻ của hệ thống Android
    private fun shareArticleText(title: String, url: String) {
        val shareText = getString(R.string.detail_share_text_format, title, url)
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
        }
        startActivity(Intent.createChooser(sendIntent, getString(R.string.detail_share_chooser_title)))
    }

    companion object {
        const val EXTRA_ARTICLE = "extra_article"
    }
}
