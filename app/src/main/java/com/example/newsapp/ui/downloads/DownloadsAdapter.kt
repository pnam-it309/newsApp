package com.example.newsapp.ui.downloads

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.newsapp.R
import com.example.newsapp.databinding.ItemDownloadActiveBinding
import com.example.newsapp.databinding.ItemDownloadCompletedBinding

// Enum đại diện cho các định dạng tải xuống kèm màu nền và màu chữ của Badge
enum class DownloadFormat(
    @get:ColorRes val bgResId: Int,
    @get:ColorRes val textResId: Int
) {
    PDF(R.color.download_badge_pdf_bg, R.color.download_badge_pdf_text),
    HTML(R.color.download_badge_html_bg, R.color.download_badge_html_text),
    IMAGE(R.color.download_badge_jpg_bg, R.color.download_badge_jpg_text),
    OTHER(R.color.download_badge_completed_bg, R.color.download_badge_completed_text);

    companion object {
        // Chuyển đổi chuỗi định dạng (String) sang Enum tương ứng
        fun from(format: String): DownloadFormat = when (format.uppercase()) {
            "PDF" -> PDF
            "HTML" -> HTML
            "JPG", "PNG", "JPEG" -> IMAGE
            else -> OTHER
        }
    }
}

// Interface định nghĩa thuộc tính ID cho các phần tử phục vụ so sánh DiffUtil
interface HasId {
    val id: String
}

// DiffCallback dùng cho DiffUtil để tối ưu hóa việc vẽ lại danh sách khi có thay đổi
class GenericDiffCallback<T : HasId> : DiffUtil.ItemCallback<T>() {
    // So sánh định danh (ID) để xác định có phải cùng một phần tử hay không
    override fun areItemsTheSame(oldItem: T, newItem: T): Boolean = oldItem.id == newItem.id

    // So sánh nội dung bên trong của 2 phần tử (data class tự động so sánh các thuộc tính)
    override fun areContentsTheSame(oldItem: T, newItem: T): Boolean = oldItem == newItem
}

// Sealed interface đại diện cho các loại item hiển thị trong màn hình Downloads
sealed interface DownloadItem : HasId {
    // Model cho tác vụ đang tải: tiến độ, tốc độ, dung lượng, trạng thái pause
    data class Active(
        override val id: String,
        val title: String,
        val currentSizeMb: Double,
        val totalSizeMb: Double,
        val format: String,
        val speed: String,
        val progress: Int,
        val isPaused: Boolean = false,
        val imageRes: Int = R.mipmap.ic_launcher
    ) : DownloadItem

    // Model cho bài viết đã tải xong: định dạng, dung lượng, thời gian hoàn thành
    data class Completed(
        override val id: String,
        val title: String,
        val format: String,
        val sizeMb: Double,
        val completedTime: String,
        val imageRes: Int = R.mipmap.ic_launcher
    ) : DownloadItem
}

// Typealias đặt bí danh ngắn gọn hơn cho 2 class con
typealias ActiveDownloadItem = DownloadItem.Active
typealias CompletedDownloadItem = DownloadItem.Completed

// Adapter chính hiển thị danh sách tải xuống, kế thừa ListAdapter để tự động tính toán DiffUtil
class DownloadsAdapter : ListAdapter<DownloadItem, RecyclerView.ViewHolder>(GenericDiffCallback()) {

    // Các biến lambda callback nhận sự kiện tương tác từ người dùng
    private var onPauseClickListener: ((DownloadItem.Active) -> Unit)? = null
    private var onCancelClickListener: ((DownloadItem.Active) -> Unit)? = null
    private var onItemClickListener: ((DownloadItem.Completed) -> Unit)? = null
    private var onMoreClickListener: ((DownloadItem.Completed, View) -> Unit)? = null

    // Đăng ký lắng nghe sự kiện bấm nút Tạm dừng / Tiếp tục bài đang tải
    fun setOnPauseClickListener(listener: (DownloadItem.Active) -> Unit) {
        this.onPauseClickListener = listener
    }

    // Đăng ký lắng nghe sự kiện bấm nút Hủy bài đang tải
    fun setOnCancelClickListener(listener: (DownloadItem.Active) -> Unit) {
        this.onCancelClickListener = listener
    }

    // Đăng ký lắng nghe sự kiện bấm vào bài đã tải để mở xem chi tiết
    fun setOnItemClickListener(listener: (DownloadItem.Completed) -> Unit) {
        this.onItemClickListener = listener
    }

    // Đăng ký lắng nghe sự kiện bấm vào nút tùy chọn (icon 3 chấm) của bài đã tải
    fun setOnMoreClickListener(listener: (DownloadItem.Completed, View) -> Unit) {
        this.onMoreClickListener = listener
    }

    companion object {
        // Hằng số phân biệt kiểu ViewType trong RecyclerView
        private const val VIEW_TYPE_ACTIVE = 1
        private const val VIEW_TYPE_COMPLETED = 2
    }

    // Xác định kiểu ViewType dựa vào kiểu dữ liệu cụ thể (Active hay Completed)
    override fun getItemViewType(position: Int): Int = when (getItem(position)) {
        is DownloadItem.Active -> VIEW_TYPE_ACTIVE
        is DownloadItem.Completed -> VIEW_TYPE_COMPLETED
    }

    // Khởi tạo ViewHolder tương ứng với từng kiểu ViewType
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_ACTIVE -> ActiveViewHolder(
                ItemDownloadActiveBinding.inflate(inflater, parent, false)
            )
            else -> CompletedViewHolder(
                ItemDownloadCompletedBinding.inflate(inflater, parent, false)
            )
        }
    }

    // Gắn dữ liệu vào ViewHolder tại vị trí position
    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val item = getItem(position)
        when (holder) {
            is ActiveViewHolder -> holder.bind(
                item as DownloadItem.Active,
                onPauseClickListener,
                onCancelClickListener
            )
            is CompletedViewHolder -> holder.bind(
                item = item as DownloadItem.Completed,
                isLastItem = position == itemCount - 1,
                onItemClick = onItemClickListener,
                onMoreClick = onMoreClickListener
            )
        }
    }

    // ViewHolder quản lý giao diện của một tác vụ đang tải
    class ActiveViewHolder(
        private val binding: ItemDownloadActiveBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        // Gán dữ liệu của tác vụ đang tải vào các View thành phần
        fun bind(
            item: DownloadItem.Active,
            onPauseClick: ((DownloadItem.Active) -> Unit)?,
            onCancelClick: ((DownloadItem.Active) -> Unit)?
        ) {
            val context = itemView.context
            with(binding) {
                tvActiveTitle.text = item.title
                tvActiveSize.text = context.getString(
                    R.string.downloads_size_progress_format,
                    item.currentSizeMb,
                    item.totalSizeMb
                )
                tvActiveFormatBadge.text = item.format
                tvActivePercent.text = context.getString(R.string.downloads_percent_format, item.progress)
                pbActive.progress = item.progress
                imgActiveThumb.setImageResource(item.imageRes)

                // Cập nhật giao diện nút bấm và trạng thái tốc độ khi tạm dừng hoặc đang tải
                if (item.isPaused) {
                    tvActiveSpeed.text = context.getString(R.string.downloads_speed_paused)
                    tvPauseItem.text = context.getString(R.string.downloads_btn_resume)
                    icPauseItem.setImageResource(android.R.drawable.ic_media_play)
                } else {
                    tvActiveSpeed.text = item.speed
                    tvPauseItem.text = context.getString(R.string.downloads_btn_pause)
                    icPauseItem.setImageResource(R.drawable.ic_pause)
                }

                // Bắt sự kiện click nút Tạm dừng và nút Hủy
                btnPauseItem.setOnClickListener { onPauseClick?.invoke(item) }
                btnCancelItem.setOnClickListener { onCancelClick?.invoke(item) }
            }
        }
    }

    // ViewHolder quản lý giao diện của một bài viết đã tải xong
    class CompletedViewHolder(
        private val binding: ItemDownloadCompletedBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        // Gán dữ liệu bài viết đã tải xong vào các View thành phần
        fun bind(
            item: DownloadItem.Completed,
            isLastItem: Boolean,
            onItemClick: ((DownloadItem.Completed) -> Unit)?,
            onMoreClick: ((DownloadItem.Completed, View) -> Unit)?
        ) {
            val context = itemView.context
            with(binding) {
                tvCompletedTitle.text = item.title
                tvCompletedTypeBadge.text = item.format
                tvCompletedSize.text = context.getString(R.string.downloads_size_mb_format, item.sizeMb)
                tvCompletedTime.text = context.getString(R.string.downloads_time_format, item.completedTime)
                imgCompletedThumb.setImageResource(item.imageRes)

                // Đổi màu nền và màu chữ của Badge định dạng file động theo Enum
                val badgeFormat = DownloadFormat.from(item.format)
                tvCompletedTypeBadge.backgroundTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(context, badgeFormat.bgResId)
                )
                tvCompletedTypeBadge.setTextColor(
                    ContextCompat.getColor(context, badgeFormat.textResId)
                )

                // Ẩn đường kẻ phân cách dưới đáy đối với phần tử cuối cùng trong danh sách
                dividerCompleted.isVisible = !isLastItem

                // Bắt sự kiện click vào thẻ bài viết và nút tùy chọn mở rộng
                root.setOnClickListener { onItemClick?.invoke(item) }
                btnMoreCompleted.setOnClickListener { view -> onMoreClick?.invoke(item, view) }
            }
        }
    }
}
