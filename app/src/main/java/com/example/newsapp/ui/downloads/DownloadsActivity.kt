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

class DownloadsActivity :
    BaseActivity<ActivityDownloadsBinding>(ActivityDownloadsBinding::inflate) {

    // Khởi tạo ViewModel gắn theo vòng đời của Activity
    private val viewModel: DownloadsViewModel by viewModels()

    // Khởi tạo lazy binding cho header phần đang tải (Active)
    private val activeHeaderBinding by lazy {
        ItemDownloadHeaderActiveBinding.inflate(layoutInflater)
    }

    // Khởi tạo lazy binding cho header phần đã tải xong (Completed)
    private val completedHeaderBinding by lazy {
        ItemDownloadHeaderCompletedBinding.inflate(layoutInflater)
    }

    // Bọc layout header Active vào adapter đơn lẻ để ghép vào ConcatAdapter
    private val activeHeaderAdapter by lazy { SingleViewAdapter(activeHeaderBinding.root) }
    // Bọc layout header Completed vào adapter đơn lẻ để ghép vào ConcatAdapter
    private val completedHeaderAdapter by lazy { SingleViewAdapter(completedHeaderBinding.root) }

    // Adapter hiển thị danh sách các bài đang tải
    private val activeAdapter by lazy {
        DownloadsAdapter().apply {
            // Callback khi click nút Pause/Resume trên item -> gọi ViewModel đổi trạng thái
            setOnPauseClickListener { item -> viewModel.toggleItemPause(item.id) }
            // Callback khi click nút Cancel trên item -> gọi ViewModel hủy tải
            setOnCancelClickListener { item -> viewModel.cancelDownload(item.id) }
        }
    }

    // Adapter hiển thị danh sách các bài đã tải hoàn thành
    private val completedAdapter by lazy {
        DownloadsAdapter().apply {
            // Callback khi click vào bài viết -> gọi ViewModel phát sự kiện mở bài
            setOnItemClickListener { item -> viewModel.onCompletedItemClicked(item.id) }
            // Callback khi click nút menu 3 chấm -> gọi ViewModel xoá bài
            setOnMoreClickListener { item, _ -> viewModel.deleteCompleted(item.id) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Cài đặt danh sách RecyclerView ghép 4 adapter con
        setupRecyclerView()
        // Gán sự kiện click cho các nút trên giao diện
        setupListeners()
        // Cài đặt điều hướng ở thanh điều hướng đáy
        setupBottomNav()
        // Lắng nghe dữ liệu StateFlow từ ViewModel để cập nhật UI
        observeUiState()
    }

    // Nối 4 adapter con theo thứ tự: ActiveHeader -> ActiveList -> CompletedHeader -> CompletedList
    private fun setupRecyclerView() {
        val concatAdapter =
            ConcatAdapter(
                activeHeaderAdapter,
                activeAdapter,
                completedHeaderAdapter,
                completedAdapter,
            )
        binding.rvDownloads.adapter = concatAdapter
    }

    // Gắn sự kiện click cho các nút chức năng
    private fun setupListeners() {
        // Nút xoá toàn bộ lịch sử bài đã tải
        binding.includedHeader.btnClearHistory.setOnClickListener { viewModel.clearHistory() }
        // Nút Pause All / Resume All cho toàn bộ bài đang tải
        activeHeaderBinding.btnPauseAll.setOnClickListener { viewModel.togglePauseAll() }
    }

    // Lắng nghe trạng thái UI theo vòng đời an toàn (chỉ nhận khi Activity ở trạng thái STARTED)
    private fun observeUiState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state -> renderUiState(state) }
            }
        }
    }

    // Cập nhật toàn bộ các thành phần giao diện khi có state mới
    private fun renderUiState(state: DownloadsUiState) {
        // --- 1. CẬP NHẬT PHẦN ĐANG TẢI (ACTIVE) ---
        activeAdapter.submitList(state.activeDownloads)
        val activeCount = state.activeDownloads.size
        val hasActive = activeCount > 0
        activeHeaderBinding.tvActiveCount.text = activeCount.toString()
        activeHeaderBinding.badgeActiveCount.isVisible = hasActive
        activeHeaderBinding.btnPauseAll.isVisible = hasActive
        // Cập nhật nhãn nút Pause All / Resume All tùy theo cờ areAllPaused
        activeHeaderBinding.btnPauseAll.text =
            if (state.areAllPaused) {
                getString(R.string.downloads_resume_all)
            } else {
                getString(R.string.downloads_pause_all)
            }
        activeHeaderAdapter.isVisible = hasActive

        // --- 2. CẬP NHẬT PHẦN ĐÃ HOÀN THÀNH (COMPLETED) ---
        completedAdapter.submitList(state.completedDownloads)
        val completedCount = state.completedDownloads.size
        val hasCompleted = completedCount > 0
        completedHeaderBinding.tvCompletedCount.text = completedCount.toString()
        completedHeaderBinding.badgeCompletedCount.isVisible = hasCompleted
        completedHeaderAdapter.isVisible = hasCompleted

        // --- 3. HIỂN THỊ THÔNG BÁO RỖNG NẾU KHÔNG CÓ BÀI NÀO ---
        binding.tvEmptyDownloads.isVisible = !hasActive && !hasCompleted

        // --- 4. SỰ KIỆN MỞ CHI TIẾT BÀI VIẾT ---
        state.openArticleEvent?.let { article ->
            val intent =
                Intent(this, ArticleDetailActivity::class.java).apply {
                    putExtra(ArticleDetailActivity.EXTRA_ARTICLE, article)
                }
            startActivity(intent)
            // Đánh dấu đã mở xong để ViewModel dọn event tránh mở lặp khi xoay màn hình
            viewModel.onOpenArticleEventHandled()
        }

        // --- 5. TÍNH TOÁN VÀ HIỂN THỊ THÔNG TIN BỘ NHỚ ---
        val usedGb = state.usedStorageGb
        val totalGb = state.totalStorageGb
        val availableGb = (totalGb - usedGb).coerceAtLeast(0.0)
        val progressPercent = ((usedGb / totalGb) * 100).toInt()

        with(binding.includedHeader) {
            tvStorageUsage.text =
                getString(R.string.downloads_storage_used_format, usedGb, totalGb.toInt())
            tvStorageAvailable.text =
                getString(R.string.downloads_storage_available_format, availableGb)
            pbStorage.progress = progressPercent
        }

        // --- 6. HIỂN THỊ THÔNG BÁO TOAST ---
        state.userMessage?.let { msg ->
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearUserMessage()
        }
    }

    // Cài đặt điều hướng thanh điều hướng đáy
    private fun setupBottomNav() {
        with(binding.includedBottomNav) {
            // Bấm tab Home: quay về MainActivity và xoá các màn hình trên đỉnh stack
            tabHome.setOnClickListener {
                val intent =
                    Intent(this@DownloadsActivity, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
                startActivity(intent)
                finish()
            }

            // Bấm tab Downloads: cuộn mượt RecyclerView lên đỉnh trang
            tabDownloads.setOnClickListener { binding.rvDownloads.smoothScrollToPosition(0) }

            // Bấm tab Settings: hiển thị thông báo tạm thời
            tabSettings.setOnClickListener {
                Toast.makeText(
                        this@DownloadsActivity,
                        getString(R.string.downloads_settings_tab_selected),
                        Toast.LENGTH_SHORT,
                    )
                    .show()
            }
        }
    }

    // Adapter tùy biến để nhúng một View tĩnh làm item trong ConcatAdapter
    private class SingleViewAdapter(private val view: View) :
        RecyclerView.Adapter<SingleViewAdapter.ViewHolder>() {

        class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView)

        // Khi thay đổi giá trị isVisible, adapter sẽ tự thông báo để ẩn/hiện view này trong danh
        // sách
        var isVisible: Boolean = true
            set(value) {
                if (field != value) {
                    field = value
                    notifyDataSetChanged()
                }
            }

        // Nếu isVisible = true thì số lượng item là 1 (hiện), ngược lại là 0 (ẩn)
        override fun getItemCount(): Int = if (isVisible) 1 else 0

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
            ViewHolder(view)

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {}
    }
}
