package com.example.newsapp.ui.splash

import android.content.Intent
import android.os.Bundle
import androidx.lifecycle.lifecycleScope
import com.example.newsapp.databinding.ActivitySplashBinding
import com.example.newsapp.ui.base.BaseActivity
import com.example.newsapp.ui.main.MainActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashActivity : BaseActivity<ActivitySplashBinding>(ActivitySplashBinding::inflate) {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Khởi chạy Coroutine theo vòng đời màn hình Splash
        lifecycleScope.launch {
            // Chờ 1.5 giây hiển thị logo khởi động ứng dụng
            delay(1500)
            // Điều hướng chuyển sang màn hình chính MainActivity
            startActivity(Intent(this@SplashActivity, MainActivity::class.java))
            // Đóng SplashActivity để người dùng bấm nút Back không bị quay lại màn hình chờ này
            finish()
        }
    }
}
