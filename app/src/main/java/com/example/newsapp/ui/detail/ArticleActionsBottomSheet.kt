package com.example.newsapp.ui.detail

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.os.BundleCompat
import com.example.newsapp.R
import com.example.newsapp.databinding.BottomSheetArticleActionsBinding
import com.example.newsapp.ui.entity.Article
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

// Dialog trượt từ dưới lên (BottomSheet) cung cấp các thao tác nhanh với bài viết
class ArticleActionsBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetArticleActionsBinding? = null
    private val binding get() = _binding!!

    // Dữ liệu bài viết được truyền vào BottomSheet
    private var article: Article? = null
    // Callback gọi ngược về Activity khi bấm nút lưu/bỏ lưu bài
    private var onBookmarkToggle: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Lấy đối tượng Article từ arguments bundle
        article = arguments?.let { bundle ->
            BundleCompat.getParcelable(bundle, ARG_ARTICLE, Article::class.java)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetArticleActionsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Hiển thị tiêu đề bài viết lên đầu BottomSheet
        binding.tvModalArticleTitle.text = article?.title ?: getString(R.string.default_article_title)

        // Thao tác: Mở bài viết trên trình duyệt web
        binding.layoutActionOpenBrowser.setOnClickListener {
            openUrl(article?.url)
            dismiss()
        }

        // Thao tác: Sao chép liên kết bài viết vào bộ nhớ tạm
        binding.layoutActionCopyLink.setOnClickListener {
            copyLinkToClipboard(article?.url)
            dismiss()
        }

        // Thao tác: Chia sẻ bài viết qua các ứng dụng khác
        binding.layoutActionShare.setOnClickListener {
            shareArticle(article?.title, article?.url)
            dismiss()
        }

        // Thao tác: Đánh dấu lưu hoặc bỏ lưu bài viết
        binding.layoutActionBookmark.setOnClickListener {
            onBookmarkToggle?.invoke()
            dismiss()
        }

        // Thao tác: Xem ảnh bài viết bằng trình duyệt
        binding.layoutActionViewImage.setOnClickListener {
            openUrl(article?.imageUrl)
            dismiss()
        }

        // Nút đóng BottomSheet
        binding.btnModalClose.setOnClickListener {
            dismiss()
        }
    }

    // Mở liên kết URL bằng trình duyệt ngoài của thiết bị
    private fun openUrl(url: String?) {
        val ctx = context ?: return
        if (!url.isNullOrEmpty()) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (e: Exception) {
                Toast.makeText(ctx, getString(R.string.detail_cannot_open_url), Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(ctx, getString(R.string.detail_url_unavailable), Toast.LENGTH_SHORT).show()
        }
    }

    // Sao chép link URL vào Clipboard hệ thống
    private fun copyLinkToClipboard(url: String?) {
        val ctx = context ?: return
        if (!url.isNullOrEmpty()) {
            val clipboard = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val clip = ClipData.newPlainText("Article URL", url)
            clipboard?.setPrimaryClip(clip)
            Toast.makeText(ctx, getString(R.string.msg_link_copied), Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(ctx, getString(R.string.detail_url_unavailable), Toast.LENGTH_SHORT).show()
        }
    }

    // Mở hộp thoại chia sẻ văn bản bài viết của hệ thống
    private fun shareArticle(title: String?, url: String?) {
        val ctx = context ?: return
        val shareText = "${title.orEmpty()}\n${url.orEmpty()}".trim()
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
        }
        startActivity(Intent.createChooser(sendIntent, getString(R.string.detail_share_chooser_title)))
    }

    // Giải phóng ViewBinding khi View bị hủy để tránh rò rỉ bộ nhớ
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "ArticleActionsBottomSheet"
        private const val ARG_ARTICLE = "arg_article"

        // Factory method khởi tạo ArticleActionsBottomSheet kèm dữ liệu bài viết và callback
        fun newInstance(article: Article, onBookmarkToggle: () -> Unit): ArticleActionsBottomSheet {
            return ArticleActionsBottomSheet().apply {
                arguments = Bundle().apply {
                    putParcelable(ARG_ARTICLE, article)
                }
                this.onBookmarkToggle = onBookmarkToggle
            }
        }
    }
}
