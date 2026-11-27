package com.example.newsapp.ui.entity

import android.os.Parcel
import android.os.Parcelable

// Model thực thể bài viết dùng xuyên suốt tầng UI, hỗ trợ Parcelable để truyền qua Intent Bundle
data class Article(
    val id: String, // Định danh duy nhất của bài viết
    val title: String, // Tiêu đề bài viết
    val source: String, // Nguồn tin tức (ví dụ: BBC, CNN, VnExpress)
    val time: String, // Thời gian xuất bản hiển thị
    val category: String, // Danh mục tin tức (TECH, BUSINESS, SPORTS...)
    val authorName: String = "Unknown Author", // Tên tác giả bài viết
    val authorRole: String = "Reporter", // Chức vụ của tác giả
    val body: String = "", // Nội dung chi tiết của bài viết
    var isSaved: Boolean = false, // Cờ đánh dấu đã lưu bài hay chưa
    val imageUrl: String? = null, // Đường dẫn ảnh bài viết từ mạng
    val url: String? = null, // Đường dẫn web gốc của bài viết
    val imageResId: Int? = null // ID tài nguyên ảnh nội bộ (nếu có)
) : Parcelable {

    // Constructor phục vụ việc đọc dữ liệu từ Parcel khi nhận qua Intent
    constructor(parcel: Parcel) : this(
        id = parcel.readString().orEmpty(),
        title = parcel.readString().orEmpty(),
        source = parcel.readString().orEmpty(),
        time = parcel.readString().orEmpty(),
        category = parcel.readString().orEmpty(),
        authorName = parcel.readString() ?: "Unknown Author",
        authorRole = parcel.readString() ?: "Reporter",
        body = parcel.readString().orEmpty(),
        isSaved = parcel.readByte() != 0.toByte(),
        imageUrl = parcel.readString(),
        url = parcel.readString(),
        imageResId = parcel.readValue(Int::class.java.classLoader) as? Int
    )

    // Ghi dữ liệu vào Parcel để truyền sang Activity khác
    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(id)
        parcel.writeString(title)
        parcel.writeString(source)
        parcel.writeString(time)
        parcel.writeString(category)
        parcel.writeString(authorName)
        parcel.writeString(authorRole)
        parcel.writeString(body)
        parcel.writeByte(if (isSaved) 1 else 0)
        parcel.writeString(imageUrl)
        parcel.writeString(url)
        parcel.writeValue(imageResId)
    }

    override fun describeContents(): Int = 0

    // Creator để hệ thống Android tái tạo lại đối tượng Article từ Parcel
    companion object CREATOR : Parcelable.Creator<Article> {
        override fun createFromParcel(parcel: Parcel): Article {
            return Article(parcel)
        }

        override fun newArray(size: Int): Array<Article?> {
            return arrayOfNulls(size)
        }
    }
}
