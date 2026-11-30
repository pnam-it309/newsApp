package com.example.newsapp.ui.downloads

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.viewModels
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.newsapp.R
import com.example.newsapp.databinding.ActivityDownloadsBinding
import com.example.newsapp.databinding.ItemDownloadHeaderActiveBinding
import com.example.newsapp.databinding.ItemDownloadHeaderCompletedBinding
import com.example.newsapp.ui.base.BaseActivity
import com.example.newsapp.ui.detail.ArticleDetailActivity
import com.example.newsapp.ui.main.MainActivity
import kotlinx.coroutines.launch

// Activity quản lý màn hình tải xuống, kế thừa BaseActivity để tự động ẩn thanh hệ thống (Full screen)
class DownloadsActivity :
    BaseActivity<ActivityDownloadsBinding>(ActivityDownloadsBinding::inflate) {

    // ViewModel quản lý trạng thái và dữ liệu của màn hình
    private val viewModel: DownloadsViewModel by viewModels()

    // ViewBinding cho tiêu đề của phần "Đang tải"
    private val activeHeaderBinding by lazy {
        ItemDownloadHeaderActiveBinding.inflate(layoutInflater)
    }

    // ViewBinding cho tiêu đề của phần "Đã tải xong"
    private val completedHeaderBinding by lazy {
        ItemDownloadHeaderCompletedBinding.inflate(layoutInflater)
    }

    // Adapter con hiển thị tiêu đề tĩnh của phần Đang tải
    private val activeHeaderAdapter by lazy { SingleViewAdapter(activeHeaderBinding.root) }

    // Adapter con hiển thị tiêu đề tĩnh của phần Đã tải xong
    private val completedHeaderAdapter by lazy { SingleViewAdapter(completedHeaderBinding.root) }

    // Adapter hiển thị danh sách các bài viết đang tải kèm sự kiện bấm Tạm dừng / Hủy
    private val activeAdapter by lazy {
        DownloadsAdapter().apply {
            setOnPauseClickListener { item -> viewModel.toggleItemPause(item.id) }
            setOnCancelClickListener { item -> viewModel.cancelDownload(item.id) }
        }
    }

    // Adapter hiển thị danh sách các bài viết đã tải xong kèm sự kiện click mở bài / xóa
    private val completedAdapter by lazy {
        DownloadsAdapter().apply {
            setOnItemClickListener { item -> viewModel.onCompletedItemClicked(item.id) }
            setOnMoreClickListener { item, _ -> viewModel.deleteCompleted(item.id) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Thiết lập RecyclerView với ConcatAdapter
        setupRecyclerView()

        // Gắn sự kiện click cho các nút bấm tĩnh
        setupListeners()

        // Thiết lập sự kiện điều hướng cho thanh Bottom Navigation
        setupBottomNav()

        // Lắng nghe luồng dữ liệu từ ViewModel
        observeUiState()
    }

    // Ghép 4 adapter con thành 1 luồng cuộn duy nhất qua ConcatAdapter (không dùng NestedScrollView)
    private fun setupRecyclerView() {
        val concatAdapter = ConcatAdapter(
            activeHeaderAdapter,
            activeAdapter,
            completedHeaderAdapter,
            completedAdapter
        )
        binding.rvDownloads.adapter = concatAdapter
    }

    // Cài đặt các listener cho nút Xóa lịch sử và nút Tạm dừng tất cả
    private fun setupListeners() {
        binding.includedHeader.btnClearHistory.setOnClickListener { viewModel.clearHistory() }
        activeHeaderBinding.btnPauseAll.setOnClickListener { viewModel.togglePauseAll() }
    }

    // Quan sát UI State bằng coroutines theo vòng đời (Lifecycle-aware)
    private fun observeUiState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state -> renderUiState(state) }
            }
        }
    }

    // Cập nhật toàn bộ giao diện dựa trên dữ liệu state nhận được từ ViewModel
    private fun renderUiState(state: DownloadsUiState) {
        // Cập nhật danh sách và giao diện phần "Đang tải"
        activeAdapter.submitList(state.activeDownloads)
        val activeCount = state.activeDownloads.size
        val hasActive = activeCount > 0
        activeHeaderBinding.tvActiveCount.text = activeCount.toString()
        activeHeaderBinding.badgeActiveCount.isVisible = hasActive
        activeHeaderBinding.btnPauseAll.isVisible = hasActive
        activeHeaderBinding.btnPauseAll.text =
            if (state.areAllPaused) {
                getString(R.string.downloads_resume_all)
            } else {
                getString(R.string.downloads_pause_all)
            }
        activeHeaderAdapter.isVisible = hasActive

        // Cập nhật danh sách và giao diện phần "Đã tải xong"
        completedAdapter.submitList(state.completedDownloads)
        val completedCount = state.completedDownloads.size
        val hasCompleted = completedCount > 0
        completedHeaderBinding.tvCompletedCount.text = completedCount.toString()
        completedHeaderBinding.badgeCompletedCount.isVisible = hasCompleted
        completedHeaderAdapter.isVisible = hasCompleted

        // Hiển thị thông báo danh sách trống nếu không có bài viết nào
        binding.tvEmptyDownloads.isVisible = !hasActive && !hasCompleted

        // Điều hướng sang màn hình đọc chi tiết bài viết khi có sự kiện mở bài
        state.openArticleEvent?.let { article ->
            val intent =
                Intent(this, ArticleDetailActivity::class.java).apply {
                    putExtra(ArticleDetailActivity.EXTRA_ARTICLE, article)
                }
            startActivity(intent)
            viewModel.onOpenArticleEventHandled()
        }

        // Cập nhật thông số dung lượng lưu trữ và % thanh tiến trình trên Header xanh
        val usedGb = state.usedStorageGb
        val totalGb = state.totalStorageGb
        val availableGb = (totalGb - usedGb).coerceAtLeast(0.0)
        val progressPercent = ((usedGb / totalGb) * 100).toInt()

        with(binding.includedHeader) {
            tvStorageUsage.text = getString(R.string.downloads_storage_used_format, usedGb, totalGb.toInt())
            tvStorageAvailable.text = getString(R.string.downloads_storage_available_format, availableGb)
            pbStorage.progress = progressPercent
        }

        // Hiển thị Toast phản hồi và xóa thông điệp sau khi hiển thị
        state.userMessage?.let { msg ->
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearUserMessage()
        }
    }

    // Cài đặt sự kiện chuyển tab trên thanh Bottom Navigation
    private fun setupBottomNav() {
        with(binding.includedBottomNav) {
            // Chuyển về màn hình chính (MainActivity)
            tabHome.setOnClickListener {
                val intent =
                    Intent(this@DownloadsActivity, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
                startActivity(intent)
                finish()
            }

            // Cuộn mượt danh sách về đầu trang khi nhấn vào tab Downloads
            tabDownloads.setOnClickListener { binding.rvDownloads.smoothScrollToPosition(0) }

            // Hiển thị thông báo khi nhấn vào tab Cài đặt
            tabSettings.setOnClickListener {
                Toast.makeText(this@DownloadsActivity, getString(R.string.downloads_settings_tab_selected), Toast.LENGTH_SHORT)
                    .show()
            }
        }
    }

    // Adapter đơn giản biến một View đơn lẻ (như Header) thành một phần tử của ConcatAdapter
    private class SingleViewAdapter(private val view: View) :
        RecyclerView.Adapter<SingleViewAdapter.ViewHolder>() {

        class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView)

        // Cờ điều khiển ẩn/hiện View: khi false thì getItemCount = 0 (ẩn hoàn toàn)
        var isVisible: Boolean = true
            set(value) {
                if (field != value) {
                    field = value
                    notifyDataSetChanged()
                }
            }

        override fun getItemCount(): Int = if (isVisible) 1 else 0

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
            ViewHolder(view)

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {}
    }
}
