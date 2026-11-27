package com.example.newsapp.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.newsapp.data.local.dao.ArticleDao
import com.example.newsapp.data.local.entity.ArticleEntity

// Khởi tạo Room Database chứa bảng articles, phiên bản 1
@Database(entities = [ArticleEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    // Cung cấp DAO để thực thi các câu lệnh truy vấn bài viết
    abstract fun articleDao(): ArticleDao

    companion object {
        // Biến INSTANCE dạng @Volatile để đảm bảo hiển thị giá trị cập nhật ngay lập tức giữa các luồng
        @Volatile
        private var INSTANCE: AppDatabase? = null

        // Mẫu thiết kế Singleton: đảm bảo chỉ có duy nhất 1 phiên bản Room Database được tạo
        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                // Xây dựng cơ sở dữ liệu SQLite cục bộ mang tên "news_database"
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "news_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
