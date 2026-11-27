package com.example.newsapp.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.newsapp.R
import com.example.newsapp.databinding.ItemNewsCardBinding
import com.example.newsapp.ui.entity.Article

class NewsAdapter : ListAdapter<Article, NewsAdapter.NewsViewHolder>(ArticleDiffCallback()) {

    // Callback khi người dùng click vào một bài viết
    private var onItemClickListener: ((Article) -> Unit)? = null

    // Đăng ký callback sự kiện click vào bài viết
    fun setOnItemClickListener(listener: (Article) -> Unit) {
        this.onItemClickListener = listener
    }

    // Bơm layout thẻ bài viết (ItemNewsCardBinding) vào ViewHolder
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NewsViewHolder {
        val binding = ItemNewsCardBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return NewsViewHolder(binding)
    }

    // Bind dữ liệu bài viết tại vị trí position vào ViewHolder
    override fun onBindViewHolder(holder: NewsViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    // ViewHolder đại diện cho 1 thẻ bài viết trong danh sách
    inner class NewsViewHolder(
        private val binding: ItemNewsCardBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        // Gán dữ liệu bài viết (nguồn, tiêu đề, thời gian, hình ảnh) lên view
        fun bind(article: Article) {
            val context = binding.root.context
            val sourceText = article.source.ifBlank { context.getString(R.string.default_source) }
            val titleText = article.title.ifBlank { context.getString(R.string.default_article_title) }
            val timeText = article.time.ifBlank { context.getString(R.string.default_time_latest) }

            binding.tvArticleSource.text = sourceText.uppercase()
            binding.tvArticleTitle.text = titleText
            binding.tvArticleTime.text = timeText

            // Tải ảnh bài viết từ URL hoặc tài nguyên drawable
            if (!article.imageUrl.isNullOrEmpty()) {
                binding.imgArticle.load(article.imageUrl) {
                    crossfade(true)
                    placeholder(android.R.drawable.ic_menu_gallery)
                    error(android.R.drawable.ic_menu_gallery)
                }
            } else if (article.imageResId != null) {
                binding.imgArticle.setImageResource(article.imageResId)
            } else {
                binding.imgArticle.setImageResource(android.R.drawable.ic_menu_gallery)
            }

            // Gắn sự kiện click vào toàn bộ thẻ bài viết
            binding.root.setOnClickListener {
                onItemClickListener?.invoke(article)
            }
        }
    }

    // DiffUtil tối ưu tính toán sự khác biệt giữa danh sách cũ và mới
    private class ArticleDiffCallback : DiffUtil.ItemCallback<Article>() {
        override fun areItemsTheSame(oldItem: Article, newItem: Article): Boolean {
            return oldItem.id == newItem.id // Kiểm tra cùng 1 bài viết qua ID
        }

        override fun areContentsTheSame(oldItem: Article, newItem: Article): Boolean {
            return oldItem == newItem // So sánh toàn bộ nội dung dữ liệu
        }
    }
}
